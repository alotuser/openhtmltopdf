package com.openhtmltopdf.jhtml.drawer;

import static com.openhtmltopdf.jhtml.drawer.JFreeChartBarDiagramObjectDrawer.buildShapeLinkMap;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartRenderingInfo;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.renderer.xy.XYLineAndShapeRenderer;
import org.jfree.chart.urls.XYURLGenerator;
import org.jfree.data.xy.XYDataset;
import org.jfree.data.xy.XYSeries;
import org.jfree.data.xy.XYSeriesCollection;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.openhtmltopdf.extend.FSObjectDrawer;
import com.openhtmltopdf.extend.OutputDevice;
import com.openhtmltopdf.extend.OutputDeviceGraphicsDrawer;
import com.openhtmltopdf.jhtml.support.JFreeChartFontSupport;
import com.openhtmltopdf.render.RenderingContext;

/**
 * 散点图抽屉，注册类型 {@code jfreechart/point}。
 *
 * <p>
 * 每个 {@code <data>} 子元素是一个点，属性含义：
 * </p>
 * <ul>
 * <li>{@code series}：系列名称，省略时归入「数据」系列；</li>
 * <li>{@code x}：横坐标数值，省略时按出现顺序从 1 开始递增；</li>
 * <li>{@code y}：纵坐标数值，必填；</li>
 * <li>{@code color}：该系列颜色，支持 {@code #RGB}、{@code #RRGGBB}、{@code rgb(r,g,b)}，
 * 同一系列以第一个有效值生效，省略时使用默认调色板；</li>
 * <li>{@code url}：该点对应的链接，可省略。</li>
 * </ul>
 *
 * <p>
 * 示例：
 * </p>
 * <pre>
 * &lt;object type="jfreechart/point" style="width:380px;height:260px;"
 *         title="月度销售趋势" x-label="月份" y-label="销售额"&gt;
 *   &lt;data series="门店A" x="1" y="120"/&gt;
 * &lt;/object&gt;
 * </pre>
 */
public class JFreeChartPointDiagramObjectDrawer implements FSObjectDrawer {

	/** 未指定 series 时使用的系列名称。 */
	private static final String DEFAULT_SERIES = "数据";

	/** 未指定 x 时的起始横坐标。 */
	private static final double DEFAULT_X_START = 1d;

	@Override
	public Map<Shape, String> drawObject(Element e, final double x, final double y, final double width, final double height, OutputDevice outputDevice, RenderingContext ctx, final int dotsPerPixel) {
		// 保持插入顺序，使点序号与 <data> 顺序一致，便于按序号回查链接
		Map<String, XYSeries> seriesMap = new LinkedHashMap<>();
		final Map<String, List<String>> urls = new HashMap<>();
		Map<String, Color> seriesColors = new LinkedHashMap<>();
		xySeriesCollection(e, seriesMap, urls, seriesColors);
		XYSeriesCollection dataset = new XYSeriesCollection();
		for (XYSeries series : seriesMap.values()) {
			dataset.addSeries(series);
		}

		final JFreeChart chart = ChartFactory.createScatterPlot(e.getAttribute("title"), e.getAttribute("x-label"),
				e.getAttribute("y-label"), dataset, PlotOrientation.VERTICAL, true, false, false);
		// 按 <object> 属性或 CSS 计算样式设置图表字体，取不到时保持默认外观
		JFreeChartFontSupport.applyFromStyle(chart, e, ctx, outputDevice);

		XYPlot plot = chart.getXYPlot();
		XYLineAndShapeRenderer renderer = (XYLineAndShapeRenderer) plot.getRenderer();
		renderer.setDefaultShapesVisible(true);
		renderer.setDefaultShapesFilled(true);
		applySeriesColors(renderer, seriesMap.keySet(), seriesColors);
		renderer.setURLGenerator(new XYURLGenerator() {
			@Override
			public String generateURL(XYDataset ds, int series, int item) {
				List<String> list = urls.get(String.valueOf(ds.getSeriesKey(series)));
				return list != null && item >= 0 && item < list.size() ? list.get(item) : null;
			}
		});

		final ChartRenderingInfo renderingInfo = new ChartRenderingInfo();
		outputDevice.drawWithGraphics((float) x, (float) y, (float) width / dotsPerPixel, (float) height / dotsPerPixel, new OutputDeviceGraphicsDrawer() {
			@Override
			public void render(Graphics2D graphics2D) {
				chart.draw(graphics2D, new Rectangle2D.Float(0f, 0f, (float) (width / dotsPerPixel), (float) (height / dotsPerPixel)), renderingInfo);
			}
		});

		return buildShapeLinkMap(renderingInfo, dotsPerPixel);
	}

	/**
	 * 读取 {@code <data>} 子元素，组装系列数据、各点链接与系列颜色。
	 *
	 * @param e            图表对象元素
	 * @param seriesMap    输出：系列名称到系列数据的映射，保持插入顺序
	 * @param urls         输出：系列名称到各点链接列表的映射，与点序号对应
	 * @param seriesColors 输出：系列名称到颜色的映射，同一系列以首次出现的 {@code color} 为准
	 */
	private static void xySeriesCollection(Element e, Map<String, XYSeries> seriesMap, Map<String, List<String>> urls, Map<String, Color> seriesColors) {
		NodeList childNodes = e.getChildNodes();
		int index = 0;

		for (int i = 0; i < childNodes.getLength(); i++) {
			Node item = childNodes.item(i);
			if (!(item instanceof Element)) {
				continue;
			}

			Element childElement = (Element) item;
			if (!childElement.getTagName().equals("data")) {
				continue;
			}

			String seriesName = trimToDefault(childElement.getAttribute("series"), DEFAULT_SERIES);
			double xValue = parseDouble(childElement.getAttribute("x"), DEFAULT_X_START + index);
			double yValue = parseDouble(childElement.getAttribute("y"), 0d);

			// autoSort 关闭、允许重复横坐标，保证点序号与 <data> 顺序一致
			XYSeries series = seriesMap.get(seriesName);
			if (series == null) {
				series = new XYSeries(seriesName, false, true);
				seriesMap.put(seriesName, series);
				urls.put(seriesName, new ArrayList<String>());
			}

			series.add(xValue, yValue);
			urls.get(seriesName).add(childElement.getAttribute("url"));

			// 同一系列的多个 <data> 只取第一个有效 color
			if (!seriesColors.containsKey(seriesName)) {
				Color color = parseColor(childElement.getAttribute("color"));
				if (color != null) {
					seriesColors.put(seriesName, color);
				}
			}

			index++;
		}
	}

	/**
	 * 按系列设置颜色，未指定的系列保留默认调色板。
	 *
	 * @param renderer     渲染器
	 * @param seriesNames  系列名称，顺序与数据集一致
	 * @param seriesColors 系列名称到颜色的映射
	 */
	private static void applySeriesColors(XYLineAndShapeRenderer renderer, Set<String> seriesNames, Map<String, Color> seriesColors) {
		int index = 0;
		for (String seriesName : seriesNames) {
			Color color = seriesColors.get(seriesName);
			if (color != null) {
				renderer.setSeriesPaint(index, color);
				// 图例色块与点保持同色
				renderer.setSeriesFillPaint(index, color);
				renderer.setSeriesOutlinePaint(index, color);
			}
			index++;
		}
	}

	/**
	 * 解析颜色取值，支持 {@code #RGB}、{@code #RRGGBB} 与 {@code rgb(r,g,b)} 三种写法。
	 *
	 * @param value 属性值
	 * @return 颜色；无法解析时返回 {@code null}
	 */
	private static Color parseColor(String value) {
		if (value == null) {
			return null;
		}

		String text = value.trim();
		if (text.isEmpty()) {
			return null;
		}

		if (text.regionMatches(true, 0, "rgb(", 0, 4) && text.endsWith(")")) {
			String[] parts = text.substring(4, text.length() - 1).split(",");
			if (parts.length == 3) {
				try {
					return new Color(clamp(Integer.parseInt(parts[0].trim())),
							clamp(Integer.parseInt(parts[1].trim())),
							clamp(Integer.parseInt(parts[2].trim())));
				} catch (NumberFormatException ex) {
					return null;
				}
			}
			return null;
		}

		String hex = text.startsWith("#") ? text.substring(1) : text;
		try {
			if (hex.length() == 3) {
				int r = Integer.parseInt(hex.substring(0, 1), 16);
				int g = Integer.parseInt(hex.substring(1, 2), 16);
				int b = Integer.parseInt(hex.substring(2, 3), 16);
				return new Color(r * 17, g * 17, b * 17);
			}
			if (hex.length() == 6) {
				return new Color(Integer.parseInt(hex, 16));
			}
		} catch (NumberFormatException ex) {
			return null;
		}
		return null;
	}

	/**
	 * 把通道值限制在 0–255。
	 *
	 * @param value 原始值
	 * @return 合法通道值
	 */
	private static int clamp(int value) {
		return Math.max(0, Math.min(255, value));
	}

	/**
	 * 解析数值，为空或格式非法时返回默认值。
	 *
	 * @param value        属性值
	 * @param defaultValue 默认值
	 * @return 解析结果
	 */
	private static double parseDouble(String value, double defaultValue) {
		if (value == null || value.trim().isEmpty()) {
			return defaultValue;
		}
		try {
			return Double.parseDouble(value.trim());
		} catch (NumberFormatException ex) {
			return defaultValue;
		}
	}

	/**
	 * 去除首尾空白，空串返回默认值。
	 *
	 * @param value        原始值
	 * @param defaultValue 默认值
	 * @return 去空白后的值或默认值
	 */
	private static String trimToDefault(String value, String defaultValue) {
		if (value == null || value.trim().isEmpty()) {
			return defaultValue;
		}
		return value.trim();
	}
}

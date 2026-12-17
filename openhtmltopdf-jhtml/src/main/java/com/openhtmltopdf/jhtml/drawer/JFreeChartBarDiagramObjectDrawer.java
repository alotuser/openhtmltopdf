package com.openhtmltopdf.jhtml.drawer;

import com.openhtmltopdf.extend.FSObjectDrawer;
import com.openhtmltopdf.extend.OutputDevice;
import com.openhtmltopdf.extend.OutputDeviceGraphicsDrawer;
import com.openhtmltopdf.jhtml.support.JFreeChartAttrs;
import com.openhtmltopdf.jhtml.support.JFreeChartColorSupport;
import com.openhtmltopdf.jhtml.support.JFreeChartFontSupport;
import com.openhtmltopdf.jhtml.support.JFreeChartTheme;
import com.openhtmltopdf.render.RenderingContext;
import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartRenderingInfo;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.entity.ChartEntity;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.urls.CategoryURLGenerator;
import org.jfree.data.category.CategoryDataset;
import org.jfree.data.category.DefaultCategoryDataset;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.awt.*;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 柱状图抽屉，注册类型 {@code jfreechart/bar}。
 *
 * <p>
 * {@code <object>} 上的属性：
 * </p>
 * <ul>
 * <li>{@code title}：图表标题；</li>
 * <li>{@code series-label}：系列轴标题；</li>
 * <li>{@code categories-label}：分类轴标题。</li>
 * </ul>
 *
 * <p>
 * 每个 {@code <data>} 子元素是一根柱子，属性含义：
 * </p>
 * <ul>
 * <li>{@code series}：系列名称，同一系列共用一种颜色与图例项；</li>
 * <li>{@code category}：分类名称，即横轴刻度；</li>
 * <li>{@code value}：数值，必填；</li>
 * <li>{@code fill}：系列颜色，支持 {@code #RGB}、{@code #RRGGBB}、{@code rgb(r,g,b)}，
 * 同一系列以第一个有效值生效，省略时使用默认调色板；</li>
 * <li>{@code url}：该柱子的链接，可省略。</li>
 * </ul>
 *
 * <p>
 * 示例：
 * </p>
 * <pre>
 * &lt;object type="jfreechart/bar" style="width:400px;height:300px;" title="月度销量"
 *         series-label="销量" categories-label="月份"&gt;
 *   &lt;data series="2025" category="1月" value="120" fill="#2980b9" url="#m1"/&gt;
 *   &lt;data series="2025" category="2月" value="180"/&gt;
 *   &lt;data series="2026" category="1月" value="200" fill="#e74c3c"/&gt;
 *   &lt;data series="2026" category="2月" value="240"/&gt;
 * &lt;/object&gt;
 * </pre>
 */
public class JFreeChartBarDiagramObjectDrawer implements FSObjectDrawer {

	/** 图表配色，由 {@code JhtmlKit#chartTheme} 注入。 */
	private final JFreeChartTheme chartTheme;

	/**
	 * 使用默认配色。
	 */
	public JFreeChartBarDiagramObjectDrawer() {
		this(JFreeChartTheme.create());
	}

	/**
	 * 使用指定配色。
	 *
	 * @param chartTheme 图表配色，{@code null} 时使用默认主题
	 */
	public JFreeChartBarDiagramObjectDrawer(JFreeChartTheme chartTheme) {
		this.chartTheme = chartTheme == null ? JFreeChartTheme.create() : chartTheme;
	}

	/**
	 * 把图表的链接热区换算为输出坐标系。
	 *
	 * @param renderingInfo 本次绘制产生的图表渲染信息
	 * @param dotsPerPixel  每像素点数，用于把 CSS 像素放大到设备坐标
	 * @return 图形到链接的映射，没有链接时返回 {@code null}
	 */
	static Map<Shape, String> buildShapeLinkMap(ChartRenderingInfo renderingInfo, int dotsPerPixel) {
		Map<Shape, String> linkShapes = null;
		AffineTransform scaleTransform = new AffineTransform();
		scaleTransform.scale(dotsPerPixel, dotsPerPixel);
		for (Object entity : renderingInfo.getEntityCollection().getEntities()) {
			if (!(entity instanceof ChartEntity))
				continue;
			ChartEntity chartEntity = (ChartEntity) entity;
			Shape shape = chartEntity.getArea();
			String url = chartEntity.getURLText();
			if (url != null) {
				if (linkShapes == null)
					linkShapes = new HashMap<>();
				linkShapes.put(scaleTransform.createTransformedShape(shape), url);
			}
		}
		return linkShapes;
	}

	@SuppressWarnings("unchecked")
	@Override
	public Map<Shape, String> drawObject(Element e, final double x, final double y, final double width, final double height, OutputDevice outputDevice, RenderingContext ctx, final int dotsPerPixel) {
		DefaultCategoryDataset dataset = new DefaultCategoryDataset();
		NodeList childNodes = e.getChildNodes();
		final Map<String, String> urls = new HashMap<>();
		// 系列颜色：同一系列以首个有效 fill 为准
		final Map<String, Color> seriesColors = new HashMap<>();
		for (int i = 0; i < childNodes.getLength(); i++) {
			Node item = childNodes.item(i);
			if (!(item instanceof Element))
				continue;
			Element childElement = (Element) item;
			String tagName = ((Element) item).getTagName();
			if (!tagName.equals(JFreeChartAttrs.TAG_DATA))
				continue;
			String series = childElement.getAttribute(JFreeChartAttrs.ATTR_SERIES);
			String categorie = childElement.getAttribute(JFreeChartAttrs.ATTR_CATEGORY);
			double value = Double.parseDouble(childElement.getAttribute(JFreeChartAttrs.ATTR_VALUE));
			String url = childElement.getAttribute(JFreeChartAttrs.ATTR_URL);
			dataset.setValue(value, series, categorie);
			urls.put(series + ":" + categorie, url);
			if (!seriesColors.containsKey(series)) {
				Color color = JFreeChartColorSupport.of(childElement);
				if (color != null) {
					seriesColors.put(series, color);
				}
			}
		}

		final JFreeChart chart1 = ChartFactory.createBarChart(e.getAttribute(JFreeChartAttrs.ATTR_TITLE), e.getAttribute(JFreeChartAttrs.ATTR_SERIES_LABEL), e.getAttribute(JFreeChartAttrs.ATTR_CATEGORIES_LABEL), dataset);
		// 按 <object> 属性或 CSS 计算样式设置图表字体，取不到时保持默认外观；配色取本抽屉的主题
		JFreeChartFontSupport.applyFromStyle(chart1, e, ctx, outputDevice, chartTheme);
		// 按系列顺序套用 fill 颜色，未指定的系列保留默认调色板
		CategoryPlot plot = (CategoryPlot) chart1.getPlot();
		List<Comparable<?>> seriesKeys = dataset.getRowKeys();
		for (int i = 0; i < seriesKeys.size(); i++) {
			Color color = seriesColors.get(String.valueOf(seriesKeys.get(i)));
			if (color != null) {
				plot.getRenderer().setSeriesPaint(i, color);
			}
		}
		plot.getRenderer().setDefaultItemURLGenerator(new CategoryURLGenerator() {
			@Override
			public String generateURL(CategoryDataset dataset, int series, int category) {
				return urls.get(dataset.getRowKey(series) + ":" + dataset.getColumnKey(category));
			}
		});
		final ChartRenderingInfo renderingInfo = new ChartRenderingInfo();
		outputDevice.drawWithGraphics((float) x, (float) y, (float) width / dotsPerPixel, (float) height / dotsPerPixel, new OutputDeviceGraphicsDrawer() {
			@Override
			public void render(Graphics2D graphics2D) {
				chart1.draw(graphics2D, new Rectangle2D.Float(0f, 0f, (float) (width / dotsPerPixel), (float) (height / dotsPerPixel)), renderingInfo);
			}
		});

		return buildShapeLinkMap(renderingInfo, dotsPerPixel);
	}
}


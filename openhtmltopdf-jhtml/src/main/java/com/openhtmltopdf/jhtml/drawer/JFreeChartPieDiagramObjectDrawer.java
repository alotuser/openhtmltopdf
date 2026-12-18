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
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.urls.PieURLGenerator;
import org.jfree.data.general.DefaultPieDataset;
import org.jfree.data.general.PieDataset;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import java.awt.*;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.Map;

import static com.openhtmltopdf.jhtml.drawer.JFreeChartBarDiagramObjectDrawer.buildShapeLinkMap;

/**
 * 饼图抽屉，注册类型 {@code jfreechart/pie}。
 *
 * <p>
 * {@code <object>} 上的属性：
 * </p>
 * <ul>
 * <li>{@code title}：图表标题。</li>
 * <li>{@code pie-label}：标签位置，{@code inside} 画在扇区内部（默认），{@code outside} 排在饼图外侧并画引线。</li>
 * </ul>
 *
 * <p>
 * 每个 {@code <data>}（也兼容 {@code <td>}）子元素是一个扇区，属性含义：
 * </p>
 * <ul>
 * <li>{@code name}：扇区名称，显示在扇区标签上；</li>
 * <li>{@code value}：数值，必填；</li>
 * <li>{@code fill}：扇区颜色，支持 {@code #RGB}、{@code #RRGGBB}、{@code rgb(r,g,b)}，
 * 省略时使用默认调色板；</li>
 * <li>{@code url}：该扇区的链接，可省略。</li>
 * </ul>
 *
 * <p>
 * 示例：
 * </p>
 * <pre>
 * &lt;object type="jfreechart/pie" style="width:300px;height:260px;" title="销售占比"&gt;
 *   &lt;data name="苹果" value="23.2" fill="#e74c3c" url="#apple"/&gt;
 *   &lt;data name="梨" value="43.2" fill="#27ae60"/&gt;
 *   &lt;data name="橙子" value="33.6"/&gt;
 * &lt;/object&gt;
 * </pre>
 */
public class JFreeChartPieDiagramObjectDrawer implements FSObjectDrawer {

	/** 图表配色，由 {@code JhtmlKit#chartTheme} 注入。 */
	private final JFreeChartTheme chartTheme;

	/**
	 * 使用默认配色。
	 */
	public JFreeChartPieDiagramObjectDrawer() {
		this(JFreeChartTheme.create());
	}

	/**
	 * 使用指定配色。
	 *
	 * @param chartTheme 图表配色，{@code null} 时使用默认主题
	 */
	public JFreeChartPieDiagramObjectDrawer(JFreeChartTheme chartTheme) {
		this.chartTheme = chartTheme == null ? JFreeChartTheme.create() : chartTheme;
	}

	@Override
	public Map<Shape, String> drawObject(Element e, final double x, final double y, final double width, final double height, OutputDevice outputDevice, RenderingContext ctx, final int dotsPerPixel) {
		DefaultPieDataset<String> dataset = new DefaultPieDataset<>();
		NodeList childNodes = e.getChildNodes();
		final Map<String, String> urls = new HashMap<>();
		// 扇区颜色：每个 <data> 一个 fill，未指定的扇区保留默认调色板
		final Map<String, Color> sectionColors = new HashMap<>();
		for (int i = 0; i < childNodes.getLength(); i++) {
			Node item = childNodes.item(i);
			if (!(item instanceof Element))
				continue;
			Element childElement = (Element) item;
			String tagName = ((Element) item).getTagName();
			if (!tagName.equals(JFreeChartAttrs.TAG_DATA) && !tagName.equals(JFreeChartAttrs.TAG_TD))
				continue;
			String name = childElement.getAttribute(JFreeChartAttrs.ATTR_NAME);
			double value = Double.parseDouble(childElement.getAttribute(JFreeChartAttrs.ATTR_VALUE));
			String url = childElement.getAttribute(JFreeChartAttrs.ATTR_URL);
			dataset.setValue(name, value);
			urls.put(name, url);
			Color color = JFreeChartColorSupport.of(childElement);
			if (color != null) {
				sectionColors.put(name, color);
			}
		}

		final JFreeChart chart1 = ChartFactory.createPieChart(e.getAttribute(JFreeChartAttrs.ATTR_TITLE), dataset, false, false, true);
		// 按 <object> 属性或 CSS 计算样式设置图表字体，取不到时保持默认外观；配色取本抽屉的主题
		JFreeChartFontSupport.applyFromStyle(chart1, e, ctx, outputDevice, chartTheme);
		PiePlot<?> plot = (PiePlot<?>) chart1.getPlot();
		for (Map.Entry<String, Color> entry : sectionColors.entrySet()) {
			plot.setSectionPaint(entry.getKey(), entry.getValue());
		}
		// 标签位置先由主题决定（默认画在扇区内部），这里只处理 <object> 上的显式覆盖
		String pieLabel = e.getAttribute(JFreeChartAttrs.ATTR_PIE_LABEL);
		if (JFreeChartAttrs.PIE_LABEL_OUTSIDE.equalsIgnoreCase(pieLabel)) {
			plot.setSimpleLabels(false);
		} else if (JFreeChartAttrs.PIE_LABEL_INSIDE.equalsIgnoreCase(pieLabel)) {
			plot.setSimpleLabels(true);
		}
		plot.setURLGenerator(new PieURLGenerator() {
			@Override
			@SuppressWarnings({"rawtypes"})
			public String generateURL(PieDataset dataset, Comparable key, int pieIndex) {
				return urls.get(key.toString());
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


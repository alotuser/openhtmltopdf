package com.openhtmltopdf.jhtml.drawer;

import static com.openhtmltopdf.jhtml.drawer.JFreeChartBarDiagramObjectDrawer.buildShapeLinkMap;

import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Rectangle2D;
import java.util.HashMap;
import java.util.Map;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartRenderingInfo;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.urls.CategoryURLGenerator;
import org.jfree.data.category.CategoryDataset;
import org.jfree.data.category.DefaultCategoryDataset;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import com.openhtmltopdf.extend.FSObjectDrawer;
import com.openhtmltopdf.extend.OutputDevice;
import com.openhtmltopdf.extend.OutputDeviceGraphicsDrawer;
import com.openhtmltopdf.jhtml.support.JFreeChartFontSupport;
import com.openhtmltopdf.render.RenderingContext;

public class JFreeChartLineDiagramObjectDrawer implements FSObjectDrawer {

	@Override
	public Map<Shape, String> drawObject(Element e, final double x, final double y, final double width, final double height, OutputDevice outputDevice, RenderingContext ctx, final int dotsPerPixel) {
		DefaultCategoryDataset dataset = new DefaultCategoryDataset();
		NodeList childNodes = e.getChildNodes();
		final Map<String, String> urls = new HashMap<>();
		for (int i = 0; i < childNodes.getLength(); i++) {
			Node item = childNodes.item(i);
			if (!(item instanceof Element))
				continue;
			Element childElement = (Element) item;
			if (!childElement.getTagName().equals("data"))
				continue;
			String series = childElement.getAttribute("series");
			String category = childElement.getAttribute("category");
			double value = Double.parseDouble(childElement.getAttribute("value"));
			String url = childElement.getAttribute("url");
			dataset.setValue(value, series, category);
			urls.put(series + ":" + category, url);
		}

		final JFreeChart chart = ChartFactory.createLineChart(e.getAttribute("title"), e.getAttribute("series-label"), e.getAttribute("categories-label"), dataset);
		// 按 <object> 属性或 CSS 计算样式设置图表字体，取不到时保持默认外观
		JFreeChartFontSupport.applyFromStyle(chart, e, ctx, outputDevice);
		CategoryPlot plot = chart.getCategoryPlot();
		plot.getRenderer().setDefaultItemURLGenerator(new CategoryURLGenerator() {
			@Override
			public String generateURL(CategoryDataset ds, int series, int category) {
				return urls.get(ds.getRowKey(series) + ":" + ds.getColumnKey(category));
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

}


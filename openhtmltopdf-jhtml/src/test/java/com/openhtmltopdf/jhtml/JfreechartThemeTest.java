package com.openhtmltopdf.jhtml;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

import com.openhtmltopdf.jhtml.support.JFreeChartTheme;

import cn.alotus.core.io.resource.ResourceUtil;

/**
 * Renders the same charts with the default theme and with a kit level custom theme.
 *
 * <p>
 * Colours come from {@link JhtmlKit#chartTheme}, not from the document, so one kit renders the
 * white default, another a tinted plot background with a darker grid line, and a third a dark
 * theme that also recolours titles, axis labels, tick labels and the legend. Comparing the three
 * pairs of output shows that the theme reaches both the Java2D and the PDF path.
 * </p>
 */
public class JfreechartThemeTest {

	/**
	 * Renders {@code ext/jfreechart-plain.html} twice into
	 * {@code target/test-output/JfreechartThemeTest}.
	 *
	 * @param args not used
	 * @throws IOException if the HTML cannot be read or an output cannot be written
	 */
	public static void main(String[] args) throws IOException {

		String resHtml = "ext/jfreechart-plain.html";
		String html = ResourceUtil.readUtf8Str(resHtml);
		URL fonts = ResourceUtil.getResource("fonts");

		// 官方默认：不设置主题，绘图区保持标准主题的浅灰
		JhtmlKit defaultKit = kit(fonts);
		defaultKit.toPng(html, TestOut.path(resHtml + ".default.png"));
		defaultKit.toPdf(html, TestOut.path(resHtml + ".default.pdf"));

		// 简单主题：白底 + 浅灰网格线
		JhtmlKit simpleKit = kit(fonts);
		simpleKit.chartTheme(JFreeChartTheme.simple());
		simpleKit.toPng(html, TestOut.path(resHtml + ".simple.png"));
		simpleKit.toPdf(html, TestOut.path(resHtml + ".simple.pdf"));

		// kit 级自定义配色：浅灰蓝绘图区 + 深一档网格线 + 蓝色系调色板
		JhtmlKit themedKit = kit(fonts);
		themedKit.chartTheme(JFreeChartTheme.create()
				.chartBackground("#ffffff")
				.plotBackground("#eef3f8")
				.gridLine("#9db3c8")
				.seriesPaints("#3a7ca5", "#2f9e79", "#c9a227"));
		themedKit.toPng(html, TestOut.path(resHtml + ".custom.png"));
		themedKit.toPdf(html, TestOut.path(resHtml + ".custom.pdf"));

		// 深色预设：直接复用 JFreeChart 源码 createDarknessTheme 的配色
		JhtmlKit darkKit = kit(fonts);
		darkKit.chartTheme(JFreeChartTheme.darkness());
		darkKit.toPng(html, TestOut.path(resHtml + ".dark.png"));
		darkKit.toPdf(html, TestOut.path(resHtml + ".dark.pdf"));

		// 无 fill 的内联样例：颜色只由系列调色板决定，用来验证 seriesPaints
		String paletteHtml = "<html><body>"
				+ "<object type=\"jfreechart/bar\" style=\"width:480px;height:230px;\" title=\"系列调色板\""
				+ " categories-label=\"分类\" series-label=\"数值\">"
				+ "<data series=\"甲\" category=\"一月\" value=\"120\"/>"
				+ "<data series=\"甲\" category=\"二月\" value=\"180\"/>"
				+ "<data series=\"乙\" category=\"一月\" value=\"90\"/>"
				+ "<data series=\"乙\" category=\"二月\" value=\"130\"/>"
				+ "<data series=\"丙\" category=\"一月\" value=\"60\"/>"
				+ "<data series=\"丙\" category=\"二月\" value=\"100\"/>"
				+ "</object></body></html>";

		JhtmlKit paletteKit = kit(fonts);
		paletteKit.chartTheme(JFreeChartTheme.create()
				.seriesPaints("#3a7ca5", "#2f9e79", "#c9a227"));
		paletteKit.toPng(paletteHtml, TestOut.path("palette.png"));

		JhtmlKit darkPaletteKit = kit(fonts);
		darkPaletteKit.chartTheme(JFreeChartTheme.darkness());
		darkPaletteKit.toPng(paletteHtml, TestOut.path("palette-dark.png"));

		System.out.println("done:" + TestOut.path(resHtml + ".custom.png"));
	}

	/**
	 * Creates a kit with the sample fonts and page size.
	 *
	 * @param fonts font directory resource
	 * @return configured kit
	 */
	private static JhtmlKit kit(URL fonts) {
		JhtmlKit htmlRender = JhtmlKit.create(BufferedImage.TYPE_INT_RGB);
		htmlRender.addFontDirectory(fonts.getPath());
		htmlRender.pageWidth(600f);
		htmlRender.pageHeight(1000f);
		htmlRender.scale(1f);
		return htmlRender;
	}
}

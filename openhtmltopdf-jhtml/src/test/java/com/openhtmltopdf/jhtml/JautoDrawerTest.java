package com.openhtmltopdf.jhtml;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

import javax.imageio.ImageIO;

import cn.alotus.core.io.resource.ResourceUtil;

/**
 * Checks that {@link JhtmlKit} registers the SVG, MathML and JFreeChart drawers from the HTML
 * content.
 *
 * <p>{@code 8.html} holds a MathML {@code <math>} element and an inline {@code <svg>}, while
 * {@code ext/jfreechart.html} holds {@code <object type="jfreechart/...">} charts. Neither
 * {@code BuilderConfig.WITH_SVG}, {@code WITH_MATHML} nor {@code WITH_CHART} is passed, so the
 * output relies on the automatic detection alone; the same documents are rendered with detection
 * turned off as a reference.</p>
 */
public class JautoDrawerTest {

	/**
	 * Renders six images into {@code target/test-output/JautoDrawerTest}.
	 *
	 * @param args not used
	 * @throws IOException if the HTML cannot be read or an image cannot be written
	 */
	public static void main(String[] args) throws IOException {

		URL fonts = ResourceUtil.getResource("fonts");

		// 8.html: SVG and MathML detection; unclosed tags need jsoup normalisation first
		String svgHtml = ResourceUtil.readUtf8Str("8.html");
		render(svgHtml, fonts, true, "auto-drawer-on.png", 800f, 2400f, true);
		render(svgHtml, fonts, false, "auto-drawer-off.png", 800f, 2400f, true);

		// ext/jfreechart.html: chart drawer detection, no WITH_CHART passed
		String chartHtml = ResourceUtil.readUtf8Str("ext/jfreechart.html");
		render(chartHtml, fonts, true, "auto-chart-on.png", 560f, 2600f, false);
		render(chartHtml, fonts, false, "auto-chart-off.png", 560f, 2600f, false);

		// false positives: the same words only in comments, scripts and text
		render(fakeHtml(), fonts, true, "auto-fake-on.png", 400f, 200f, false);
		render(fakeHtml(), fonts, false, "auto-fake-off.png", 400f, 200f, false);
	}

	/**
	 * Builds an HTML document that only mentions the drawer markers in a comment, a script and
	 * plain text.
	 *
	 * @return HTML without any real SVG, MathML or chart element
	 */
	private static String fakeHtml() {
		return "<html><body style=\"font-family:Karla;font-size:12px;\">"
				+ "<p>说明文字：&lt;svg&gt;、.svg、jfreechart/pie、&lt;math&gt; 都只是举例。</p>"
				+ "<!-- <svg width='10' height='10'><rect width='10' height='10'/></svg> -->"
				+ "<!-- <object type=\"jfreechart/pie\"></object> -->"
				+ "<script>var t = '<svg></svg>'; var u = 'jfreechart/pie';</script>"
				+ "</body></html>";
	}

	/**
	 * Renders one page with the given page size and writes it as PNG.
	 *
	 * @param html       HTML document to render
	 * @param fonts      font directory taken from the test resources
	 * @param autoDrawer whether the drawers are detected from the content
	 * @param fileName   name of the output file
	 * @param width      page width
	 * @param height     page height
	 * @param useJsoup   whether the HTML is normalised with jsoup first
	 * @throws IOException if the rendering or the write fails
	 */
	private static void render(String html, URL fonts, boolean autoDrawer, String fileName, float width, float height,
			boolean useJsoup) throws IOException {
		JhtmlKit kit = JhtmlKit.create(BufferedImage.TYPE_INT_RGB);
		kit.addFontDirectory(fonts.getPath());
		kit.pageWidth(width);
		kit.pageHeight(height);
		kit.scale(1f);
		kit.autoDrawer(autoDrawer);
		if (useJsoup) {
			kit.useJsoup();
		}

		ImageIO.write(kit.toImage(html), "PNG", TestOut.file(fileName));
		System.out.println("autoDrawer=" + kit.autoDrawer() + " -> " + fileName);
	}
}

package com.openhtmltopdf.jhtml;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

import cn.alotus.core.io.resource.ResourceUtil;

/**
 * Renders the chart display switches.
 *
 * <p>
 * {@code show-title}, {@code show-axis-title} and {@code show-legend} each default to shown, so a
 * document without them keeps the full chart. The sample renders four charts: everything shown,
 * title and axis titles hidden, everything but the axes hidden, and a pie chart without title and
 * legend.
 * </p>
 */
public class JfreechartPlainTest {

	/**
	 * Renders {@code ext/jfreechart-plain.html} into {@code target/test-output/JfreechartPlainTest}.
	 *
	 * @param args not used
	 * @throws IOException if the HTML cannot be read or the image cannot be written
	 */
	public static void main(String[] args) throws IOException {

		String resHtml = "ext/jfreechart-plain.html";
		String html = ResourceUtil.readUtf8Str(resHtml);
		URL fonts = ResourceUtil.getResource("fonts");

		JhtmlKit htmlRender = JhtmlKit.create(BufferedImage.TYPE_INT_RGB);
		htmlRender.addFontDirectory(fonts.getPath());
		htmlRender.pageWidth(800f);
		htmlRender.pageHeight(1000f);
		htmlRender.scale(1f);

		htmlRender.toPng(html, TestOut.path(resHtml + ".png"));

		try (java.io.OutputStream os = new java.io.FileOutputStream(TestOut.path(resHtml + ".pdf"))) {
			htmlRender.toPdf(html, os);
		}

		System.out.println("done:" + TestOut.path(resHtml + ".png"));
	}
}

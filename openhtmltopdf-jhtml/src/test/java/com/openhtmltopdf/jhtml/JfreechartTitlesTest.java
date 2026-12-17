package com.openhtmltopdf.jhtml;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

import cn.alotus.core.io.resource.ResourceUtil;

/**
 * Renders the title visibility switch and the per position switches.
 *
 * <p>
 * {@code show-title} is the master switch: {@code false} hides the chart title, the titles of both
 * axes and the legend at once. When it stays on, the single switches work independently:
 * {@code show-left-title} for the value axis title, {@code show-bottom-title} for the category axis
 * title together with the legend. The sample renders everything, everything hidden through the
 * master switch, and only the top title kept through the single switches.
 * </p>
 */
public class JfreechartTitlesTest {

	/**
	 * Renders {@code ext/jfreechart-titles.html} into {@code target/test-output/JfreechartTitlesTest}.
	 *
	 * @param args not used
	 * @throws IOException if the HTML cannot be read or an output cannot be written
	 */
	public static void main(String[] args) throws IOException {

		String resHtml = "ext/jfreechart-titles.html";
		String html = ResourceUtil.readUtf8Str(resHtml);
		URL fonts = ResourceUtil.getResource("fonts");

		JhtmlKit htmlRender = JhtmlKit.create(BufferedImage.TYPE_INT_RGB);
		htmlRender.addFontDirectory(fonts.getPath());
		htmlRender.pageWidth(480f);
		htmlRender.pageHeight(900f);
		htmlRender.scale(1f);

		htmlRender.toPng(html, TestOut.path(resHtml + ".png"));

		try (java.io.OutputStream os = new java.io.FileOutputStream(TestOut.path(resHtml + ".pdf"))) {
			htmlRender.toPdf(html, os);
		}

		System.out.println("done:" + TestOut.path(resHtml + ".png"));
	}
}

package com.openhtmltopdf.jhtml;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

import com.openhtmltopdf.jhtml.config.BuilderConfig;

import cn.alotus.core.io.resource.ResourceUtil;

public class JfreechartTest {

	public static void main(String[] args) throws IOException {

		String resHtml = "ext/jfreechart.html";
		String html = ResourceUtil.readUtf8Str(resHtml);
		URL fonts = ResourceUtil.getResource("fonts");

		JhtmlKit htmlRender = JhtmlKit.create(BufferedImage.TYPE_INT_RGB);
		htmlRender.addFontDirectory(fonts.getPath());
		htmlRender.pageWidth(800f);
		htmlRender.pageHeight(300f);
		htmlRender.scale(1f);
		htmlRender.loggingEnabled(true);

		// register several builder configurations at once; each render call applies them in order
//		htmlRender.configures(
//				BuilderConfig.WITH_CHART
//		);

		htmlRender.toPng(html, TestOut.path(resHtml + ".png"));

		System.out.println("log:" + htmlRender.logString());

	}

}

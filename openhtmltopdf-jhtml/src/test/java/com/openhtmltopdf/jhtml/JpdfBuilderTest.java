package com.openhtmltopdf.jhtml;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URL;

import com.openhtmltopdf.jhtml.api.JpdfRendererBuilder;
import com.openhtmltopdf.jhtml.config.BuilderConfig;

import cn.alotus.core.io.resource.ResourceUtil;

/**
 * {@link JpdfRendererBuilder} 用法示例：不经过 JhtmlKit，直接构建 PDF。
 *
 * <p>
 * 字体只需 {@code addFontDirectory} 一处：目录里的字体按「文件名（不含扩展名）」注册，
 * 同时登记给图表字体支持；{@code useFont} 的各个重载都由该构建器收口，无需再手工调用
 * {@code JFreeChartFontSupport}。
 * </p>
 */
public class JpdfBuilderTest {

	public static void main(String[] args) throws IOException {

		String resHtml = "ext/jfreechart.html";
		String html = ResourceUtil.readUtf8Str(resHtml);
		URL fonts = ResourceUtil.getResource("fonts");

		JpdfRendererBuilder builder = JpdfRendererBuilder.create();
		builder.addFontDirectory(fonts.getPath());
		builder.configure(BuilderConfig.WITH_CHART, BuilderConfig.WITH_SVG, BuilderConfig.WITH_MATHML,
				BuilderConfig.WITH_LTR);
		builder.withHtmlContent(html, null);

		try (OutputStream os = new FileOutputStream(TestOut.path("jpdf-builder.html.pdf"))) {
			builder.toStream(os).run();
		}

		System.out.println("done:" + TestOut.path("jpdf-builder.html.pdf"));
	}
}

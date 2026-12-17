package com.openhtmltopdf.jhtml;

import java.io.IOException;
import java.net.URL;

import cn.alotus.core.io.resource.ResourceUtil;

/**
 * JFreeChart 图表转 PDF 的示例。
 *
 * <p>
 * 与 {@link JfreechartTest} 渲染同一份 {@code ext/jfreechart.html}，区别只在于输出 PDF。
 * 字体只需 {@link JhtmlKit#addFontDirectory(String)} 一处：目录里的字体文件按「文件名」注册，
 * {@code TestFont.ttf} 即注册为字体族 {@code TestFont}，HTML 正文与图表文字都用得到，不需要再为
 * 图表单独注册别的族名。
 * </p>
 *
 * <p>
 * 图表文字由 AWT 绘制，字体实例来自 {@code JFreeChartFontSupport}：PDF 输出下渲染上下文不携带 AWT
 * 字体，若只按族名构造字体，而该族名并非本机已安装字体，{@code getFamily()} 会退化成逻辑字体族
 * {@code Dialog}，此时依赖 AWT 字形绘制的文本（例如旋转的纵轴标题，JFreeChart 内部用
 * {@code TextLayout#draw} 绘制文字轮廓）会显示成系统默认字体。因此注册字体目录时会把字体文件一并交给
 * {@code JFreeChartFontSupport}，由文件创建真实字形的字体，并用字体内部真实族名再注册一次，
 * 使 PDF 侧按族名查字体时也能命中，不会出现
 * {@code could not find the glyphId for the character} 报错。
 * </p>
 */
public class JfreechartPdfTest {

	public static void main(String[] args) throws IOException {

		String resHtml = "ext/jfreechart.html";
		String html = ResourceUtil.readUtf8Str(resHtml);
		URL fonts = ResourceUtil.getResource("fonts");

		JhtmlKit htmlRender = JhtmlKit.create();
		// 目录内字体按文件名注册：TestFont.ttf -> TestFont
		htmlRender.addFontDirectory(fonts.getPath());
		htmlRender.loggingEnabled(true);

		htmlRender.toPdf(html, TestOut.path(resHtml + ".pdf"));

		System.out.println("log:" + htmlRender.logString());
	}

}

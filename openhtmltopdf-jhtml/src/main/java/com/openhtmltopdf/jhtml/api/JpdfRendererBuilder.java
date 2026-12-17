package com.openhtmltopdf.jhtml.api;

import java.awt.Font;
import java.io.File;
import java.io.InputStream;
import java.util.EnumSet;
import java.util.Set;

import com.openhtmltopdf.extend.FSSupplier;
import com.openhtmltopdf.jhtml.config.BuilderConfig;
import com.openhtmltopdf.jhtml.config.BuilderConfig.BaseBuilderConfig;
import com.openhtmltopdf.jhtml.support.JFreeChartFontSupport;
import com.openhtmltopdf.jhtml.support.JhtmlFontSource;
import com.openhtmltopdf.outputdevice.helper.FontCache;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;

import cn.alotus.core.io.file.FileNameUtil;

/**
 * PDF 渲染构建器：在 {@link PdfRendererBuilder} 基础上统一管理字体注册、字体缓存与 {@code useFont}。
 *
 * <p>
 * 所有 {@code useFont} 重载都被收口到这里：注册给渲染器的同时，一并登记到
 * {@link JFreeChartFontSupport}，供 PDF 中依赖 AWT 字形绘制的图表文字（如 JFreeChart 旋转的坐标轴标题）
 * 使用同一份字体。字体文件内部声明的真实族名与传入族名不同时，两个族名都会登记，
 * 避免一边按别名找、一边按真实族名找而对不上。
 * </p>
 *
 * <p>
 * 字体实例统一由官方 {@link FontCache} 缓存：文件按路径与修改时间，字节按内容哈希，
 * 流按 {@link FSSupplier#cacheKey()}。需要整体失效时调用 {@link #clearFontCache()}。
 * </p>
 *
 * <pre>{@code
 * JpdfRendererBuilder.create()
 *         .addFontDirectory("src/test/resources/fonts")
 *         .withHtmlContent(html, null)
 *         .toStream(out)
 *         .run();
 * }</pre>
 */
public class JpdfRendererBuilder extends PdfRendererBuilder {

	/** 默认字重：常规体。 */
	private static final int DEFAULT_FONT_WEIGHT = 400;

	/** 注册字体时覆盖的用途：文档正文、SVG 内容、MathML 内容。 */
	private static final Set<FSFontUseCase> FONT_USE_CASES = EnumSet.of(
			FSFontUseCase.DOCUMENT, FSFontUseCase.SVG, FSFontUseCase.MATHML);

	protected JpdfRendererBuilder() {
	}

	/**
	 * 创建 PDF 渲染构建器。
	 *
	 * @return 新的构建器实例
	 */
	public static JpdfRendererBuilder create() {
		return new JpdfRendererBuilder();
	}

	/**
	 * 注册字体文件（默认字重、常规字形、字体子集）。
	 *
	 * <p>
	 * 各重载统一转到六参版本：父类的两参与五参重载内部使用 {@code this.useFont(...)} 虚调用，
	 * 若经由它们转发，登记逻辑会随虚调用再执行一次，同一字体族会被重复注册、渲染时重复解析。
	 * 这里直接调用父类六参版本，它只做状态登记，不再回调本类。
	 * </p>
	 */
	@Override
	public PdfRendererBuilder useFont(File fontFile, String fontFamily) {
		return useFont(fontFile, fontFamily, DEFAULT_FONT_WEIGHT, FontStyle.NORMAL, true, FONT_USE_CASES);
	}

	@Override
	public PdfRendererBuilder useFont(File fontFile, String fontFamily, Integer fontWeight, FontStyle fontStyle, boolean subset) {
		return useFont(fontFile, fontFamily, fontWeight, fontStyle, subset, FONT_USE_CASES);
	}

	@Override
	public PdfRendererBuilder useFont(File fontFile, String fontFamily, Integer fontWeight, FontStyle fontStyle, boolean subset, Set<FSFontUseCase> fontUsedFor) {
		registerFileFont(fontFile, fontFamily);
		return super.useFont(fontFile, fontFamily, fontWeight, fontStyle, subset, fontUsedFor);
	}

	@Override
	public PdfRendererBuilder useFont(FSSupplier<InputStream> supplier, String fontFamily) {
		return useFont(supplier, fontFamily, DEFAULT_FONT_WEIGHT, FontStyle.NORMAL, true, FONT_USE_CASES);
	}

	@Override
	public PdfRendererBuilder useFont(FSSupplier<InputStream> supplier, String fontFamily, Integer fontWeight, FontStyle fontStyle, boolean subset) {
		return useFont(supplier, fontFamily, fontWeight, fontStyle, subset, FONT_USE_CASES);
	}

	@Override
	public PdfRendererBuilder useFont(FSSupplier<InputStream> supplier, String fontFamily, Integer fontWeight, FontStyle fontStyle, boolean subset, Set<FSFontUseCase> useFontFlags) {
		// 流供应器只登记传入的族名：探测真实族名需要先取一次流，对线上字体代价过高
		registerSupplierFont(supplier, fontFamily);
		return super.useFont(supplier, fontFamily, fontWeight, fontStyle, subset, useFontFlags);
	}

	/**
	 * 注册目录下的全部字体文件，字体族名称取文件名（不含扩展名）。
	 *
	 * <p>
	 * 内部调用 {@link #useFont(File, String)}，因此图表字体登记一并完成。
	 * </p>
	 *
	 * @param fontDirectory 字体目录
	 * @return this，便于链式调用
	 */
	public JpdfRendererBuilder addFontDirectory(String fontDirectory) {
		if (fontDirectory == null || fontDirectory.trim().isEmpty()) {
			return this;
		}

		File directory = new File(fontDirectory);
		String[] names = directory.isDirectory() ? directory.list() : null;
		if (names == null) {
			return this;
		}

		for (String name : names) {
			String lower = name.toLowerCase();
			if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) {
				continue;
			}
			File fontFile = new File(directory, name);
			useFont(fontFile, FileNameUtil.mainName(fontFile));
		}
		return this;
	}

	/**
	 * 注册字体文件，并登记到图表字体支持。
	 *
	 * <p>
	 * 字体族名称取文件名（不含扩展名）时可直接用 {@link #useFont(File, String)}；
	 * 本方法一次性给出字重、字形与是否子集化。
	 * </p>
	 *
	 * @param fontFile   字体文件
	 * @param fontFamily 字体族名称
	 * @param fontWeight 字重，常规体 400，粗体 700
	 * @param fontStyle  字形
	 * @param subset     是否对 PDF 字体做子集化
	 * @return this，便于链式调用
	 */
	public JpdfRendererBuilder addFont(File fontFile, String fontFamily, int fontWeight, FontStyle fontStyle, boolean subset) {
		useFont(fontFile, fontFamily, fontWeight, fontStyle, subset);
		return this;
	}

	/**
	 * 注册内存中的字体字节，适用于打包进 jar 的字体资源。
	 *
	 * @param fontBytes  字体字节
	 * @param fontFamily 字体族名称
	 * @return this，便于链式调用
	 */
	public JpdfRendererBuilder addFont(byte[] fontBytes, String fontFamily) {
		JhtmlFontSource source = JhtmlFontSource.of(fontBytes);
		if (source != null) {
			JFreeChartFontSupport.registerFont(fontFamily, source);
			super.useFont(source.supplier(), fontFamily, DEFAULT_FONT_WEIGHT, FontStyle.NORMAL, true);
		}
		return this;
	}

	/**
	 * 依次应用配置项，与 Java2D 侧共用 {@link BuilderConfig} 里定义的配置。
	 *
	 * @param configs 配置项
	 * @return this，便于链式调用
	 */
	public JpdfRendererBuilder configure(BaseBuilderConfig... configs) {
		if (configs != null) {
			for (BaseBuilderConfig config : configs) {
				if (config != null) {
					config.configure(this);
				}
			}
		}
		return this;
	}

	/**
	 * 清空进程级字体缓存。
	 *
	 * <p>
	 * 适用于字体内容在固定路径或固定地址下发生变化、缓存无法自动感知的场景。
	 * </p>
	 */
	public static void clearFontCache() {
		FontCache.invalidateAll();
	}

	/**
	 * 登记字体文件来源：登记传入族名，并在真实族名不同时一并登记。
	 *
	 * <p>
	 * 真实族名必须同时注册到渲染器：图表文字的 AWT 字体由字体文件创建，族名是字体内部声明的
	 * 真实族名，PDF 侧按该族名查字体，查不到就会落回内置字体并缺失中文字形。
	 * </p>
	 *
	 * @param fontFile   字体文件
	 * @param fontFamily 字体族名称
	 */
	private void registerFileFont(File fontFile, String fontFamily) {
		JhtmlFontSource source = JhtmlFontSource.of(fontFile);
		if (source == null) {
			return;
		}

		JFreeChartFontSupport.registerFont(fontFamily, source);

		String realFamily = realFamilyOf(source);
		if (realFamily != null && !realFamily.equalsIgnoreCase(fontFamily)) {
			JFreeChartFontSupport.registerFont(realFamily, source);
			super.useFont(fontFile, realFamily, DEFAULT_FONT_WEIGHT, FontStyle.NORMAL, true);
		}
	}

	/**
	 * 登记流供应器来源。
	 *
	 * @param supplier   字体流供应器
	 * @param fontFamily 字体族名称
	 */
	private static void registerSupplierFont(FSSupplier<InputStream> supplier, String fontFamily) {
		JFreeChartFontSupport.registerFont(fontFamily, JhtmlFontSource.of(supplier));
	}

	/**
	 * 读取字体来源声明的真实族名。
	 *
	 * @param source 字体来源
	 * @return 真实族名；来源不可读时返回 {@code null}
	 */
	private static String realFamilyOf(JhtmlFontSource source) {
		Font font = source.load();
		return font == null ? null : font.getFamily();
	}
}

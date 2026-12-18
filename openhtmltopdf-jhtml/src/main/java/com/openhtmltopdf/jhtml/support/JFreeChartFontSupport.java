package com.openhtmltopdf.jhtml.support;

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jfree.chart.JFreeChart;
import org.jfree.chart.StandardChartTheme;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.Plot;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.title.TextTitle;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.openhtmltopdf.css.constants.IdentValue;
import com.openhtmltopdf.css.style.CalculatedStyle;
import com.openhtmltopdf.css.value.FontSpecification;
import com.openhtmltopdf.extend.OutputDevice;
import com.openhtmltopdf.java2d.Java2DFont;
import com.openhtmltopdf.java2d.font.AWTFSFont;
import com.openhtmltopdf.outputdevice.helper.FontCache;
import com.openhtmltopdf.pdfboxout.PdfBoxFSFont;
import com.openhtmltopdf.pdfboxout.PdfBoxFontResolver.FontDescription;
import com.openhtmltopdf.render.FSFont;
import com.openhtmltopdf.render.RenderingContext;

/**
 * JFreeChart 字体支持工具。
 *
 * <p>
 * 图表字体优先取 {@code <object>} 元素上的字体属性，其次取渲染时的 CSS 计算样式（即文档中通过
 * {@code body}、{@code object} 等选择器设置的字体，含继承值），全程不使用
 * {@code ChartFactory.setChartTheme(...)} 这类全局状态，因此同一进程内不同文档可以使用不同字体且互不影响。
 * </p>
 *
 * <p>
 * 字体实例取自 openhtmltopdf 自身的字体解析缓存：通过
 * {@link RenderingContext#getFont(FontSpecification)} 取得的 {@link FSFont} 在 Java2D 输出下持有已解析并缓存的
 * {@link Font} 实例（{@link Java2DFont} 或 {@link AWTFSFont}），本工具直接复用该实例，并按需派生字号，
 * 不再自行创建字体对象。
 * </p>
 *
 * <p>
 * PDF 输出下 {@link FSFont} 只保存 PDF 字形，不携带 AWT 字体实例。此时通过
 * {@link OutputDevice#useGraphicsFont(FontSpecification)} 把 CSS 字体告知输出设备，
 * 由设备按字体族重新解析 PDF 字体，因此本地字体、流式字体与线上字体（{@code @font-face}、URL 字体）
 * 都走同一条路径，不需要额外登记字体文件。
 * </p>
 *
 * <p>
 * 显式属性（均可不写）：
 * </p>
 * <ul>
 * <li>{@code font-family}：字体族名称，写了就不再读取 CSS 计算样式；</li>
 * <li>{@code font-size}：基础字号，默认 12；</li>
 * <li>{@code font-weight}：取值为 {@code bold} 或数值 {@code 700} 及以上时使用粗体；</li>
 * <li>{@code font-style}：取值为 {@code italic} 时使用斜体；</li>
 * <li>{@code title-font-size}、{@code axis-font-size}、{@code tick-font-size}：
 * 分别覆盖标题、坐标轴标题（同时用于图例与饼图扇区标签）、刻度的字号。</li>
 * </ul>
 */
public final class JFreeChartFontSupport {

	/** 默认基础字号。 */
	private static final float DEFAULT_FONT_SIZE = 12f;

	/**
	 * 已登记的字体来源，键为字体族名称。
	 *
	 * <p>
	 * PDF 输出下渲染上下文不携带 AWT 字体实例，若只按族名构造 {@link Font}，所给族名并非操作系统已装字体时，
	 * {@link Font#getFamily()} 会退化为 {@code Dialog}，此时任何依赖 AWT 字形绘制的文本（例如 JFreeChart
	 * 旋转的坐标轴标题，其内部用 {@code TextLayout#draw} 绘制文字轮廓）都会变成系统默认字体的字形。
	 * 登记字体来源后即可用真实字形创建字体，保证这类文本与文档字体一致。
	 * </p>
	 */
	private static final Map<String, JhtmlFontSource> FONT_SOURCES = new ConcurrentHashMap<>();

	private JFreeChartFontSupport() {
	}

	/**
	 * 登记字体族名称与字体来源的对应关系，供 PDF 输出构造图表字体时使用。
	 *
	 * <p>
	 * 字体族名称应与 CSS 中 {@code font-family} 的取值一致（通常为字体文件名去除扩展名）。
	 * 同一族名重复登记时以首次登记为准；来源为空时不做登记。
	 * </p>
	 *
	 * @param family 字体族名称
	 * @param source 字体来源，可以是文件、内存字节或流供应器
	 */
	public static void registerFont(String family, JhtmlFontSource source) {
		if (family == null || family.trim().isEmpty() || source == null) {
			return;
		}
		FONT_SOURCES.putIfAbsent(family.trim(), source);
	}

	/**
	 * 登记字体族名称与字体文件的对应关系，供 PDF 输出构造图表字体时使用。
	 *
	 * <p>
	 * 字体族名称应与 CSS 中 {@code font-family} 的取值一致（通常为字体文件名去除扩展名）。
	 * 同一族名重复登记时以首次登记为准；文件不存在或不可读时不做登记。
	 * </p>
	 *
	 * @param family   字体族名称
	 * @param fontFile 字体文件，支持 {@code .ttf} 与 {@code .otf}
	 */
	public static void registerFontFile(String family, File fontFile) {
		registerFont(family, JhtmlFontSource.of(fontFile));
	}

	/**
	 * 读取字体文件的真实族名，即字体内部声明的族名，与 CSS 别名（文件名）不同。
	 *
	 * <p>
	 * PDF 输出按字体族查找字体，登记字体文件时若只登记文件名别名，用真实字体文件构造的 AWT 字体
	 * 仍会因族名对不上而落回默认字体，因此需要同时登记真实族名。
	 * </p>
	 *
	 * <p>
	 * 字体实例取自官方 {@link FontCache}，同一文件只解析一次。
	 * </p>
	 *
	 * @param fontFile 字体文件
	 * @return 真实族名；文件不可读或格式不支持时返回 {@code null}
	 */
	public static String realFamilyName(File fontFile) {
		if (fontFile == null || !fontFile.isFile()) {
			return null;
		}
		try {
			return FontCache.getTrueTypeFont(fontFile).getFamily();
		} catch (IOException | FontFormatException ex) {
			return null;
		}
	}

	/**
	 * 设置图表字体：先读 {@code <object>} 上的字体属性，未指定时读取 CSS 计算样式。
	 *
	 * <p>
	 * 两种来源都取不到字体族时不做任何改动，保持 JFreeChart 默认外观。
	 * </p>
	 *
	 * @param chart         图表对象
	 * @param objectElement {@code <object>} 元素
	 * @param ctx           渲染上下文，用于读取 CSS 计算样式并向其字体缓存取字体实例
	 * @param outputDevice  输出设备，用于把 CSS 字体告知 PDF 等按族名解析字体的设备
	 */
	public static void applyFromStyle(JFreeChart chart, Element objectElement, RenderingContext ctx, OutputDevice outputDevice) {
		applyFromStyle(chart, objectElement, ctx, outputDevice, JFreeChartTheme.create());
	}

	/**
	 * 设置图表配色与字体：配色取传入的主题，字体仍按文档样式解析。
	 *
	 * <p>
	 * 两种来源都取不到字体族时只套用配色，字体保持 JFreeChart 默认外观。
	 * </p>
	 *
	 * @param chart         图表对象
	 * @param objectElement {@code <object>} 元素
	 * @param ctx           渲染上下文，用于读取 CSS 计算样式并向其字体缓存取字体实例
	 * @param outputDevice  输出设备，用于把 CSS 字体告知 PDF 等按族名解析字体的设备
	 * @param chartTheme    图表配色，{@code null} 时使用默认主题
	 */
	public static void applyFromStyle(JFreeChart chart, Element objectElement, RenderingContext ctx, OutputDevice outputDevice, JFreeChartTheme chartTheme) {
		if (chart == null || objectElement == null) {
			return;
		}

		// 配色先套上，后面取不到字体族提前返回时背景与网格线也已生效
		applyColors(chart, chartTheme);
		// 可见性与字体无关，同样放在提前返回之前
		applyVisibility(chart, objectElement, chartTheme);

		String family = trimToNull(objectElement.getAttribute("font-family"));
		float size;
		boolean bold;
		boolean italic;
		Font baseFont;

		if (family != null) {
			// 显式属性优先，但仍向渲染上下文的字体缓存取实例
			size = parseFloat(objectElement.getAttribute("font-size"), DEFAULT_FONT_SIZE);
			bold = isBold(objectElement.getAttribute("font-weight"));
			italic = "italic".equalsIgnoreCase(objectElement.getAttribute("font-style"));
			baseFont = resolveAwtFont(ctx, family, size, bold, italic);
		} else {
			FontSpecification spec = resolveFontSpecification(objectElement, ctx);
			if (spec == null || spec.families == null || spec.families.length == 0) {
				return;
			}

			family = trimToNull(spec.families[0]);
			if (family == null) {
				return;
			}

			size = resolveFontSizePx(spec, ctx);
			bold = isBoldWeight(spec.fontWeight);
			italic = spec.fontStyle == IdentValue.ITALIC;
			baseFont = resolveAwtFont(ctx, spec);
		}

		if (baseFont == null) {
			// 上下文与字体文件都提供不了字形时不接管，交由框架自行回退
			baseFont = baseFont(family, bold, italic);
		}
		if (baseFont == null) {
			return;
		}

		float titleSize = parseFloat(objectElement.getAttribute("title-font-size"), size * 1.5f);
		float axisSize = parseFloat(objectElement.getAttribute("axis-font-size"), size);
		float tickSize = parseFloat(objectElement.getAttribute("tick-font-size"), size * 0.9f);

		apply(chart, baseFont, titleSize, axisSize, tickSize, chartTheme);
	}

	/**
	 * 按属性隐藏标题、坐标轴标题与图例，只留坐标轴与刻度。
	 *
	 * <p>
	 * {@code show-title} 是总开关：为 {@code false} 时顶部标题、左侧标题、底部标题与图例
	 * 一起隐藏，此时不再看单项开关。总开关为真时，再看两个单项开关，各自独立生效：
	 * {@code show-left-title} 管左侧纵轴标题，{@code show-bottom-title} 同时管底部横轴标题
	 * 与底部图例。未写或取值无法识别时一律按显示处理。
	 * </p>
	 *
	 * <p>
	 * 总开关没写时取主题的默认值，{@link JFreeChartTheme#simple()} 默认就是隐藏，
	 * 这样白底简洁版只留坐标轴与图形；其它主题默认显示。
	 * </p>
	 *
	 * <p>
	 * 旧写法仍可读：{@code show-axis-title} 同时管左侧与底部，{@code show-legend} 等同
	 * {@code show-bottom-title}。新旧同时出现时以新写法为准。
	 * </p>
	 *
	 * @param chart         图表对象
	 * @param objectElement {@code <object>} 元素
	 * @param chartTheme    图表配色，{@code null} 时按主题默认显示处理
	 */
	private static void applyVisibility(JFreeChart chart, Element objectElement, JFreeChartTheme chartTheme) {

		// 总开关关闭：标题、两侧轴标题与图例一起隐藏
		if (!isShown(allTitles(objectElement, chartTheme))) {
			hideTitles(chart);
			hideAxisTitle(chart.getPlot(), true);
			hideAxisTitle(chart.getPlot(), false);
			hideLegend(chart);
			return;
		}

		if (!isShown(attribute(objectElement, JFreeChartAttrs.ATTR_SHOW_LEFT_TITLE,
				JFreeChartAttrs.ATTR_SHOW_AXIS_TITLE))) {
			hideAxisTitle(chart.getPlot(), true);
		}

		// 底部开关同时管底部标题与底部图例
		if (!isShown(attribute(objectElement, JFreeChartAttrs.ATTR_SHOW_BOTTOM_TITLE,
				JFreeChartAttrs.ATTR_SHOW_AXIS_TITLE, JFreeChartAttrs.ATTR_SHOW_LEGEND))) {
			hideAxisTitle(chart.getPlot(), false);
			hideLegend(chart);
		}
	}

	/**
	 * 取总开关的值：{@code show-title} 写了以它为准，没写用主题的默认值。
	 *
	 * @param objectElement {@code <object>} 元素
	 * @param chartTheme    图表配色，{@code null} 时按显示处理
	 * @return 需要返回的开关取值，{@code true} 表示显示标题与图例
	 */
	private static String allTitles(Element objectElement, JFreeChartTheme chartTheme) {
		String value = objectElement.getAttribute(JFreeChartAttrs.ATTR_SHOW_TITLE);
		if (value != null && !value.isEmpty()) {
			return value;
		}
		return chartTheme == null || chartTheme.showTitles() ? "true" : "false";
	}

	/**
	 * 取属性值，按顺序找第一个写了值的属性，前面的优先。
	 *
	 * @param element {@code <object>} 元素
	 * @param names   属性名，新写法在前，旧写法在后
	 * @return 属性值，全部未写时返回空串
	 */
	private static String attribute(Element element, String... names) {
		for (String name : names) {
			String value = element.getAttribute(name);
			if (value != null && !value.isEmpty()) {
				return value;
			}
		}
		return "";
	}

	/**
	 * 去掉图表标题与全部副标题。
	 *
	 * @param chart 图表对象
	 */
	private static void hideTitles(JFreeChart chart) {
		chart.setTitle((TextTitle) null);
		while (chart.getSubtitleCount() > 0) {
			chart.removeSubtitle(chart.getSubtitle(0));
		}
	}

	/**
	 * 去掉图例，没有图例时不做改动。
	 *
	 * @param chart 图表对象
	 */
	private static void hideLegend(JFreeChart chart) {
		if (chart.getLegend() != null) {
			chart.removeLegend();
		}
	}

	/**
	 * 清空单个坐标轴的标题，坐标轴与刻度保持不变。
	 *
	 * @param plot 图表的绘图区
	 * @param left {@code true} 清左侧纵轴标题，{@code false} 清底部横轴标题
	 */
	private static void hideAxisTitle(Plot plot, boolean left) {
		if (plot instanceof CategoryPlot) {
			CategoryPlot categoryPlot = (CategoryPlot) plot;
			if (left) {
				categoryPlot.getRangeAxis().setLabel(null);
			} else {
				categoryPlot.getDomainAxis().setLabel(null);
			}
		} else if (plot instanceof XYPlot) {
			XYPlot xyPlot = (XYPlot) plot;
			if (left) {
				xyPlot.getRangeAxis().setLabel(null);
			} else {
				xyPlot.getDomainAxis().setLabel(null);
			}
		}
	}

	/**
	 * 解析显示开关，未写或取值无法识别时按显示处理。
	 *
	 * @param value 属性值
	 * @return {@code false} 表示隐藏
	 */
	private static boolean isShown(String value) {
		String text = trimToNull(value);
		if (text == null) {
			return true;
		}
		return !("false".equalsIgnoreCase(text) || "0".equals(text) || "no".equalsIgnoreCase(text)
				|| "off".equalsIgnoreCase(text));
	}

	/**
	 * 只套用主题配色，不接管字体。
	 *
	 * <p>
	 * 取不到字体族时调用，保证背景与网格线的颜色照常生效，字体仍由框架回退。
	 * </p>
	 *
	 * @param chart 图表对象
	 */
	public static void applyColors(JFreeChart chart) {
		applyColors(chart, JFreeChartTheme.create());
	}

	/**
	 * 按给定主题套用配色，不接管字体。
	 *
	 * <p>
	 * 取不到字体族时调用，保证背景与网格线的颜色照常生效，字体仍由框架回退。
	 * </p>
	 *
	 * @param chart      图表对象
	 * @param chartTheme 图表配色，{@code null} 时使用默认主题
	 */
	public static void applyColors(JFreeChart chart, JFreeChartTheme chartTheme) {
		apply(chart, null, 0f, 0f, 0f, chartTheme);
	}

 

 

	/**
	 * 为指定字体族、字号与字形向渲染上下文的字体缓存取 AWT 字体实例。
	 *
	 * @param ctx    渲染上下文，可以为 {@code null}
	 * @param family 字体族名称
	 * @param size   字号（像素）
	 * @param bold   是否粗体
	 * @param italic 是否斜体
	 * @return AWT 字体实例；上下文不支持时返回 {@code null}
	 */
	private static Font resolveAwtFont(RenderingContext ctx, String family, float size, boolean bold, boolean italic) {
		if (ctx == null) {
			return null;
		}

		FontSpecification spec = new FontSpecification();
		spec.families = new String[] { family };
		spec.size = toDots(ctx, size);
		spec.fontWeight = bold ? IdentValue.FONT_WEIGHT_700 : IdentValue.NORMAL;
		spec.fontStyle = italic ? IdentValue.ITALIC : IdentValue.NORMAL;
		spec.variant = IdentValue.NORMAL;

		return resolveAwtFont(ctx, spec);
	}

	/**
	 * 按字体描述向渲染上下文的字体缓存取 AWT 字体实例。
	 *
	 * <p>
	 * {@link RenderingContext#getFont(FontSpecification)} 内部按「字体族 + 字号 + 字重 + 字形」缓存
	 * {@link FSFont}，Java2D 输出下该对象即 {@link Java2DFont} 或 {@link AWTFSFont}，
	 * 持有可直接使用的 {@link Font} 实例。
	 * </p>
	 *
	 * @param ctx  渲染上下文，可以为 {@code null}
	 * @param spec 字体描述
	 * @return AWT 字体实例；上下文无法提供字形时返回 {@code null}
	 */
	private static Font resolveAwtFont(RenderingContext ctx, FontSpecification spec) {
		if (ctx == null || spec == null) {
			return null;
		}

		try {
			FSFont fsFont = ctx.getFont(spec);
			List<Font> awtFonts = awtFontsOf(fsFont);
			if (awtFonts != null && !awtFonts.isEmpty()) {
				return awtFonts.get(0);
			}
		} catch (RuntimeException ex) {
			// 字体尚未注册等情况退回进程级缓存
		}
		return null;
	}

	/**
	 * 取出 {@link FSFont} 持有的 AWT 字体列表。
	 *
	 * <p>
	 * Java2D 输出下字体对象直接携带 AWT 实例；PDF 输出下 {@link PdfBoxFSFont} 只保存 PDF 字体描述，
	 * 因此按其字体族、字重与字形从已登记的字体文件取字体（实例来自官方 {@link FontCache}）。
	 * </p>
	 *
	 * @param fsFont 渲染上下文解析出的字体
	 * @return AWT 字体列表；该字体不携带可用字形时返回 {@code null}
	 */
	private static List<Font> awtFontsOf(FSFont fsFont) {
		if (fsFont instanceof Java2DFont) {
			return ((Java2DFont) fsFont).getAWTFonts();
		}
		if (fsFont instanceof AWTFSFont) {
			return ((AWTFSFont) fsFont).getAWTFonts();
		}
		if (fsFont instanceof PdfBoxFSFont) {
			List<FontDescription> descriptions = ((PdfBoxFSFont) fsFont).getFontDescriptions();
			if (descriptions == null || descriptions.isEmpty()) {
				return null;
			}

			List<Font> fonts = new ArrayList<>(descriptions.size());
			for (FontDescription description : descriptions) {
				Font font = awtFontOf(description);
				if (font != null) {
					fonts.add(font);
				}
			}
			return fonts.isEmpty() ? null : fonts;
		}
		return null;
	}

	/**
	 * 按 PDF 字体描述的族名、字重与字形取基础字体，字号为 1，实际字号由调用方派生。
	 *
	 * @param description PDF 字体描述
	 * @return 基础字体；字体族未知或未登记字体文件时返回 {@code null}
	 */
	private static Font awtFontOf(FontDescription description) {
		if (description == null) {
			return null;
		}

		String family = trimToNull(description.getFamily());
		if (family == null) {
			return null;
		}

		boolean bold = description.getWeight() >= 700;
		boolean italic = description.getStyle() == IdentValue.ITALIC;
		return baseFont(family, bold, italic);
	}

	/**
	 * 取基础字体，字号为 1，实际字号由调用方派生。
	 *
	 * <p>
	 * 字体实例完全由框架提供：按字体族取出已登记的 {@link JhtmlFontSource}，由它委托官方
	 * {@link FontCache} 缓存并创建字体；这里不再自建缓存，也不按族名 {@code new Font(...)}，
	 * 避免族名在本机不存在时退化成 {@code Dialog} 字形。
	 * </p>
	 *
	 * <p>
	 * 该族名没有登记字体来源（例如未接入的线上字体）时返回 {@code null}，由调用方放弃接管，
	 * 图表字体交由框架自身的字体回退处理。
	 * </p>
	 *
	 * @param family 字体族名称
	 * @param bold   是否粗体
	 * @param italic 是否斜体
	 * @return 基础字体；未登记字体来源或来源不可读时返回 {@code null}
	 */
	private static Font baseFont(String family, boolean bold, boolean italic) {
		JhtmlFontSource source = family == null ? null : FONT_SOURCES.get(family);
		if (source == null) {
			return null;
		}

		Font font = source.load();
		if (font == null) {
			return null;
		}

		int style = Font.PLAIN;
		if (bold) {
			style |= Font.BOLD;
		}
		if (italic) {
			style |= Font.ITALIC;
		}
		return font.deriveFont(style, 1f);
	}

	/**
	 * 将像素字号换算为 openhtmltopdf 内部使用的点值。
	 *
	 * @param ctx  渲染上下文
	 * @param size 像素字号
	 * @return 内部点值字号
	 */
	private static float toDots(RenderingContext ctx, float size) {
		float dotsPerPixel = ctx.getDotsPerPixel() > 0 ? ctx.getDotsPerPixel() : 1f;
		return size * dotsPerPixel;
	}

	/**
	 * 将字体描述中的字号换算为绘图坐标空间的字号（像素）。
	 *
	 * <p>
	 * {@link FontSpecification#size} 为排版用的点值，图表绘制的坐标空间为 CSS 像素，直接使用会导致文字被放大，
	 * 因此优先通过 {@link RenderingContext#getFontSize2D(FontSpecification)} 取得像素字号。
	 * </p>
	 *
	 * @param spec 字体描述
	 * @param ctx  渲染上下文
	 * @return 像素字号
	 */
	private static float resolveFontSizePx(FontSpecification spec, RenderingContext ctx) {
		try {
			// getFontSize2D 返回内部点值，需除以每像素点数换算为像素
			float dotsPerPixel = ctx.getDotsPerPixel() > 0 ? ctx.getDotsPerPixel() : 1f;
			float size = ctx.getFontSize2D(spec) / dotsPerPixel;
			if (size > 0) {
				return size;
			}
		} catch (RuntimeException ex) {
			// 字体尚未解析时回退到点值
		}
		return spec.size > 0 ? spec.size : DEFAULT_FONT_SIZE;
	}

	/**
	 * 读取 {@code <object>} 元素的 CSS 计算样式，解析其中的字体信息。
	 *
	 * <p>
	 * 为避免上层元素（如 {@code body}）设置的字体被忽略，按「根元素 → body → 目标元素」逐层派生计算样式，
	 * 使继承值能够正确传递。
	 * </p>
	 *
	 * @param objectElement {@code <object>} 元素
	 * @param ctx           渲染上下文
	 * @return 字体描述，无法解析时返回 {@code null}
	 */
	private static FontSpecification resolveFontSpecification(Element objectElement, RenderingContext ctx) {
		if (ctx == null || ctx.getCss() == null) {
			return null;
		}

		CalculatedStyle style = ctx.getCss().getRootElementStyle();
		if (style == null) {
			return null;
		}

		Element body = findBody(objectElement);
		if (body != null && body != objectElement) {
			style = style.deriveStyle(ctx.getCss().getCascadedStyle(body, false));
		}
		style = style.deriveStyle(ctx.getCss().getCascadedStyle(objectElement, false));

		return style.getFont(ctx);
	}

	/**
	 * 查找元素所属文档的 body 元素。
	 *
	 * @param element 元素
	 * @return body 元素，不存在时返回 {@code null}
	 */
	private static Element findBody(Element element) {
		Document document = element.getOwnerDocument();
		if (document == null) {
			return null;
		}
		NodeList bodies = document.getElementsByTagName("body");
		if (bodies.getLength() == 0) {
			return null;
		}
		return (Element) bodies.item(0);
	}

	/**
	 * 设置图表字体：用标准主题的四个字号槽位一次性套到全图。
	 *
	 * <p>
	 * 写法与手写 {@code new StandardChartTheme("中文主题")} 相同，区别只在字体实例来自
	 * openhtmltopdf 的字体缓存（由基础字体派生字号，不重复创建字体族），且主题只作用于传入的
	 * 图表实例，不使用 {@code ChartFactory.setChartTheme(...)} 这类全局状态。
	 * </p>
	 *
	 * <p>
	 * 槽位映射：标题 → {@code extraLargeFont}；副标题 → {@code largeFont}；
	 * 坐标轴标题、图例、饼图扇区标签 → {@code regularFont}；坐标轴刻度 → {@code smallFont}。
	 * </p>
	 *
	 * @param chart     图表对象
	 * @param baseFont  基础字体，取自渲染上下文的字体缓存或进程级缓存
	 * @param titleSize 标题字号（像素）
	 * @param axisSize  坐标轴标题字号（像素），同时用于图例与饼图扇区标签
	 * @param tickSize  刻度文字字号（像素）
	 */
	public static void apply(JFreeChart chart, Font baseFont, float titleSize, float axisSize, float tickSize) {
		apply(chart, baseFont, titleSize, axisSize, tickSize, JFreeChartTheme.create());
	}

	/**
	 * 按主题配色与给定字体设置图表，主题的四个字号槽位一次性套到全图。
	 *
	 * <p>
	 * 配色取 {@link JFreeChartTheme}，未传时不改任何颜色、保持官方标准主题；字体实例来自
	 * openhtmltopdf 的字体缓存（由基础字体派生字号，不重复创建字体族），且主题只作用于传入的
	 * 图表实例，不使用 {@code ChartFactory.setChartTheme(...)} 这类全局状态。
	 * </p>
	 *
	 * <p>
	 * 槽位映射：标题 → {@code extraLargeFont}；副标题 → {@code largeFont}；
	 * 坐标轴标题、图例、饼图扇区标签 → {@code regularFont}；坐标轴刻度 → {@code smallFont}。
	 * </p>
	 *
	 * @param chart      图表对象
	 * @param baseFont   基础字体，取自渲染上下文的字体缓存或进程级缓存，可以为 {@code null}
	 * @param titleSize  标题字号（像素）
	 * @param axisSize   坐标轴标题字号（像素），同时用于图例与饼图扇区标签
	 * @param tickSize   刻度文字字号（像素）
	 * @param chartTheme 图表配色，{@code null} 时使用默认主题
	 */
	public static void apply(JFreeChart chart, Font baseFont, float titleSize, float axisSize, float tickSize,
			JFreeChartTheme chartTheme) {
		if (chart == null) {
			return;
		}

		StandardChartTheme theme = new StandardChartTheme("中文主题");
		// 未传主题时不下发任何颜色，图表外观保持官方标准主题
		JFreeChartTheme colors = chartTheme == null ? JFreeChartTheme.create() : chartTheme;
		colors.apply(theme);

		if (baseFont != null) {
			theme.setExtraLargeFont(derive(baseFont, titleSize, true));
			theme.setLargeFont(derive(baseFont, titleSize * 0.75f, true));
			theme.setRegularFont(derive(baseFont, axisSize, false));
			theme.setSmallFont(derive(baseFont, tickSize, false));
		}
		theme.apply(chart);
		// 饼图标签背景、边框与阴影属于绘图区属性，标准主题不接管
		colors.applyPlotColors(chart.getPlot());
	}

	/**
	 * 按目标字号派生字体，必要时追加粗体。
	 *
	 * @param baseFont 基础字体
	 * @param size     字号（像素）
	 * @param bold     是否粗体
	 * @return 派生后的字体
	 */
	private static Font derive(Font baseFont, float size, boolean bold) {
		int style = bold ? (baseFont.getStyle() | Font.BOLD) : baseFont.getStyle();
		return baseFont.deriveFont(style, Math.max(1, Math.round(size)));
	}

	/**
	 * 解析字号，解析失败时返回默认值。
	 *
	 * @param value        属性值
	 * @param defaultValue 默认值
	 * @return 字号
	 */
	private static float parseFloat(String value, float defaultValue) {
		if (value == null || value.trim().isEmpty()) {
			return defaultValue;
		}
		try {
			return Float.parseFloat(value.trim());
		} catch (NumberFormatException ex) {
			return defaultValue;
		}
	}

	/**
	 * 去除首尾空白，空串返回 {@code null}。
	 *
	 * @param value 原始值
	 * @return 去空白后的值或 {@code null}
	 */
	private static String trimToNull(String value) {
		if (value == null) {
			return null;
		}
		String trimmed = value.trim();
		return trimmed.isEmpty() ? null : trimmed;
	}

	/**
	 * 判断 CSS 字重取值是否表示粗体。
	 *
	 * @param weight 字重取值
	 * @return 是否粗体
	 */
	private static boolean isBoldWeight(IdentValue weight) {
		return weight == IdentValue.BOLD
				|| weight == IdentValue.FONT_WEIGHT_700
				|| weight == IdentValue.FONT_WEIGHT_800
				|| weight == IdentValue.FONT_WEIGHT_900;
	}

	/**
	 * 判断字重属性是否表示粗体。
	 *
	 * @param value 字重属性值
	 * @return 是否粗体
	 */
	private static boolean isBold(String value) {
		if (value == null || value.trim().isEmpty()) {
			return false;
		}
		String weight = value.trim();
		if ("bold".equalsIgnoreCase(weight)) {
			return true;
		}
		try {
			return Integer.parseInt(weight) >= 700;
		} catch (NumberFormatException ex) {
			return false;
		}
	}
}

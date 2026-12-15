package com.openhtmltopdf.jhtml.support;

import java.awt.Font;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.jfree.chart.JFreeChart;
import org.jfree.chart.StandardChartTheme;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import com.openhtmltopdf.css.constants.IdentValue;
import com.openhtmltopdf.css.style.CalculatedStyle;
import com.openhtmltopdf.css.value.FontSpecification;
import com.openhtmltopdf.extend.OutputDevice;
import com.openhtmltopdf.java2d.Java2DFont;
import com.openhtmltopdf.java2d.font.AWTFSFont;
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
	 * 进程级基础字体缓存。
	 *
	 * <p>
	 * 仅在渲染上下文无法提供 AWT 字体实例时使用。缓存键为「字体族 + 字形」，
	 * 值为字号 1 的基础字体，实际绘制字号通过 {@link Font#deriveFont(float)} 派生，
	 * 避免每张图表、每个字号重复创建字体对象。
	 * </p>
	 */
	private static final Map<String, Font> BASE_FONT_CACHE = new ConcurrentHashMap<>();

	private JFreeChartFontSupport() {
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
		if (chart == null || objectElement == null) {
			return;
		}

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
			useGraphicsFont(outputDevice, family, size, bold, italic);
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
			useGraphicsFont(outputDevice, spec);
		}

		if (baseFont == null) {
			// PDF 链路不提供 AWT 字体实例，退化为进程级缓存
			baseFont = baseFont(family, bold, italic);
		}

		float titleSize = parseFloat(objectElement.getAttribute("title-font-size"), size * 1.5f);
		float axisSize = parseFloat(objectElement.getAttribute("axis-font-size"), size);
		float tickSize = parseFloat(objectElement.getAttribute("tick-font-size"), size * 0.9f);

		apply(chart, baseFont, titleSize, axisSize, tickSize);
	}

	/**
	 * 把图表使用的 CSS 字体告知输出设备。
	 *
	 * <p>
	 * PDF 等按字体族重新解析字体的设备由此拿到 CSS 族名，不必从 AWT 字体反查；
	 * Java2D 等直接用 AWT 字体绘制的设备忽略该调用。
	 * </p>
	 *
	 * @param outputDevice 输出设备，可以为 {@code null}
	 * @param spec         字体描述，可以为 {@code null}
	 */
	private static void useGraphicsFont(OutputDevice outputDevice, FontSpecification spec) {
		if (outputDevice == null || spec == null) {
			return;
		}
		outputDevice.useGraphicsFont(spec);
	}

	/**
	 * 按字体族、字号与字形构造字体描述，并告知输出设备。
	 *
	 * @param outputDevice 输出设备，可以为 {@code null}
	 * @param family       字体族名称
	 * @param size         字号（像素）
	 * @param bold         是否粗体
	 * @param italic       是否斜体
	 */
	private static void useGraphicsFont(OutputDevice outputDevice, String family, float size, boolean bold, boolean italic) {
		if (outputDevice == null) {
			return;
		}

		FontSpecification spec = new FontSpecification();
		spec.families = new String[] { family };
		spec.fontWeight = bold ? IdentValue.FONT_WEIGHT_700 : IdentValue.NORMAL;
		spec.fontStyle = italic ? IdentValue.ITALIC : IdentValue.NORMAL;
		spec.variant = IdentValue.NORMAL;
		outputDevice.useGraphicsFont(spec);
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
	 * @return AWT 字体实例；PDF 输出等不携带 AWT 字体时返回 {@code null}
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
	 * @param fsFont 渲染上下文解析出的字体
	 * @return AWT 字体列表；该字体不携带 AWT 实例时返回 {@code null}
	 */
	private static List<Font> awtFontsOf(FSFont fsFont) {
		if (fsFont instanceof Java2DFont) {
			return ((Java2DFont) fsFont).getAWTFonts();
		}
		if (fsFont instanceof AWTFSFont) {
			return ((AWTFSFont) fsFont).getAWTFonts();
		}
		return null;
	}

	/**
	 * 取基础字体，字号为 1，实际字号由调用方派生。
	 *
	 * <p>
	 * 缓存键为「字体族 + 字形」，同一组合在进程内只创建一次。
	 * PDF 输出下该字体的族名不参与 PDF 字体解析（由 {@link OutputDevice#useGraphicsFont(FontSpecification)}
	 * 告知的 CSS 字体族决定），因此线上字体等未安装在本机的族名同样可用。
	 * </p>
	 *
	 * @param family 字体族名称
	 * @param bold   是否粗体
	 * @param italic 是否斜体
	 * @return 基础字体
	 */
	private static Font baseFont(String family, boolean bold, boolean italic) {
		int style = Font.PLAIN;
		if (bold) {
			style |= Font.BOLD;
		}
		if (italic) {
			style |= Font.ITALIC;
		}
		final int fontStyle = style;
		return BASE_FONT_CACHE.computeIfAbsent(family + '#' + style, key -> new Font(family, fontStyle, 1));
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
		if (chart == null || baseFont == null) {
			return;
		}

		StandardChartTheme theme = new StandardChartTheme("中文主题");
		theme.setExtraLargeFont(derive(baseFont, titleSize, true));
		theme.setLargeFont(derive(baseFont, titleSize * 0.75f, true));
		theme.setRegularFont(derive(baseFont, axisSize, false));
		theme.setSmallFont(derive(baseFont, tickSize, false));
		theme.apply(chart);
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

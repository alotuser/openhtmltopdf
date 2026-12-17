package com.openhtmltopdf.jhtml.support;

import java.awt.Color;

import org.w3c.dom.Element;

/**
 * JFreeChart 颜色支持工具。
 *
 * <p>
 * 颜色统一用 {@code fill} 标识，与 SVG 的写法保持一致：既可以写成元素属性
 * （{@code <data fill="#e74c3c"/>}），也可以写成内联样式
 * （{@code <data style="fill:#e74c3c"/>}），两者同时存在时属性优先。
 * </p>
 *
 * <p>
 * 支持的取值格式：
 * </p>
 * <ul>
 * <li>{@code #RGB}、{@code #RRGGBB}：十六进制颜色；</li>
 * <li>{@code rgb(255,0,0)}：十进制通道值，超出 0–255 自动截断。</li>
 * </ul>
 *
 * <p>
 * 解析失败或未设置时返回 {@code null}，由各图表抽屉保留 JFreeChart 默认调色板。
 * </p>
 */
public final class JFreeChartColorSupport {

	/** 颜色标识的属性名。 */
	public static final String FILL = "fill";

	/** 点图历史属性名，仅作兼容读取。 */
	public static final String LEGACY_COLOR = "color";

	private JFreeChartColorSupport() {
	}

	/**
	 * 读取元素上的颜色：先取 {@code fill} 属性，再取内联 {@code style} 中的 {@code fill} 声明。
	 *
	 * @param element 数据元素，可以为 {@code null}
	 * @return 颜色；未设置或无法解析时返回 {@code null}
	 */
	public static Color of(Element element) {
		if (element == null) {
			return null;
		}

		Color color = parse(element.getAttribute(FILL));
		if (color == null) {
			color = parse(styleValue(element.getAttribute("style"), FILL));
		}
		return color;
	}

	/**
	 * 读取元素上的颜色，{@code fill} 取不到时回退到旧的 {@code color} 属性。
	 *
	 * @param element 数据元素，可以为 {@code null}
	 * @return 颜色；未设置或无法解析时返回 {@code null}
	 */
	public static Color ofWithLegacyColor(Element element) {
		Color color = of(element);
		if (color == null && element != null) {
			color = parse(element.getAttribute(LEGACY_COLOR));
		}
		return color;
	}

	/**
	 * 解析颜色取值，支持 {@code #RGB}、{@code #RRGGBB} 与 {@code rgb(r,g,b)} 三种写法。
	 *
	 * @param value 颜色文本
	 * @return 颜色；空值或格式非法时返回 {@code null}
	 */
	public static Color parse(String value) {
		if (value == null) {
			return null;
		}

		String text = value.trim();
		if (text.isEmpty()) {
			return null;
		}

		if (text.regionMatches(true, 0, "rgb(", 0, 4) && text.endsWith(")")) {
			String[] parts = text.substring(4, text.length() - 1).split(",");
			if (parts.length != 3) {
				return null;
			}
			try {
				return new Color(clamp(Integer.parseInt(parts[0].trim())),
						clamp(Integer.parseInt(parts[1].trim())),
						clamp(Integer.parseInt(parts[2].trim())));
			} catch (NumberFormatException ex) {
				return null;
			}
		}

		String hex = text.startsWith("#") ? text.substring(1) : text;
		try {
			if (hex.length() == 3) {
				int r = Integer.parseInt(hex.substring(0, 1), 16);
				int g = Integer.parseInt(hex.substring(1, 2), 16);
				int b = Integer.parseInt(hex.substring(2, 3), 16);
				return new Color(r * 17, g * 17, b * 17);
			}
			if (hex.length() == 6) {
				return new Color(Integer.parseInt(hex, 16));
			}
		} catch (NumberFormatException ex) {
			return null;
		}
		return null;
	}

	/**
	 * 从内联样式文本中取某个声明的值。
	 *
	 * @param style     内联样式，例如 {@code "fill:#e74c3c;color:red"}
	 * @param property  声明名
	 * @return 声明值；不存在时返回 {@code null}
	 */
	private static String styleValue(String style, String property) {
		if (style == null || style.trim().isEmpty()) {
			return null;
		}

		for (String declaration : style.split(";")) {
			int colon = declaration.indexOf(':');
			if (colon <= 0) {
				continue;
			}
			if (property.equalsIgnoreCase(declaration.substring(0, colon).trim())) {
				return declaration.substring(colon + 1).trim();
			}
		}
		return null;
	}

	/**
	 * 把通道值限制在 0–255。
	 *
	 * @param value 原始值
	 * @return 合法通道值
	 */
	private static int clamp(int value) {
		return Math.max(0, Math.min(255, value));
	}
}

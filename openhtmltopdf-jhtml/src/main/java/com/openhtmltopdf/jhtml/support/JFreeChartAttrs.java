package com.openhtmltopdf.jhtml.support;

/**
 * JFreeChart 图表抽屉共用的元素标签名与属性名常量
 *
 * <p>
 * 四个图表抽屉（bar、line、pie、point）读取同一套 {@code <object>} 与 {@code <data>} 属性，
 * 把字面量集中在这里，避免各处写错或改名时漏改
 * </p>
 */
public final class JFreeChartAttrs {

	/* ============================ 元素标签名 ============================ */

	/** 数据子元素标签名 */
	public static final String TAG_DATA = "data";

	/** 饼图兼容的单元格标签名 */
	public static final String TAG_TD = "td";

	/* ============================ 图级属性 ============================ */

	/** 图表标题 */
	public static final String ATTR_TITLE = "title";

	/** 系列轴标题 */
	public static final String ATTR_SERIES_LABEL = "series-label";

	/** 分类轴标题 */
	public static final String ATTR_CATEGORIES_LABEL = "categories-label";

	/** 散点图横轴标题 */
	public static final String ATTR_X_LABEL = "x-label";

	/** 散点图纵轴标题 */
	public static final String ATTR_Y_LABEL = "y-label";

	/**
	 * 总开关：是否显示顶部标题、两侧轴标题与图例，默认显示。
	 *
	 * <p>
	 * 为 {@code false} 时四项一起隐藏，此时下面的单项开关不再参与。
	 * </p>
	 */
	public static final String ATTR_SHOW_TITLE = "show-title";

	/** 左侧标题（纵轴、数值轴标题）开关，默认显示 */
	public static final String ATTR_SHOW_LEFT_TITLE = "show-left-title";

	/** 底部标题与底部图例开关，默认显示；为 {@code false} 时两者一起隐藏 */
	public static final String ATTR_SHOW_BOTTOM_TITLE = "show-bottom-title";

	/** 旧写法，等价于同时设置左侧与底部标题，仅作兼容读取 */
	public static final String ATTR_SHOW_AXIS_TITLE = "show-axis-title";

	/** 旧写法，等价于 {@link #ATTR_SHOW_BOTTOM_TITLE}，仅作兼容读取 */
	public static final String ATTR_SHOW_LEGEND = "show-legend";

	/* ============================ 数据属性 ============================ */

	/** 系列名称，柱状图、折线图、散点图使用 */
	public static final String ATTR_SERIES = "series";

	/** 分类名称，柱状图、折线图使用 */
	public static final String ATTR_CATEGORY = "category";

	/** 数值 */
	public static final String ATTR_VALUE = "value";

	/** 数据点链接 */
	public static final String ATTR_URL = "url";

	/** 扇区名称，饼图使用 */
	public static final String ATTR_NAME = "name";

	/** 横坐标，散点图使用 */
	public static final String ATTR_X = "x";

	/** 纵坐标，散点图使用 */
	public static final String ATTR_Y = "y";

	/**
	 * 饼图每块标签的显示位置，饼图使用。
	 *
	 * <p>
	 * 默认取值 {@code inside}：标签直接画在扇区内部，扇区放不下时该标签不显示，也不画引线。
	 * 写成 {@code outside} 时回到 JFreeChart 的默认外观，标签排在饼图外侧并用一根线连到扇区。
	 * </p>
	 */
	public static final String ATTR_PIE_LABEL = "pie-label";

	/** {@link #ATTR_PIE_LABEL} 的取值：标签放在扇区内部 */
	public static final String PIE_LABEL_INSIDE = "inside";

	/** {@link #ATTR_PIE_LABEL} 的取值：标签放在饼图外侧并用引线连到扇区 */
	public static final String PIE_LABEL_OUTSIDE = "outside";

	private JFreeChartAttrs() {
	}
}

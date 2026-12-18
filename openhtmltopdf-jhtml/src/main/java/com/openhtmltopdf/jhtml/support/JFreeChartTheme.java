package com.openhtmltopdf.jhtml.support;

import java.awt.Color;

import org.jfree.chart.StandardChartTheme;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.plot.DefaultDrawingSupplier;
import org.jfree.chart.plot.PiePlot;
import org.jfree.chart.plot.Plot;
import org.jfree.chart.plot.XYPlot;
import org.jfree.chart.ui.RectangleInsets;

/**
 * JFreeChart 主题配色。
 *
 * <p>
 * 覆盖 {@link StandardChartTheme} 暴露的全部画刷：标题、副标题、图表背景、绘图区背景、绘图区边框、
 * 图例背景、图例文字、坐标轴标题、坐标轴刻度、数据标签文字、网格线、饼图标签连接线、基线、
 * 十字线、阴影、温度计、误差指示与网格带。未设置的项一律沿用标准主题的默认值，设置某一项不会
 * 影响其它项。
 * </p>
 *
 * <p>
 * 默认不下发任何颜色，图表外观与官方标准主题完全一致：绘图区背景是浅灰
 * {@code rgb(192,192,192)}、网格线是白色。需要白色背景时用 {@link #simple()}，
 * 需要深色外观时用 {@link #darkness()}，也可以自建实例只改其中几项。
 * </p>
 *
 * <p>
 * 颜色可以直接给 {@link Color}，也可以给 CSS 文本，支持 {@code #RGB}、{@code #RRGGBB} 与
 * {@code rgb(r,g,b)} 三种写法，规则与 {@code fill} 属性一致。文本无法解析时忽略该次设置。
 * </p>
 *
 * <p>
 * 用法：
 * </p>
 * <pre>
 * JhtmlKit kit = JhtmlKit.create(BufferedImage.TYPE_INT_RGB);
 * kit.chartTheme(JFreeChartTheme.simple());
 *
 * kit.chartTheme(JFreeChartTheme.create()
 * 		.chartBackground("#1f2933")
 * 		.plotBackground("#263238")
 * 		.gridLine("#455a64")
 * 		.title("#ffffff")
 * 		.tickLabel("#b0bec5"));
 * </pre>
 */
public final class JFreeChartTheme {

	/** 简单主题使用的网格线颜色：白底上仍可辨认的浅灰。 */
	public static final Color DEFAULT_GRID_LINE = new Color(0xE6, 0xE6, 0xE6);

	/**
	 * 全透明颜色，用于关掉饼图标签的底框、边框或阴影。
	 *
	 * <p>
	 * 饼图标签的背景、边框、阴影三项是“{@code null} 表示沿用 JFreeChart 默认值”，
	 * 所以关掉它们的写法是传本常量而不是传 {@code null}。
	 * </p>
	 */
	public static final Color TRANSPARENT = new Color(0, 0, 0, 0);

	/** 标题文字颜色，{@code null} 表示沿用标准主题。 */
	private Color title;

	/** 副标题文字颜色，{@code null} 表示沿用标准主题。 */
	private Color subtitle;

	/** 图表背景色，{@code null} 表示沿用标准主题。 */
	private Color chartBackground;

	/** 绘图区背景色，{@code null} 表示沿用标准主题。 */
	private Color plotBackground;

	/** 绘图区边框色，{@code null} 表示沿用标准主题。 */
	private Color plotOutline;

	/** 图例背景色，{@code null} 表示沿用标准主题。 */
	private Color legendBackground;

	/** 图例文字色，{@code null} 表示沿用标准主题。 */
	private Color legendItem;

	/** 坐标轴标题颜色，{@code null} 表示沿用标准主题。 */
	private Color axisLabel;

	/** 坐标轴刻度文字颜色，{@code null} 表示沿用标准主题。 */
	private Color tickLabel;

	/** 数据标签文字颜色，例如饼图扇区标签、柱状图数值标签。 */
	private Color itemLabel;

	/** 横向网格线颜色，{@code null} 表示沿用标准主题。 */
	private Color domainGridline;

	/** 纵向网格线颜色，{@code null} 表示沿用标准主题。 */
	private Color rangeGridline;

	/** 饼图扇区标签的连接线颜色。 */
	private Color labelLink;

	/** 零基线颜色。 */
	private Color baseline;

	/** 十字准线颜色。 */
	private Color crosshair;

	/** 图形阴影颜色。 */
	private Color shadow;

	/** 温度计图形颜色。 */
	private Color thermometer;

	/** 误差指示线颜色。 */
	private Color errorIndicator;

	/** 网格带颜色。 */
	private Color gridBand;

	/** 交替网格带颜色。 */
	private Color gridBandAlternate;

	/** 系列调色板：柱、折线与饼图扇区依次取色，{@code null} 表示沿用标准主题。 */
	private Color[] seriesPaints;

	/** 饼图标签背景色，属于绘图区属性，标准主题不管理。 */
	private Color pieLabelBackground;

	/** 饼图标签边框色，属于绘图区属性，标准主题不管理。 */
	private Color pieLabelOutline;

	/** 饼图标签阴影色，属于绘图区属性，标准主题不管理。 */
	private Color pieLabelShadow;

	/**
	 * 整个饼图底下的投影颜色，属于绘图区属性，标准主题不管理。
	 *
	 * <p>
	 * {@code null} 表示沿用 JFreeChart 默认的浅灰投影，{@link #TRANSPARENT} 表示不画投影。
	 * 注意它与 {@code shadow} 不是一个东西：{@code shadow} 走标准主题，作用于渲染器的阴影。
	 * </p>
	 */
	private Color pieShadow;

	/**
	 * 饼图标签是否直接画在扇区内部，属于绘图区属性，标准主题不管理。
	 *
	 * <p>
	 * 默认 {@code true}：标签叠在扇区上、没有引线，扇区放不下时该块标签不显示。
	 * 设为 {@code false} 时回到 JFreeChart 默认外观，标签排在饼图外侧并画一根引线连到扇区。
	 * {@code <object>} 上的 {@code pie-label} 属性优先级更高，可以逐图覆盖。
	 * </p>
	 */
	private boolean pieSimpleLabels = true;

	/**
	 * 是否显示图表标题、两侧坐标轴标题与图例。
	 *
	 * <p>
	 * 默认 {@code true}。{@link #simple()} 设为 {@code false}，白底简洁版只留坐标轴与图形。
	 * {@code <object>} 上写了 {@code show-title} 时以属性为准，可以逐图覆盖回显示。
	 * </p>
	 */
	private boolean showTitles = true;

	/**
	 * 是否压缩图表四周留白，让图形尽量占满 {@code <object>} 给出的宽高。
	 *
	 * <p>
	 * 默认 {@code false}，保持 JFreeChart 原有边距。{@link #simple()} 设为 {@code true}：
	 * 绘图区自身边距归零、坐标轴贴近绘图区、饼图外圈空隙归零，去掉外框后图形不会缩在中间。
	 * </p>
	 */
	private boolean compactLayout;

	private JFreeChartTheme() {
	}

	/**
	 * 新建一个空主题，不下发任何颜色，图表外观与官方标准主题一致。每次调用返回独立实例。
	 *
	 * @return 空主题，可按需链式设置其中几项
	 */
	public static JFreeChartTheme create() {
		return new JFreeChartTheme();
	}

	/**
	 * 简单主题：图表背景与绘图区背景改为白色，网格线改为浅灰，饼图标签画在扇区内部且只留文字，
	 * 默认隐藏所有标题与图例。
	 *
	 * <p>
	 * 标准主题的绘图区背景是浅灰 {@code rgb(192,192,192)}、网格线是白色，换成白底后网格线会看不见，
	 * 所以同时把网格线压成浅灰。饼图标签默认带浅黄底框、黑色边框和灰色阴影，白底主题里三项都关掉，
	 * 文字直接压在扇区上。标题、两侧坐标轴标题与图例默认也隐藏，只留坐标轴与图形，适合嵌进正文；
	 * 需要标题时在 {@code <object>} 上写 {@code show-title="true"}。其余项仍沿用标准主题。
	 * </p>
	 *
	 * @return 白底版本的简单主题，每次调用返回独立实例
	 */
	public static JFreeChartTheme simple() {
		return create()
				.chartBackground(Color.WHITE)
				.plotBackground(Color.WHITE)
				.gridLine(DEFAULT_GRID_LINE)
				.pieSimpleLabels(true)
				.pieLabelBackground(TRANSPARENT)
				.pieLabelOutline(TRANSPARENT)
				.pieLabelShadow(TRANSPARENT)
				.pieShadow(TRANSPARENT)
				.plotOutline(TRANSPARENT)
				.showTitles(false)
				.compactLayout(true);
	}

	/**
	 * 深色预设，取自 JFreeChart 源码里的 {@code createDarknessTheme}：黑底、白字、黄色绘图区边框，
	 * 系列调色板换成高亮色系，网格线与网格带用半透明白，保证黑底上仍可辨认。
	 *
	 * @return 深色主题，每次调用返回独立实例
	 */
	public static JFreeChartTheme darkness() {
		return create()
				.chartBackground(Color.BLACK)
				.plotBackground(Color.BLACK)
				.plotOutline(Color.YELLOW)
				.title(Color.WHITE)
				.subtitle(Color.WHITE)
				.legendBackground(Color.BLACK)
				.legendItem(Color.WHITE)
				.tickLabel(Color.WHITE)
				.axisLabel(Color.WHITE)
				.itemLabel(Color.WHITE)
				.labelLink(Color.LIGHT_GRAY)
				.baseline(Color.WHITE)
				.crosshair(Color.RED)
				.shadow(Color.DARK_GRAY)
				.errorIndicator(Color.LIGHT_GRAY)
				.gridLine(new Color(255, 255, 255, 40))
				.gridBand(new Color(255, 255, 255, 20))
				.gridBandAlternate(new Color(255, 255, 255, 40))
				.pieLabelBackground("#37474f")
				.pieLabelOutline("#546e7a")
				.pieLabelShadow("#263238")
				.seriesPaints(
						Color.decode("0xFFFF00"), Color.decode("0x0036CC"), Color.decode("0xFF0000"),
						Color.decode("0xFFFF7F"), Color.decode("0x6681CC"), Color.decode("0xFF7F7F"),
						Color.decode("0xFFFFBF"), Color.decode("0x99A6CC"), Color.decode("0xFFBFBF"),
						Color.decode("0xA9A938"), Color.decode("0x2D4587"));
	}

	/** 返回标题文字颜色。 */
	public Color title() {
		return title;
	}

	/**
	 * 设置标题文字颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme title(Color color) {
		this.title = color;
		return this;
	}

	/** 设置标题文字颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme title(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : title(color);
	}

	/** 返回副标题文字颜色。 */
	public Color subtitle() {
		return subtitle;
	}

	/**
	 * 设置副标题文字颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme subtitle(Color color) {
		this.subtitle = color;
		return this;
	}

	/** 设置副标题文字颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme subtitle(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : subtitle(color);
	}

	/** 返回图表背景色。 */
	public Color chartBackground() {
		return chartBackground;
	}

	/**
	 * 设置图表背景色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme chartBackground(Color color) {
		this.chartBackground = color;
		return this;
	}

	/** 设置图表背景色，取值写法同 {@code fill}。 */
	public JFreeChartTheme chartBackground(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : chartBackground(color);
	}

	/** 返回绘图区背景色。 */
	public Color plotBackground() {
		return plotBackground;
	}

	/**
	 * 设置绘图区背景色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme plotBackground(Color color) {
		this.plotBackground = color;
		return this;
	}

	/** 设置绘图区背景色，取值写法同 {@code fill}。 */
	public JFreeChartTheme plotBackground(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : plotBackground(color);
	}

	/** 返回绘图区边框色。 */
	public Color plotOutline() {
		return plotOutline;
	}

	/**
	 * 设置绘图区边框色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme plotOutline(Color color) {
		this.plotOutline = color;
		return this;
	}

	/** 设置绘图区边框色，取值写法同 {@code fill}。 */
	public JFreeChartTheme plotOutline(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : plotOutline(color);
	}

	/** 返回图例背景色。 */
	public Color legendBackground() {
		return legendBackground;
	}

	/**
	 * 设置图例背景色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme legendBackground(Color color) {
		this.legendBackground = color;
		return this;
	}

	/** 设置图例背景色，取值写法同 {@code fill}。 */
	public JFreeChartTheme legendBackground(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : legendBackground(color);
	}

	/** 返回图例文字色。 */
	public Color legendItem() {
		return legendItem;
	}

	/**
	 * 设置图例文字色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme legendItem(Color color) {
		this.legendItem = color;
		return this;
	}

	/** 设置图例文字色，取值写法同 {@code fill}。 */
	public JFreeChartTheme legendItem(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : legendItem(color);
	}

	/** 返回坐标轴标题颜色。 */
	public Color axisLabel() {
		return axisLabel;
	}

	/**
	 * 设置坐标轴标题颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme axisLabel(Color color) {
		this.axisLabel = color;
		return this;
	}

	/** 设置坐标轴标题颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme axisLabel(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : axisLabel(color);
	}

	/** 返回坐标轴刻度文字颜色。 */
	public Color tickLabel() {
		return tickLabel;
	}

	/**
	 * 设置坐标轴刻度文字颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme tickLabel(Color color) {
		this.tickLabel = color;
		return this;
	}

	/** 设置坐标轴刻度文字颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme tickLabel(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : tickLabel(color);
	}

	/** 返回数据标签文字颜色。 */
	public Color itemLabel() {
		return itemLabel;
	}

	/**
	 * 设置数据标签文字颜色，例如饼图扇区标签、柱状图数值标签。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme itemLabel(Color color) {
		this.itemLabel = color;
		return this;
	}

	/** 设置数据标签文字颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme itemLabel(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : itemLabel(color);
	}

	/**
	 * 返回网格线颜色，取纵向网格线的值。
	 *
	 * @return 网格线颜色
	 */
	public Color gridLine() {
		return rangeGridline;
	}

	/**
	 * 同时设置横向与纵向网格线颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme gridLine(Color color) {
		this.domainGridline = color;
		this.rangeGridline = color;
		return this;
	}

	/** 同时设置横纵网格线颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme gridLine(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : gridLine(color);
	}

	/** 返回横向网格线颜色。 */
	public Color domainGridline() {
		return domainGridline;
	}

	/**
	 * 设置横向网格线颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme domainGridline(Color color) {
		this.domainGridline = color;
		return this;
	}

	/** 设置横向网格线颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme domainGridline(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : domainGridline(color);
	}

	/** 返回纵向网格线颜色。 */
	public Color rangeGridline() {
		return rangeGridline;
	}

	/**
	 * 设置纵向网格线颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme rangeGridline(Color color) {
		this.rangeGridline = color;
		return this;
	}

	/** 设置纵向网格线颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme rangeGridline(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : rangeGridline(color);
	}

	/** 返回饼图标签连接线颜色。 */
	public Color labelLink() {
		return labelLink;
	}

	/**
	 * 设置饼图扇区标签的连接线颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme labelLink(Color color) {
		this.labelLink = color;
		return this;
	}

	/** 设置饼图标签连接线颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme labelLink(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : labelLink(color);
	}

	/** 返回零基线颜色。 */
	public Color baseline() {
		return baseline;
	}

	/**
	 * 设置零基线颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme baseline(Color color) {
		this.baseline = color;
		return this;
	}

	/** 设置零基线颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme baseline(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : baseline(color);
	}

	/** 返回十字准线颜色。 */
	public Color crosshair() {
		return crosshair;
	}

	/**
	 * 设置十字准线颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme crosshair(Color color) {
		this.crosshair = color;
		return this;
	}

	/** 设置十字准线颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme crosshair(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : crosshair(color);
	}

	/** 返回图形阴影颜色。 */
	public Color shadow() {
		return shadow;
	}

	/**
	 * 设置图形阴影颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme shadow(Color color) {
		this.shadow = color;
		return this;
	}

	/** 设置图形阴影颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme shadow(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : shadow(color);
	}

	/** 返回温度计图形颜色。 */
	public Color thermometer() {
		return thermometer;
	}

	/**
	 * 设置温度计图形颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme thermometer(Color color) {
		this.thermometer = color;
		return this;
	}

	/** 设置温度计图形颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme thermometer(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : thermometer(color);
	}

	/** 返回误差指示线颜色。 */
	public Color errorIndicator() {
		return errorIndicator;
	}

	/**
	 * 设置误差指示线颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme errorIndicator(Color color) {
		this.errorIndicator = color;
		return this;
	}

	/** 设置误差指示线颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme errorIndicator(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : errorIndicator(color);
	}

	/** 返回网格带颜色。 */
	public Color gridBand() {
		return gridBand;
	}

	/**
	 * 设置网格带颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme gridBand(Color color) {
		this.gridBand = color;
		return this;
	}

	/** 设置网格带颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme gridBand(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : gridBand(color);
	}

	/** 返回交替网格带颜色。 */
	public Color gridBandAlternate() {
		return gridBandAlternate;
	}

	/**
	 * 设置交替网格带颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme gridBandAlternate(Color color) {
		this.gridBandAlternate = color;
		return this;
	}

	/** 设置交替网格带颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme gridBandAlternate(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : gridBandAlternate(color);
	}

	/**
	 * 返回系列调色板。
	 *
	 * @return 系列颜色数组，未设置时返回 {@code null}
	 */
	public Color[] seriesPaints() {
		return seriesPaints;
	}

	/**
	 * 设置系列调色板：柱、折线与饼图扇区按顺序取色，用完后回到第一个颜色。
	 *
	 * <p>
	 * 只替换填充色，描边色、线型与点形状仍沿用标准主题；{@code <data fill>} 显式指定的颜色优先。
	 * </p>
	 *
	 * @param colors 系列颜色，{@code null} 或空数组表示沿用标准主题
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme seriesPaints(Color... colors) {
		this.seriesPaints = colors;
		return this;
	}

	/**
	 * 设置系列调色板，取值写法同 {@code fill}，无法解析的项跳过。
	 *
	 * @param css 依次排列的颜色文本
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme seriesPaints(String... css) {
		if (css == null) {
			return seriesPaints((Color[]) null);
		}

		Color[] colors = new Color[css.length];
		int size = 0;
		for (String item : css) {
			Color color = JFreeChartColorSupport.parse(item);
			if (color != null) {
				colors[size++] = color;
			}
		}

		Color[] parsed = new Color[size];
		System.arraycopy(colors, 0, parsed, 0, size);
		return seriesPaints(parsed);
	}

	/** 返回饼图标签背景色。 */
	public Color pieLabelBackground() {
		return pieLabelBackground;
	}

	/**
	 * 设置饼图标签背景色。
	 *
	 * @param color 颜色，{@code null} 表示沿用 JFreeChart 默认的浅黄，全透明表示不画底框
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme pieLabelBackground(Color color) {
		this.pieLabelBackground = color;
		return this;
	}

	/** 设置饼图标签背景色，取值写法同 {@code fill}。 */
	public JFreeChartTheme pieLabelBackground(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : pieLabelBackground(color);
	}

	/** 返回饼图标签边框色。 */
	public Color pieLabelOutline() {
		return pieLabelOutline;
	}

	/**
	 * 设置饼图标签边框色。
	 *
	 * @param color 颜色，{@code null} 表示沿用 JFreeChart 默认值，全透明表示不画边框
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme pieLabelOutline(Color color) {
		this.pieLabelOutline = color;
		return this;
	}

	/** 设置饼图标签边框色，取值写法同 {@code fill}。 */
	public JFreeChartTheme pieLabelOutline(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : pieLabelOutline(color);
	}

	/** 返回饼图标签阴影色。 */
	public Color pieLabelShadow() {
		return pieLabelShadow;
	}

	/**
	 * 设置饼图标签阴影色。
	 *
	 * @param color 颜色，{@code null} 表示沿用 JFreeChart 默认值，全透明表示不画阴影
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme pieLabelShadow(Color color) {
		this.pieLabelShadow = color;
		return this;
	}

	/** 设置饼图标签阴影色，取值写法同 {@code fill}。 */
	public JFreeChartTheme pieLabelShadow(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : pieLabelShadow(color);
	}

	/** 返回整个饼图底下的投影颜色。 */
	public Color pieShadow() {
		return pieShadow;
	}

	/**
	 * 设置整个饼图底下的投影颜色。
	 *
	 * @param color 颜色，{@code null} 表示沿用 JFreeChart 默认的浅灰投影，全透明表示不画投影
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme pieShadow(Color color) {
		this.pieShadow = color;
		return this;
	}

	/** 设置整个饼图底下的投影颜色，取值写法同 {@code fill}。 */
	public JFreeChartTheme pieShadow(String css) {
		Color color = JFreeChartColorSupport.parse(css);
		return color == null ? this : pieShadow(color);
	}

	/** 返回饼图标签是否画在扇区内部。 */
	public boolean pieSimpleLabels() {
		return pieSimpleLabels;
	}

	/**
	 * 设置饼图标签是否画在扇区内部。
	 *
	 * @param simpleLabels {@code true} 放在扇区内部且不画引线，{@code false} 放在饼图外侧并画引线
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme pieSimpleLabels(boolean simpleLabels) {
		this.pieSimpleLabels = simpleLabels;
		return this;
	}

	/** 返回是否显示图表标题、两侧坐标轴标题与图例。 */
	public boolean showTitles() {
		return showTitles;
	}

	/**
	 * 设置是否显示图表标题、两侧坐标轴标题与图例。
	 *
	 * <p>
	 * 只是默认值：{@code <object>} 上写了 {@code show-title} 时以属性为准。
	 * </p>
	 *
	 * @param showTitles {@code true} 显示，{@code false} 三者一起隐藏
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme showTitles(boolean showTitles) {
		this.showTitles = showTitles;
		return this;
	}

	/** 返回是否压缩图表四周留白。 */
	public boolean compactLayout() {
		return compactLayout;
	}

	/**
	 * 设置是否压缩图表四周留白，让图形尽量占满 {@code <object>} 给出的宽高。
	 *
	 * @param compactLayout {@code true} 压缩留白，{@code false} 保持 JFreeChart 原有边距
	 * @return 当前主题，便于链式调用
	 */
	public JFreeChartTheme compactLayout(boolean compactLayout) {
		this.compactLayout = compactLayout;
		return this;
	}

	/**
	 * 把已设置的颜色套到标准主题上，未设置的项保持标准主题的默认值。
	 *
	 * @param theme 待填充的标准主题
	 */
	void apply(StandardChartTheme theme) {
		if (title != null) {
			theme.setTitlePaint(title);
		}
		if (subtitle != null) {
			theme.setSubtitlePaint(subtitle);
		}
		if (chartBackground != null) {
			theme.setChartBackgroundPaint(chartBackground);
		}
		if (plotBackground != null) {
			theme.setPlotBackgroundPaint(plotBackground);
		}
		if (legendBackground != null) {
			theme.setLegendBackgroundPaint(legendBackground);
		}
		if (legendItem != null) {
			theme.setLegendItemPaint(legendItem);
		}
		if (axisLabel != null) {
			theme.setAxisLabelPaint(axisLabel);
		}
		if (tickLabel != null) {
			theme.setTickLabelPaint(tickLabel);
		}
		if (itemLabel != null) {
			theme.setItemLabelPaint(itemLabel);
		}
		if (domainGridline != null) {
			theme.setDomainGridlinePaint(domainGridline);
		}
		if (rangeGridline != null) {
			theme.setRangeGridlinePaint(rangeGridline);
		}
		if (labelLink != null) {
			theme.setLabelLinkPaint(labelLink);
		}
		if (baseline != null) {
			theme.setBaselinePaint(baseline);
		}
		if (crosshair != null) {
			theme.setCrosshairPaint(crosshair);
		}
		if (shadow != null) {
			theme.setShadowPaint(shadow);
		}
		if (thermometer != null) {
			theme.setThermometerPaint(thermometer);
		}
		if (errorIndicator != null) {
			theme.setErrorIndicatorPaint(errorIndicator);
		}
		if (gridBand != null) {
			theme.setGridBandPaint(gridBand);
		}
		if (gridBandAlternate != null) {
			theme.setGridBandAlternatePaint(gridBandAlternate);
		}
		if (seriesPaints != null && seriesPaints.length > 0) {
			theme.setDrawingSupplier(new DefaultDrawingSupplier(seriesPaints,
					DefaultDrawingSupplier.DEFAULT_OUTLINE_PAINT_SEQUENCE,
					DefaultDrawingSupplier.DEFAULT_STROKE_SEQUENCE,
					DefaultDrawingSupplier.DEFAULT_OUTLINE_STROKE_SEQUENCE,
					DefaultDrawingSupplier.DEFAULT_SHAPE_SEQUENCE));
		}
	}

	/**
	 * 把标准主题管不到的绘图区颜色套到图表上：绘图区边框，以及饼图标签的背景、边框与阴影。
	 *
	 * <p>
	 * 绘图区边框走绘图区自己的 {@code setOutlinePaint}，因为标准主题的 setter 不接受 {@code null}，
	 * 而“全透明 = 不画边框”需要传 {@code null}。
	 * </p>
	 *
	 * @param plot 图表绘图区
	 */
	void applyPlotColors(Plot plot) {
		if (compactLayout) {
			applyCompactLayout(plot);
		}
		if (plotOutline != null) {
			plot.setOutlinePaint(nullable(plotOutline));
		}
		if (!(plot instanceof PiePlot)) {
			return;
		}

		PiePlot<?> piePlot = (PiePlot<?>) plot;
		piePlot.setSimpleLabels(pieSimpleLabels);
		if (pieLabelBackground != null) {
			piePlot.setLabelBackgroundPaint(nullable(pieLabelBackground));
		}
		if (pieLabelOutline != null) {
			piePlot.setLabelOutlinePaint(nullable(pieLabelOutline));
		}
		if (pieLabelShadow != null) {
			piePlot.setLabelShadowPaint(nullable(pieLabelShadow));
		}
		if (pieShadow != null) {
			piePlot.setShadowPaint(nullable(pieShadow));
		}
	}

	/**
	 * 压缩绘图区四周留白，让图形尽量占满对象盒。
	 *
	 * <p>
	 * 三件事：绘图区自身边距归零；坐标轴贴近绘图区；饼图外圈空隙压到只剩阴影位置。
	 * 饼图不压到 0 是因为饼图自带一层向外的阴影，压满后阴影会被对象边界裁掉。
	 * 坐标轴的刻度文字仍占位，那是读数必需的，不压缩。
	 * </p>
	 *
	 * @param plot 图表绘图区
	 */
	private static void applyCompactLayout(Plot plot) {
		plot.setInsets(RectangleInsets.ZERO_INSETS);
		if (plot instanceof PiePlot) {
			((PiePlot<?>) plot).setInteriorGap(0.03);
		} else if (plot instanceof CategoryPlot) {
			((CategoryPlot) plot).setAxisOffset(RectangleInsets.ZERO_INSETS);
		} else if (plot instanceof XYPlot) {
			((XYPlot) plot).setAxisOffset(RectangleInsets.ZERO_INSETS);
		}
	}

	/**
	 * 把“全透明”翻译成 {@code null}，即让 JFreeChart 干脆不画这一层。
	 *
	 * <p>
	 * 直接传 {@code Color(0,0,0,0)} 在 Java2D 下等价于不画，但 PDF 输出会多一层半透明图形，
	 * 所以统一折成 {@code null}。
	 * </p>
	 *
	 * @param color 配置的颜色，可能是 {@link #TRANSPARENT}
	 * @return 交给 JFreeChart 的 paint，不画时为 {@code null}
	 */
	private static Color nullable(Color color) {
		return color.getAlpha() == 0 ? null : color;
	}
}

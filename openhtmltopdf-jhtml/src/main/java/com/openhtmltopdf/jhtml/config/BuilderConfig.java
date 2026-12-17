package com.openhtmltopdf.jhtml.config;

import java.awt.Graphics2D;
import java.io.File;
import java.util.Locale;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.pdfbox.pdmodel.PDDocument;

import com.openhtmltopdf.bidi.support.ICUBidiReorderer;
import com.openhtmltopdf.bidi.support.ICUBidiSplitter;
import com.openhtmltopdf.bidi.support.ICUBreakers;
import com.openhtmltopdf.extend.FSCacheEx;
import com.openhtmltopdf.extend.FSCacheValue;
import com.openhtmltopdf.extend.FSStreamFactory;
import com.openhtmltopdf.extend.FSTextBreaker;
import com.openhtmltopdf.extend.FSTextTransformer;
import com.openhtmltopdf.extend.FSUriResolver;
import com.openhtmltopdf.extend.Hyphenator;
import com.openhtmltopdf.extend.NamespaceHandler;
import com.openhtmltopdf.java2d.api.FSPageProcessor;
import com.openhtmltopdf.java2d.api.Java2DRendererBuilder;
import com.openhtmltopdf.jhtml.api.JhtmlRendererBuilder;
import com.openhtmltopdf.jhtml.drawer.CustomObjectDrawerBinaryTree;
import com.openhtmltopdf.jhtml.drawer.JFreeChartBarDiagramObjectDrawer;
import com.openhtmltopdf.jhtml.drawer.JFreeChartLineDiagramObjectDrawer;
import com.openhtmltopdf.jhtml.drawer.JFreeChartPieDiagramObjectDrawer;
import com.openhtmltopdf.jhtml.drawer.JFreeChartPointDiagramObjectDrawer;
import com.openhtmltopdf.jhtml.support.JFreeChartTheme;
import com.openhtmltopdf.latexsupport.LaTeXDOMMutator;
import com.openhtmltopdf.mathmlsupport.MathMLDrawer;
import com.openhtmltopdf.objects.StandardObjectDrawerFactory;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.TextDirection;
import com.openhtmltopdf.outputdevice.helper.ExternalResourceControlPriority;
import com.openhtmltopdf.outputdevice.helper.ExternalResourceType;
import com.openhtmltopdf.pdfboxout.PDFontSupplier;
import com.openhtmltopdf.pdfboxout.PageSupplier;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder.PdfAConformance;
import com.openhtmltopdf.render.DefaultObjectDrawerFactory;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;
import com.openhtmltopdf.util.Diagnostic;
/**
 * BuilderConfig.WITH_BASE
 */
public class BuilderConfig {

	@FunctionalInterface
	public interface BaseBuilderConfig {
		public void configure(BaseRendererBuilder<?, ?> builder);
	}
	
	@FunctionalInterface
	public interface AsBuilderConfig {
		public void configure(JhtmlRendererBuilder builder);
	}

	@FunctionalInterface
	public interface PdfBuilderConfig {
		public void configure(PdfRendererBuilder builder);
	}

	@FunctionalInterface
	public interface Java2DBuilderConfig {
		public void configure(Java2DRendererBuilder builder);
	}

	public static final BaseBuilderConfig WITH_DEFAULT = (builder) -> {
	};

	public static final BaseBuilderConfig WITH_BASE = (builder) -> {

		builder.addDOMMutator(LaTeXDOMMutator.INSTANCE);
		builder.useUnicodeBidiSplitter(new ICUBidiSplitter.ICUBidiSplitterFactory());
		builder.useUnicodeBidiReorderer(new ICUBidiReorderer());
		builder.defaultTextDirection(BaseRendererBuilder.TextDirection.LTR);

	};
	/**
	 * 开发模式下开启可以打印信息
	 */
	public static final BaseBuilderConfig WITH_TEST = (builder) -> {
		builder.testMode(true);
	};
	public static final BaseBuilderConfig WITH_CUSTOM = (builder) -> {

		DefaultObjectDrawerFactory objectDrawerFactory = new StandardObjectDrawerFactory();
		objectDrawerFactory.registerDrawer("custom/binary-tree", new CustomObjectDrawerBinaryTree());
		builder.useObjectDrawerFactory(objectDrawerFactory);
		builder.useUnicodeLineBreaker(new SimpleTextBreaker());

	};

	
	/**
	 * Configures the builder to use all drawer but not font.
	 */
	public static final BaseBuilderConfig WITH_DRAWER = (builder) -> {
		
		builder.useObjectDrawerFactory(buildObjectJFreeChartDrawerFactory());
		builder.useSVGDrawer(new BatikSVGDrawer());
		builder.useMathMLDrawer(new MathMLDrawer());
		
	};
	
	

	public static final BaseBuilderConfig WITH_CHART = (builder) -> {
 
		builder.useObjectDrawerFactory(buildObjectJFreeChartDrawerFactory());
 
	};

	/**
	 * Configures the builder to use SVG drawer but not font.
	 */
	public static final BaseBuilderConfig WITH_SVG = (builder) -> builder.useSVGDrawer(new BatikSVGDrawer());
	/**
	 * Configures the builder to use MATHML drawer but not font.
	 */
	public static final BaseBuilderConfig WITH_MATHML = (builder) -> builder.useMathMLDrawer(new MathMLDrawer());
	
	
	public static final Java2DBuilderConfig J2D_WITH_FONT = (builder) -> {
		builder.useFont(new File("target/test/visual-tests/Karla-Bold.ttf"), "TestFont");
		builder.useUnicodeLineBreaker(new SimpleTextBreaker());
	};

	
	public static final PdfBuilderConfig WITH_PDF = (builder) -> {
		
		builder.usePdfAConformance(PdfAConformance.NONE);
		builder.useSVGDrawer(new BatikSVGDrawer());
		builder.useMathMLDrawer(new MathMLDrawer());
		builder.useUnicodeBidiSplitter(new ICUBidiSplitter.ICUBidiSplitterFactory());
		builder.useUnicodeBidiReorderer(new ICUBidiReorderer());
		builder.useObjectDrawerFactory(buildObjectDrawerFactory());
		
		builder.defaultTextDirection(BaseRendererBuilder.TextDirection.LTR);

		builder.addDOMMutator(LaTeXDOMMutator.INSTANCE);
		
		
	};
	
	
	
	public static final PdfBuilderConfig WITH_FONT = (builder) -> {
		builder.useFont(new File("target/test/visual-tests/Karla-Bold.ttf"), "TestFont");
		builder.useUnicodeLineBreaker(new SimpleTextBreaker());
	};
	
	
	public static final PdfBuilderConfig WITH_EXTRA_FONT = (builder) -> {
		WITH_FONT.configure(builder);
		builder.useFont(new File("target/test/visual-tests/SourceSansPro-Regular.ttf"), "ExtraFont");
	};

	public static final PdfBuilderConfig WITH_ARABIC = (builder) -> {
		WITH_FONT.configure(builder);
		builder.useFont(new File("target/test/visual-tests/NotoNaskhArabic-Regular.ttf"), "arabic");
		builder.useUnicodeBidiSplitter(new ICUBidiSplitter.ICUBidiSplitterFactory());
		builder.useUnicodeBidiReorderer(new ICUBidiReorderer());
		builder.useUnicodeLineBreaker(new ICUBreakers.ICULineBreaker(Locale.US)); // Overrides WITH_FONT
		builder.defaultTextDirection(TextDirection.LTR);
	};

	public static final PdfBuilderConfig WITH_COLLAPSED_LINE_BREAKER = (builder) -> {
		WITH_FONT.configure(builder);
		builder.useUnicodeLineBreaker(new CollapsedSpaceTextBreaker());
	};



	/**
	 * A simple line breaker so that our tests are not reliant on the external Java API.
	 */
	public static class SimpleTextBreaker implements FSTextBreaker {
		private String text;
		private int position;

		@Override
		public int next() {
			int ret = text.indexOf(' ', this.position);
			this.position = ret + 1;
			return ret;
		}

		@Override
		public void setText(String newText) {
			this.text = newText;
			this.position = 0;
		}
	}

	/**
	 * A simple line breaker that produces similar results to the JRE standard line breaker.
	 * So we can test line breaking/justification with conditions more like real world.
	 */
	public static class CollapsedSpaceTextBreaker implements FSTextBreaker {
		private final static Pattern SPACES = Pattern.compile("[\\s\u00AD]");
		private Matcher matcher;

		@Override
		public int next() {
			if (!matcher.find()) {
				return -1;
			}

			return matcher.end();
		}

		@Override
		public void setText(String newText) {
			this.matcher = SPACES.matcher(newText);
		}
	}
	/**
	 * 构建默认对象抽屉工厂：标准抽屉 + 自定义二叉树抽屉 + jhtml 版图表抽屉。
	 *
	 * <p>
	 * {@link StandardObjectDrawerFactory} 自带的是 {@code openhtmltopdf-objects} 模块里的旧版图表抽屉，
	 * 只支持 {@code pie}、{@code bar} 两类且不认识 {@code fill} 颜色。这里用 jhtml 版抽屉覆盖同名类型，
	 * 并补上 {@code line}、{@code point}，使 PDF 输出与 Java2D 输出共用同一套属性与配色规则。
	 * </p>
	 *
	 * @return 默认对象抽屉工厂
	 */
	public static DefaultObjectDrawerFactory buildObjectDrawerFactory() {
		return buildObjectDrawerFactory(JFreeChartTheme.create());
	}

	/**
	 * 构建对象抽屉工厂：标准抽屉 + 自定义二叉树抽屉 + 带指定配色的图表抽屉。
	 *
	 * <p>
	 * 与无参版本的区别只在图表配色，用于把 {@code JhtmlKit#chartTheme} 传给四个图表抽屉。
	 * </p>
	 *
	 * @param chartTheme 图表配色，{@code null} 时使用默认主题
	 * @return 对象抽屉工厂
	 */
	public static DefaultObjectDrawerFactory buildObjectDrawerFactory(JFreeChartTheme chartTheme) {
		DefaultObjectDrawerFactory objectDrawerFactory = new StandardObjectDrawerFactory();
		objectDrawerFactory.registerDrawer("custom/binary-tree", new CustomObjectDrawerBinaryTree());
		objectDrawerFactory.registerDrawer("jfreechart/pie", new JFreeChartPieDiagramObjectDrawer(chartTheme));
		objectDrawerFactory.registerDrawer("jfreechart/bar", new JFreeChartBarDiagramObjectDrawer(chartTheme));
		objectDrawerFactory.registerDrawer("jfreechart/line", new JFreeChartLineDiagramObjectDrawer(chartTheme));
		objectDrawerFactory.registerDrawer("jfreechart/point", new JFreeChartPointDiagramObjectDrawer(chartTheme));
		return objectDrawerFactory;
	}

	
 
	/**
	 * 构建只含图表抽屉的工厂，使用默认配色。
	 *
	 * @return 图表抽屉工厂
	 */
	public static DefaultObjectDrawerFactory buildObjectJFreeChartDrawerFactory() {
		return buildObjectJFreeChartDrawerFactory(JFreeChartTheme.create());
	}

	/**
	 * 构建只含图表抽屉的工厂，四个抽屉共用指定配色。
	 *
	 * @param chartTheme 图表配色，{@code null} 时使用默认主题
	 * @return 图表抽屉工厂
	 */
	public static DefaultObjectDrawerFactory buildObjectJFreeChartDrawerFactory(JFreeChartTheme chartTheme) {
		
		DefaultObjectDrawerFactory factory = new StandardObjectDrawerFactory();

		factory.registerDrawer("jfreechart/pie",  new JFreeChartPieDiagramObjectDrawer(chartTheme));
		factory.registerDrawer("jfreechart/bar",  new JFreeChartBarDiagramObjectDrawer(chartTheme));
		factory.registerDrawer("jfreechart/line", new JFreeChartLineDiagramObjectDrawer(chartTheme));
		factory.registerDrawer("jfreechart/point", new JFreeChartPointDiagramObjectDrawer(chartTheme));
		
		return factory;
		
	}
	
	
	/* ==================================================================== */
	/* 一、公共配置项（BaseBuilderConfig）：Jhtml 与 Pdf 两个 Builder 均可使用 */
	/* ==================================================================== */

	/**
	 * 将默认书写方向配置为从左至右（LTR）。
	 */
	public static final BaseBuilderConfig WITH_LTR = (builder) -> builder.defaultTextDirection(TextDirection.LTR);

	/**
	 * 将默认书写方向配置为从右至左（RTL），适用于阿拉伯文、希伯来文等整体从右向左书写的文档。
	 */
	public static final BaseBuilderConfig WITH_RTL = (builder) -> builder.defaultTextDirection(TextDirection.RTL);

	/**
	 * 启用双向文本（Bidi）支持，同时注册 Unicode 双向分段器与双向重排器。
	 *
	 * <p>分段器与重排器必须成对注册；仅注册其中一项会导致混合方向文本的显示顺序错误。</p>
	 */
	public static final BaseBuilderConfig WITH_BIDI = (builder) -> {
		builder.useUnicodeBidiSplitter(new ICUBidiSplitter.ICUBidiSplitterFactory());
		builder.useUnicodeBidiReorderer(new ICUBidiReorderer());
	};

	/**
	 * 启用 LaTeX 支持，注册 {@link LaTeXDOMMutator}，在渲染前将 {@code <latex>} 节点转换为 MathML。
	 *
	 * <p>该配置依赖 openhtmltopdf-latex-support 模块。</p>
	 */
	public static final BaseBuilderConfig WITH_LATEX = (builder) -> builder.addDOMMutator(LaTeXDOMMutator.INSTANCE);

	/**
	 * 仅注册标准对象抽屉，包含 PDF 背景与前景对象，不包含图表抽屉与自定义二叉树抽屉。
	 */
	public static final BaseBuilderConfig WITH_OBJECTS = (builder) -> builder.useObjectDrawerFactory(new StandardObjectDrawerFactory());

	/**
	 * 注册全部内置对象抽屉，包含 JFreeChart 图表抽屉、标准对象抽屉与自定义二叉树抽屉。
	 */
	public static final BaseBuilderConfig WITH_ALL_DRAWERS = (builder) -> builder.useObjectDrawerFactory(buildAllObjectDrawerFactory());

	/**
	 * 禁用全部外部资源加载，包含外部图片、外部样式表、外部字体与嵌入 PDF 文档。
	 *
	 * <p>适用于渲染不可信 HTML 或完全离线的环境。被拦截的资源将被跳过，不会导致渲染失败。</p>
	 */
	public static final BaseBuilderConfig WITH_NO_EXTERNAL_RESOURCES = (builder) -> builder.useExternalResourceAccessControl((uri, type) -> false, ExternalResourceControlPriority.RUN_AFTER_RESOLVING_URI);

	/**
	 * 启用标准输出日志，将内部诊断信息打印至 {@code System.out}，用于排查字体、资源与布局问题。
	 */
	public static final BaseBuilderConfig WITH_DEBUG_LOG = (builder) -> builder.withDiagnosticConsumer(diagnostic -> System.out.println("[openhtmltopdf] " + diagnostic.getFormattedMessage()));

	/**
	 * 注册单个字体文件，采用默认字重 400、常规字形，并启用字体子集化。
	 *
	 * @param fontFile   字体文件
	 * @param fontFamily 字体族名称，需与 CSS 中 font-family 的取值一致
	 * @return 配置项
	 */
	public static BaseBuilderConfig font(File fontFile, String fontFamily) {
		return builder -> builder.useFont(fontFile, fontFamily);
	}

	/**
	 * 注册单个字体文件，并显式指定字重、字形与是否启用字体子集化。
	 *
	 * @param fontFile   字体文件
	 * @param fontFamily 字体族名称，需与 CSS 中 font-family 的取值一致
	 * @param fontWeight 字重，常规为 400，粗体为 700
	 * @param fontStyle  字形，取值见 {@link BaseRendererBuilder.FontStyle}
	 * @param subset     是否启用字体子集化
	 * @return 配置项
	 */
	public static BaseBuilderConfig font(File fontFile, String fontFamily, int fontWeight, BaseRendererBuilder.FontStyle fontStyle, boolean subset) {
		return builder -> builder.useFont(fontFile, fontFamily, fontWeight, fontStyle, subset);
	}

	/**
	 * 注册指定目录下的全部 TrueType（.ttf）与 OpenType（.otf）字体，字体族名称取文件名去除扩展名后的部分。
	 *
	 * <p>目录不存在或不可读时不执行任何注册操作。</p>
	 *
	 * @param dirPath 字体目录路径
	 * @return 配置项
	 */
	public static BaseBuilderConfig fontDirectory(String dirPath) {
		return builder -> {
			File dir = new File(dirPath);
			if (!dir.isDirectory()) {
				return;
			}
			File[] files = dir.listFiles();
			if (files == null) {
				return;
			}
			for (File file : files) {
				String lower = file.getName().toLowerCase(Locale.US);
				if (!lower.endsWith(".ttf") && !lower.endsWith(".otf")) {
					continue;
				}
				String family = file.getName();
				int dot = family.lastIndexOf('.');
				if (dot > 0) {
					family = family.substring(0, dot);
				}
				builder.useFont(file, family);
			}
		};
	}

	/**
	 * 设置默认纸张尺寸，仅在文档未通过 CSS {@code @page} 指定页面尺寸时生效。
	 *
	 * @param width  页面宽度
	 * @param height 页面高度
	 * @param units  长度单位，取值见 {@link BaseRendererBuilder.PageSizeUnits}
	 * @return 配置项
	 */
	public static BaseBuilderConfig pageSize(float width, float height, BaseRendererBuilder.PageSizeUnits units) {
		return builder -> builder.useDefaultPageSize(width, height, units);
	}

	/**
	 * 设置缺字时使用的替代字符，默认值为 {@code #}。
	 *
	 * @param replacement 替代字符，建议使用单个字符
	 * @return 配置项
	 */
	public static BaseBuilderConfig replacementText(String replacement) {
		return builder -> builder.useReplacementText(replacement);
	}

	/**
	 * 设置 page 与 pages 计数器的起始页码，用于将当前文档拼接至已有文档之后。
	 *
	 * @param initialPageNumber 起始页码，最小值为 1
	 * @return 配置项
	 */
	public static BaseBuilderConfig initialPageNumber(int initialPageNumber) {
		return builder -> builder.useInitialPageNumber(initialPageNumber);
	}

	/**
	 * 注册自定义换行断点算法。
	 *
	 * @param breaker 断点计算器
	 * @return 配置项
	 */
	public static BaseBuilderConfig lineBreaker(FSTextBreaker breaker) {
		return builder -> builder.useUnicodeLineBreaker(breaker);
	}

	/**
	 * 注册自定义按字符断行算法，仅在 {@code word-wrap: break-word} 生效时使用。
	 *
	 * @param breaker 断点计算器
	 * @return 配置项
	 */
	public static BaseBuilderConfig characterBreaker(FSTextBreaker breaker) {
		return builder -> builder.useUnicodeCharacterBreaker(breaker);
	}

	/**
	 * 覆盖 {@code text-transform: uppercase} 的转换实现。
	 *
	 * @param transformer 文本转换器
	 * @return 配置项
	 */
	public static BaseBuilderConfig toUpperCase(FSTextTransformer transformer) {
		return builder -> builder.useUnicodeToUpperTransformer(transformer);
	}

	/**
	 * 覆盖 {@code text-transform: lowercase} 的转换实现。
	 *
	 * @param transformer 文本转换器
	 * @return 配置项
	 */
	public static BaseBuilderConfig toLowerCase(FSTextTransformer transformer) {
		return builder -> builder.useUnicodeToLowerTransformer(transformer);
	}

	/**
	 * 覆盖 {@code text-transform: capitalize} 的转换实现。
	 *
	 * @param transformer 文本转换器
	 * @return 配置项
	 */
	public static BaseBuilderConfig toTitleCase(FSTextTransformer transformer) {
		return builder -> builder.useUnicodeToTitleTransformer(transformer);
	}

	/**
	 * 注册自定义 URI 解析器，用于私有协议、带签名 URL 及资源重定向等场景。
	 *
	 * @param resolver URI 解析器
	 * @return 配置项
	 */
	public static BaseBuilderConfig uriResolver(FSUriResolver resolver) {
		return builder -> builder.useUriResolver(resolver);
	}

	/**
	 * 替换 http 与 https 协议的流实现，可用于添加请求头、经由代理访问或统一鉴权。
	 *
	 * @param factory 流工厂
	 * @return 配置项
	 */
	public static BaseBuilderConfig httpStreamFactory(FSStreamFactory factory) {
		return builder -> builder.useHttpStreamImplementation(factory);
	}

	/**
	 * 为指定协议注册流工厂，例如 {@code oss}、{@code minio}。
	 *
	 * @param factory   流工厂
	 * @param protocols 协议名称，需使用小写形式
	 * @return 配置项
	 */
	public static BaseBuilderConfig streamFactory(FSStreamFactory factory, String... protocols) {
		return builder -> builder.useProtocolsStreamImplementation(factory, protocols);
	}

	/**
	 * 注册外部资源访问控制策略，在 URI 解析完成后执行；判定函数返回 {@code false} 表示跳过该资源并继续渲染。
	 *
	 * @param predicate 访问控制判定函数，入参依次为资源 URI 与资源类型
	 * @return 配置项
	 */
	public static BaseBuilderConfig accessControl(BiPredicate<String, ExternalResourceType> predicate) {
		return builder -> builder.useExternalResourceAccessControl(predicate, ExternalResourceControlPriority.RUN_AFTER_RESOLVING_URI);
	}

	/**
	 * 注册诊断信息消费者，用于接管内部日志输出。
	 *
	 * @param consumer 诊断信息消费者
	 * @return 配置项
	 */
	public static BaseBuilderConfig diagnosticConsumer(Consumer<Diagnostic> consumer) {
		return builder -> builder.withDiagnosticConsumer(consumer);
	}

	/* ==================================================================== */
	/* 二、PDF 专用配置项（PdfBuilderConfig）                                 */
	/* ==================================================================== */

	/**
	 * 设置 PDF/A 合规等级。等级不为 {@link PdfAConformance#NONE} 时，文档中所有文本必须使用嵌入字体，否则渲染抛出异常。
	 *
	 * @param conformance PDF/A 合规等级
	 * @return 配置项
	 */
	public static PdfBuilderConfig pdfA(PdfAConformance conformance) {
		return builder -> builder.usePdfAConformance(conformance);
	}

	/**
	 * 设置 PDF/A-1B 合规等级，对应 PDF 1.4，为常用的长期归档等级。
	 */
	public static final PdfBuilderConfig WITH_PDFA_1B = (builder) -> builder.usePdfAConformance(PdfAConformance.PDFA_1_B);

	/**
	 * 设置 PDF/A-2B 合规等级，允许使用透明、图层等 PDF 1.7 特性。
	 */
	public static final PdfBuilderConfig WITH_PDFA_2B = (builder) -> builder.usePdfAConformance(PdfAConformance.PDFA_2_B);

	/**
	 * 设置 PDF/A-2U 合规等级，在 2B 基础上要求文本具备 Unicode 映射，适用于需要全文检索的归档场景。
	 */
	public static final PdfBuilderConfig WITH_PDFA_2U = (builder) -> builder.usePdfAConformance(PdfAConformance.PDFA_2_U);

	/**
	 * 启用 PDF/UA 无障碍支持，需同时提供标题层级、图片替代文本等语义信息。
	 */
	public static final PdfBuilderConfig WITH_PDF_UA = (builder) -> builder.usePdfUaAccessibility(true);

	/**
	 * 设置输出的 PDF 版本，默认值为 1.7。
	 *
	 * @param version PDF 版本号
	 * @return 配置项
	 */
	public static PdfBuilderConfig pdfVersion(float version) {
		return builder -> builder.usePdfVersion(version);
	}

	/**
	 * 写入 OutputIntent 色彩配置，PDF/A 文档必需，通常传入 sRGB 的 ICC 配置文件字节内容。
	 *
	 * @param iccProfile ICC 配置文件字节内容
	 * @return 配置项
	 */
	public static PdfBuilderConfig colorProfile(byte[] iccProfile) {
		return builder -> builder.useColorProfile(iccProfile);
	}

	/**
	 * 设置 PDF 文档的 Producer 元信息，默认值为 {@code openhtmltopdf.com}。
	 *
	 * @param producer 生产者名称
	 * @return 配置项
	 */
	public static PdfBuilderConfig producer(String producer) {
		return builder -> builder.withProducer(producer);
	}

	/**
	 * 设置 1 个 CSS 像素对应的内部点数，默认值为 20，约合 96 dpi。取值越小，同一页面可容纳的像素越多。
	 *
	 * @param dotsPerPixel 每像素对应的点数
	 * @return 配置项
	 */
	public static PdfBuilderConfig dotsPerPixel(int dotsPerPixel) {
		return builder -> builder.useDotsPerPixel(dotsPerPixel);
	}

	/**
	 * 设置是否启用 {@code font-kerning: auto} 的字距调整，默认关闭。
	 *
	 * @param enabled 是否启用字距调整
	 * @return 配置项
	 */
	public static PdfBuilderConfig fontKerning(boolean enabled) {
		return builder -> builder.useFontKerning(enabled);
	}

	/**
	 * 设置是否允许使用 PDF 14 标准字体。PDF/A 与 PDF/UA 文档下该设置不生效。
	 *
	 * @param enabled 是否允许使用标准字体
	 * @return 配置项
	 */
	public static PdfBuilderConfig standard14Fonts(boolean enabled) {
		return builder -> builder.useStandard14Fonts(enabled);
	}

	/**
	 * 注册自定义断词器，配合 CSS {@code hyphens} 属性使用。
	 *
	 * @param hyphenator 断词器
	 * @return 配置项
	 */
	public static PdfBuilderConfig hyphenation(Hyphenator hyphenator) {
		return builder -> builder.useHyphenation(hyphenator);
	}

	/**
	 * 通过 {@link PDFontSupplier} 直接提供字体，适用于已具备字体缓存的场景。
	 *
	 * @param supplier   字体提供者
	 * @param fontFamily 字体族名称
	 * @return 配置项
	 */
	public static PdfBuilderConfig pdfFont(PDFontSupplier supplier, String fontFamily) {
		return builder -> builder.useFont(supplier, fontFamily);
	}

	/**
	 * 注册字体度量缓存，多实例重复渲染同一批文档时可显著降低耗时。
	 *
	 * @param which 缓存类别，取值见 {@link PdfRendererBuilder.CacheStore}
	 * @param cache 缓存实现
	 * @return 配置项
	 */
	public static PdfBuilderConfig cacheStore(PdfRendererBuilder.CacheStore which, FSCacheEx<String, FSCacheValue> cache) {
		return builder -> builder.useCacheStore(which, cache);
	}

	/**
	 * 使用外部 {@link PDDocument}，可配合 MemoryUsageSetting 启用磁盘缓存，避免大文档导致内存溢出。
	 *
	 * @param document PDF 文档对象
	 * @return 配置项
	 */
	public static PdfBuilderConfig pdDocument(PDDocument document) {
		return builder -> builder.usePDDocument(document);
	}

	/**
	 * 注册自定义分页器，在每次需要新建页面时回调，可动态决定页面尺寸。
	 *
	 * @param pageSupplier 分页器
	 * @return 配置项
	 */
	public static PdfBuilderConfig pageSupplier(PageSupplier pageSupplier) {
		return builder -> builder.usePageSupplier(pageSupplier);
	}

	/**
	 * 注册自定义 XML 命名空间处理器，用于处理非标准标签。
	 *
	 * @param handler 命名空间处理器
	 * @return 配置项
	 */
	public static PdfBuilderConfig namespaceHandler(NamespaceHandler handler) {
		return builder -> builder.useNamespaceHandler(handler);
	}

	/* ==================================================================== */
	/* 三、JHTML 专用配置项（AsBuilderConfig）：输出图片                      */
	/* ==================================================================== */

	/**
	 * 配置为不分页模式，输出一张按内容高度延展的完整图像。
	 *
	 * @param pageProcessor 页面处理器，用于接收渲染结果
	 * @return 配置项
	 */
	public static AsBuilderConfig singlePage(FSPageProcessor pageProcessor) {
		return builder -> builder.toSinglePage(pageProcessor);
	}

	/**
	 * 配置为分页模式，按 CSS {@code @page} 规则逐页输出图像。
	 *
	 * @param pageProcessor 页面处理器，用于接收各页渲染结果
	 * @return 配置项
	 */
	public static AsBuilderConfig paged(FSPageProcessor pageProcessor) {
		return builder -> builder.toPageProcessor(pageProcessor);
	}

	/**
	 * 设置是否加载系统字体与 JRE 字体。使用系统字体时需开启该选项。
	 *
	 * @param useEnvironmentFonts 是否加载环境字体
	 * @return 配置项
	 */
	public static AsBuilderConfig environmentFonts(boolean useEnvironmentFonts) {
		return builder -> builder.useEnvironmentFonts(useEnvironmentFonts);
	}

	/**
	 * 设置是否按像素计算尺寸。启用后采用屏幕尺寸语义，与物理长度单位的纸张尺寸不可同时生效。
	 *
	 * @param usePixelDimensions 是否按像素计算尺寸
	 * @return 配置项
	 */
	public static AsBuilderConfig pixelDimensions(boolean usePixelDimensions) {
		return builder -> builder.usePixelDimensions(usePixelDimensions);
	}

	/**
	 * 设置布局测量使用的 {@link Graphics2D}，其图形特性应与最终输出保持一致。未设置时内部使用 1×1 画布。
	 *
	 * @param graphics 布局测量使用的图形上下文
	 * @return 配置项
	 */
	public static AsBuilderConfig layoutGraphics(Graphics2D graphics) {
		return builder -> builder.useLayoutGraphics(graphics);
	}

	/* ==================================================================== */
	/* 四、对象抽屉工厂构建方法                                               */
	/* ==================================================================== */

	/**
	 * 构建包含全部内置对象抽屉的工厂，含 JFreeChart 图表抽屉、标准对象抽屉与自定义二叉树抽屉。
	 *
	 * @return 对象抽屉工厂
	 */
	public static DefaultObjectDrawerFactory buildAllObjectDrawerFactory() {
		return buildAllObjectDrawerFactory(JFreeChartTheme.create());
	}

	/**
	 * 构建包含全部内置对象抽屉的工厂，图表抽屉使用指定配色。
	 *
	 * @param chartTheme 图表配色，{@code null} 时使用默认主题
	 * @return 对象抽屉工厂
	 */
	public static DefaultObjectDrawerFactory buildAllObjectDrawerFactory(JFreeChartTheme chartTheme) {
		DefaultObjectDrawerFactory factory = buildObjectJFreeChartDrawerFactory(chartTheme);
		factory.registerDrawer("custom/binary-tree", new CustomObjectDrawerBinaryTree());
		return factory;
	}
}

package com.openhtmltopdf.jhtml;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

import javax.imageio.ImageIO;

import org.apache.commons.io.IOUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Attribute;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import com.openhtmltopdf.extend.SVGDrawer;
import com.openhtmltopdf.java2d.api.DefaultPageProcessor;
import com.openhtmltopdf.jhtml.api.JhtmlPageProcessor;
import com.openhtmltopdf.jhtml.api.JhtmlRenderer;
import com.openhtmltopdf.jhtml.api.JhtmlRendererBuilder;
import com.openhtmltopdf.jhtml.api.JpdfRendererBuilder;
import com.openhtmltopdf.jhtml.builder.AsLogBuilder;
import com.openhtmltopdf.jhtml.config.BuilderConfig;
import com.openhtmltopdf.jhtml.config.BuilderConfig.BaseBuilderConfig;
import com.openhtmltopdf.jhtml.config.BuilderConfig.PdfBuilderConfig;
import com.openhtmltopdf.jhtml.processor.JhtmlJsoupProcessor;
import com.openhtmltopdf.jhtml.processor.JhtmlProcessor;
import com.openhtmltopdf.jhtml.support.JFreeChartTheme;
import com.openhtmltopdf.latexsupport.LaTeXDOMMutator;
import com.openhtmltopdf.mathmlsupport.MathMLDrawer;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder;
import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.PageSizeUnits;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder.PdfAConformance;
import com.openhtmltopdf.svgsupport.BatikSVGDrawer;
import com.openhtmltopdf.util.XRLog;

import cn.alotus.core.io.file.FileNameUtil;

/**
 * Convenience facade over OpenHTMLToPDF's builder and renderer facilities.
 *
 * <p>{@code JhtmlKit} turns HTML into images (single page or paged), PDF byte arrays, PDF files
 * and PNG files, and exposes the common configuration knobs: page size and units, image type,
 * scale factor, font directory, base document URI and logging.</p>
 *
 * <p>Typical flow:</p>
 * <ol>
 *   <li>create an instance with {@link #create()} (or another {@code create} overload);</li>
 *   <li>configure it through the shorthand setters, which return {@code this} and can be chained,
 *       for example {@code JhtmlKit.create().pageWidth(1800f).pageHeight(300f).scale(1.0)};</li>
 *   <li>render with {@link #toImage(String, BaseBuilderConfig...)},
 *       {@link #toImages(String, BaseBuilderConfig...)}, {@code toPdf} or {@code toPng};</li>
 *   <li>after rendering, inspect the produced renderer through {@link #asRenderer()} and locate
 *       element rectangles with the {@code findBy*} helpers.</li>
 * </ol>
 *
 * <p>Lifecycle: an instance keeps the {@link JhtmlRenderer} produced by the latest render call.
 * The {@code findBy*} helpers therefore require a successful {@code toImage} or {@code toImages}
 * call first. Instances are not thread-safe; create one per rendering thread.</p>
 *
 * <h2>Example</h2>
 *
 * <p>Render the first page of an HTML document to an image file:</p>
 * <pre>{@code
 * JhtmlKit kit = JhtmlKit.create()
 *         .pageWidth(1800f)
 *         .pageHeight(300f)
 *         .scale(1.0)
 *         .fontPath("D:/myfonts")
 *         .loggingEnabled(true);
 *
 * BufferedImage image = kit.toImage(html);
 * ImageIO.write(image, "PNG", new File("D:/out/page.png"));
 * System.out.println(kit.logString());
 * }</pre>
 *
 * @author alotus
 * @version 1.0
 * @since 1.0
 */
public class JhtmlKit {

	/** Page width expressed in {@link #units}; {@code null} means "not configured". */
	private Float pageWidth = null;

	/** Page height expressed in {@link #units}; {@code null} means "not configured". */
	private Float pageHeight = null;

	/** Unit used for the page width and height, {@code MM} by default; see {@link PageSizeUnits}. */
	private PageSizeUnits units = JhtmlRendererBuilder.PageSizeUnits.MM;

	/** {@link BufferedImage} type of the rendered images, for example {@code TYPE_INT_RGB}. */
	private int imageType = BufferedImage.TYPE_INT_RGB;

	/** Global multiplier applied to the rendered image resolution; {@code 1.0} means 1:1. */
	private double scale = 1.0;

	/** Whether layout is calculated in pixel dimensions ({@code px}) instead of physical units. */
	private boolean usePx = true;

	/**
	 * Whether fonts installed in the running environment (JRE and OS font directories) are used.
	 *
	 * <p>{@code true} (default): the builder scans environment fonts, so HTML may reference system
	 * fonts by name, for example {@code font-family: "微软雅黑";} or {@code font-family: SimSun;},
	 * without registering any font file.</p>
	 *
	 * <p>{@code false}: only fonts registered through {@link #fontPath(String)} or added directly
	 * on the builder are available. Use this when rendering must be deterministic across machines,
	 * or when environment font scanning is slow or pulls in unwanted font sets.</p>
	 *
	 * <p>The value is read at render time ({@code toImage}, {@code toImages}, {@code toPdf}),
	 * so a change only affects subsequent render calls.</p>
	 */
	private boolean useEnvFont = true;

	/**
	 * Directory whose {@code .ttf} and {@code .otf} files are registered with the builder before
	 * rendering. When set, the fonts can be used from CSS through their file name, for example a
	 * file {@code AlibabaPuHuiTi.ttf} is referenced as {@code font-family: AlibabaPuHuiTi;}.
	 */
	private String fontPath;

	/** Base URI used to resolve relative resources such as images, style sheets and fonts. */
	private String baseDocumentUri;

	/**
	 * Whether the SVG, MathML and JFreeChart drawers are registered automatically from the HTML
	 * content.
	 *
	 * <p>{@code true} (default): the content is parsed with jsoup before rendering and the matching
	 * drawer is registered when the structure needs it, so {@code BuilderConfig.WITH_SVG},
	 * {@code WITH_MATHML} and {@code WITH_CHART} do not have to be added by hand:</p>
	 *
	 * <ul>
	 * <li>{@code <svg>} element, or any attribute value referencing a {@code .svg} file → SVG drawer</li>
	 * <li>{@code <math>} element, including prefixed forms such as {@code m:math} → MathML drawer</li>
	 * <li>{@code <object type="jfreechart/pie">} and the other chart types → chart drawer</li>
	 * </ul>
	 *
	 * <p>Detection works on the parsed document, so the same words inside comments, scripts or plain
	 * text do not trigger a drawer.</p>
	 *
	 * <p>{@code false}: no detection, the caller decides which drawers are registered.</p>
	 *
	 * <p>Automatic registration happens before {@code configures(...)} and before the
	 * configurations given to a render call, so caller supplied drawer configurations override
	 * these defaults.</p>
	 */
	private boolean autoDrawer = true;

	/** Whether OpenHTMLToPDF internal logging is enabled for the next render call. */
	private volatile Boolean loggingEnabled = false;

	/**
	 * Chart colours handed to the JFreeChart drawers registered automatically or by the PDF
	 * configuration; {@code null} keeps the official default colours.
	 */
	private JFreeChartTheme chartTheme;

	/** Renderer produced by the most recent render call; {@code null} before the first render. */
	private JhtmlRenderer jhtmlRenderer;

	/** Optional pre-processor applied to the HTML before it is handed to the renderer. */
	private JhtmlProcessor jhtmlProcessor;

	/** Buffer collecting log output while {@link #loggingEnabled} is {@code true}. */
	private StringBuilder logStringBuilder;

	/**
	 * Builder configurations registered through {@link #configures(BaseBuilderConfig...)}, applied
	 * in order to every render call, before the configurations passed to that call.
	 */
	private final List<BaseBuilderConfig> configures = new ArrayList<>();

	/**
	 * Creates a kit with the default configuration.
	 */
	public JhtmlKit() {
		super();
	}

	/**
	 * Creates a kit with the given page size, using the default unit.
	 *
	 * @param pageWidth  page width in the default unit ({@link PageSizeUnits#MM})
	 * @param pageHeight page height in the default unit ({@link PageSizeUnits#MM})
	 */
	public JhtmlKit(Float pageWidth, Float pageHeight) {
		super();
		pageHeight(pageHeight);
		pageWidth(pageWidth);
	}

	/**
	 * Creates a kit with the given page size and unit.
	 *
	 * @param pageWidth  page width
	 * @param pageHeight page height
	 * @param units      unit the width and height are expressed in
	 */
	public JhtmlKit(Float pageWidth, Float pageHeight, PageSizeUnits units) {
		super();
		pageHeight(pageHeight);
		pageWidth(pageWidth);

		this.units = units;
	}

	/**
	 * Creates a kit with the given image type and the default page size.
	 *
	 * @param imageType {@link BufferedImage} type constant, for example {@code TYPE_INT_RGB}
	 */
	public JhtmlKit(int imageType) {
		super();
		this.imageType = imageType;
	}

	/**
	 * Creates a kit with the given image type and scale factor.
	 *
	 * @param imageType {@link BufferedImage} type constant, for example {@code TYPE_INT_RGB}
	 * @param scale     rendering scale multiplier, {@code 1.0} means 1:1
	 */
	public JhtmlKit(int imageType, double scale) {
		super();
		this.imageType = imageType;
		this.scale = scale;
	}

	/**
	 * Creates a kit with the full set of rendering options.
	 *
	 * @param pageWidth  page width
	 * @param pageHeight page height
	 * @param units      unit the width and height are expressed in
	 * @param imageType  {@link BufferedImage} type constant, for example {@code TYPE_INT_RGB}
	 * @param scale      rendering scale multiplier, {@code 1.0} means 1:1
	 */
	public JhtmlKit(Float pageWidth, Float pageHeight, PageSizeUnits units, int imageType, double scale) {
		super();
		pageHeight(pageHeight);
		pageWidth(pageWidth);
		this.units = units;
		this.imageType = imageType;
		this.scale = scale;
	}

	/**
	 * Renders the given HTML and returns the first page as an image.
	 *
	 * <p>Applies this kit's page size, font and layout settings, registers the fonts found in
	 * {@link #fontPath(String)}, then applies the configurations registered with
	 * {@link #configures(BaseBuilderConfig...)} followed by the given builder configurations.
	 * The produced {@link JhtmlRenderer} is kept and can be read with {@link #asRenderer()}.</p>
	 *
	 * @param html   HTML document to render
	 * @param config optional builder configurations applied before rendering, may be omitted
	 * @return the rendered first page
	 * @throws IOException if the content cannot be read or the rendering fails
	 */
	public BufferedImage toImage(String html, BaseBuilderConfig... config) throws IOException {

		XRLog.setLoggingEnabled(loggingEnabled);
		if(loggingEnabled) {
			logStringBuilder = AsLogBuilder.newStringBuilder();
		}
		
		JhtmlRendererBuilder builder = new JhtmlRendererBuilder();

		applyContent(builder, html);

		JhtmlPageProcessor jhtmlPageProcessor = new JhtmlPageProcessor(imageType, scale);
		if(pageHeight!=null&& pageWidth!=null) {
			builder.useDefaultPageSize(pageWidth(), pageHeight(), units);
		}
		builder.useEnvironmentFonts(useEnvFont);
		builder.usePixelDimensions(usePx);
		//builder.useFastMode();
		// register fonts if provided
		WITH_FONTS.configure(builder);
		// register SVG / MathML drawers when the content needs them
		applyAutoDrawers(builder, html);
		// apply the configurations registered on this kit, then the ones given for this call
		applyConfigures(builder, config);

		builder.toSinglePage(jhtmlPageProcessor);

		jhtmlRenderer = builder.runFirstPage();
		
		if(null!=jhtmlProcessor) {
			jhtmlProcessor.jhtmlRenderer(jhtmlRenderer);
		}
		// Return the rendered first page.
		return jhtmlPageProcessor.getPageImages().get(0);

	}

	/**
	 * Renders the given HTML and returns one image per page.
	 *
	 * <p>Uses the same configuration as {@link #toImage(String, BaseBuilderConfig...)} but renders
	 * the whole document instead of the first page, including the configurations registered with
	 * {@link #configures(BaseBuilderConfig...)}. The produced {@link JhtmlRenderer} is kept and
	 * can be read with {@link #asRenderer()}.</p>
	 *
	 * @param html   HTML document to render
	 * @param config optional builder configurations applied before rendering, may be omitted
	 * @return one rendered image per page, in document order
	 * @throws IOException if the content cannot be read or the rendering fails
	 */
	public List<BufferedImage> toImages(String html, BaseBuilderConfig... config) throws IOException {

		XRLog.setLoggingEnabled(loggingEnabled);
		if(loggingEnabled) {
			logStringBuilder = AsLogBuilder.newStringBuilder();
		}
		JhtmlRendererBuilder builder = new JhtmlRendererBuilder();

		html = applyContent(builder, html);

		JhtmlPageProcessor jhtmlPageProcessor = new JhtmlPageProcessor(imageType, scale);

		builder.useDefaultPageSize(pageWidth(), pageHeight(), units);
		//builder.useFastMode();
		// register fonts if provided
		WITH_FONTS.configure(builder);
		// register SVG / MathML drawers when the content needs them
		applyAutoDrawers(builder, html);
		// apply the configurations registered on this kit, then the ones given for this call
		applyConfigures(builder, config);
		builder.toPageProcessor(jhtmlPageProcessor);
		jhtmlRenderer = builder.runPaged();

		// Return one image per rendered page.
		return jhtmlPageProcessor.getPageImages();

	}

	/**
	 * Hands the HTML to the builder, through the {@link JhtmlProcessor} when one is set.
	 *
	 * <p>The processor may return a W3C document, which is passed to
	 * {@link BaseRendererBuilder#withW3cDocument} so the markup is not serialised to HTML and parsed
	 * again; an empty element such as {@code <data ... />} therefore reaches the renderer as an
	 * empty element. A processor that returns {@code null} falls back to
	 * {@link JhtmlProcessor#asHtml(String)}.</p>
	 *
	 * @param builder builder receiving the content
	 * @param html    HTML document to render
	 * @return the HTML the builder actually renders, which is the given HTML when the processor
	 *         supplied a document
	 */
	private String applyContent(BaseRendererBuilder<?, ?> builder, String html) {

		if (null != jhtmlProcessor) {
			org.w3c.dom.Document document = jhtmlProcessor.asDoc(html);
			if (null != document) {
				builder.withW3cDocument(document, baseDocumentUri);
				return html;
			}
			html = jhtmlProcessor.asHtml(html);
		}

		builder.withHtmlContent(html, baseDocumentUri);
		return html;
	}

	/**
	 * Registers the SVG, MathML and JFreeChart drawers the given HTML needs.
	 *
	 * <p>The content is parsed with jsoup first, so the same words inside comments, scripts or plain
	 * text are not taken for real elements:</p>
	 *
	 * <ul>
	 * <li>{@code <svg>} element, or any attribute value referencing a {@code .svg} file → SVG drawer</li>
	 * <li>{@code <math>} element, including prefixed forms such as {@code m:math} → MathML drawer</li>
	 * <li>{@code <object type="jfreechart/...">} element → chart drawer</li>
	 * </ul>
	 *
	 * <p>Called before the caller supplied configurations, so their drawers override these
	 * defaults.</p>
	 *
	 * @param builder builder receiving the drawers
	 * @param html    HTML document to render, ignored when {@code null}
	 */
	private void applyAutoDrawers(BaseRendererBuilder<?, ?> builder, String html) {
		if (!autoDrawer || null == html) {
			return;
		}
		Document document = Jsoup.parse(html);
		if (needsSvg(document)) {
			builder.useSVGDrawer(new BatikSVGDrawer());
		}
		if (needsMathML(document)) {
			builder.useMathMLDrawer(new MathMLDrawer());
		}
		if (needsChart(document)) {
			builder.useObjectDrawerFactory(BuilderConfig.buildObjectJFreeChartDrawerFactory(chartTheme));
		}
	}

	/**
	 * Tells whether the document needs the SVG drawer.
	 *
	 * <p>An inline {@code <svg>} element matches directly; a {@code .svg} reference in any attribute
	 * value matches too, which covers {@code <img src="a.svg">}, {@code <image xlink:href="a.svg">}
	 * and {@code style="background-image: url(a.svg)"}.</p>
	 *
	 * @param document document parsed by jsoup
	 * @return {@code true} when the SVG drawer is needed
	 */
	private static boolean needsSvg(Document document) {
		if (!document.getElementsByTag("svg").isEmpty()) {
			return true;
		}
		for (Element element : document.getAllElements()) {
			for (Attribute attribute : element.attributes()) {
				if (attribute.getValue().toLowerCase(Locale.ROOT).contains(".svg")) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * Tells whether the document needs the MathML drawer.
	 *
	 * @param document document parsed by jsoup
	 * @return {@code true} when a {@code <math>} or {@code <m:math>} element is present
	 */
	private static boolean needsMathML(Document document) {
		for (Element element : document.getAllElements()) {
			String tagName = element.tagName().toLowerCase(Locale.ROOT);
			if ("math".equals(tagName) || tagName.endsWith(":math")) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Tells whether the document needs the JFreeChart drawer.
	 *
	 * @param document document parsed by jsoup
	 * @return {@code true} when an {@code <object type="jfreechart/...">} element is present
	 */
	private static boolean needsChart(Document document) {
		for (Element element : document.getElementsByTag("object")) {
			if (element.attr("type").trim().toLowerCase(Locale.ROOT).startsWith("jfreechart/")) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Applies the configurations registered through {@link #configures(BaseBuilderConfig...)},
	 * followed by the configurations given for the current call.
	 *
	 * <p>A configuration instance that is both registered and passed to the call is applied once
	 * only, so registering {@code BuilderConfig.WITH_BASE} while {@code toPng} also passes it does
	 * not configure the builder twice.</p>
	 *
	 * @param builder     builder receiving the configurations
	 * @param callConfigs configurations passed to the render call, may be empty
	 */
	private void applyConfigures(JhtmlRendererBuilder builder, BaseBuilderConfig... callConfigs) {
		for (BaseBuilderConfig registered : configures) {
			if (!containsSameInstance(callConfigs, registered)) {
				registered.configure(builder);
			}
		}
		for (BaseBuilderConfig callConfig : callConfigs) {
			callConfig.configure(builder);
		}
	}

	/**
	 * Tells whether the given array contains the target instance, compared by identity.
	 *
	 * @param array  array to search, may be {@code null}
	 * @param target instance to look for
	 * @return {@code true} when the same instance is present
	 */
	private static boolean containsSameInstance(BaseBuilderConfig[] array, BaseBuilderConfig target) {
		if (array == null) {
			return false;
		}
		for (BaseBuilderConfig item : array) {
			if (item == target) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Renders the given HTML to PDF and writes the result to the given stream.
	 *
	 * <p>The stream is written but not closed. The given configurations are applied to the
	 * underlying {@link PdfRendererBuilder} before rendering.</p>
	 *
	 * @param html         HTML document to render
	 * @param outputStream stream that receives the PDF bytes
	 * @param config       optional PDF builder configurations, applied in order
	 * @throws IOException if the content cannot be read or the PDF cannot be written
	 */
	public void toPdf(String html, OutputStream outputStream, PdfBuilderConfig... config) throws IOException {

		toPdf((builder) -> {
			applyContent(builder, html);
			// builder.useDefaultPageSize(pageWidth, pageHeight, units);
			builder.toStream(outputStream);
		}, (builder) -> {
			// apply provided pdf configs
			for (PdfBuilderConfig baseBuilderConfig : config) {
				baseBuilderConfig.configure(builder);
			}
		});

	}

	/**
	 * Renders the HTML that was already supplied to the internal {@link PdfRendererBuilder}
	 * and runs it synchronously.
	 *
	 * <p>Applies this kit's PDF capabilities, registers the fonts found in
	 * {@link #fontPath(String)}, then applies the given configurations. The HTML content and the
	 * output target must be configured by the caller through the builder configurations.</p>
	 *
	 * @param config optional PDF builder configurations, applied in order
	 * @throws IOException if the PDF cannot be written during rendering
	 */
	public void toPdf(PdfBuilderConfig... config) throws IOException {

		XRLog.setLoggingEnabled(loggingEnabled);

		PdfRendererBuilder builder = JpdfRendererBuilder.create();

		// configure pdf capabilities
		BuilderConfig.WITH_PDF.configure(builder);
		// re-register the chart drawers with this kit's colours; caller configurations below still win
		if (chartTheme != null) {
			builder.useObjectDrawerFactory(BuilderConfig.buildAllObjectDrawerFactory(chartTheme));
		}
		// register fonts if provided
		WITH_FONTS.configure(builder);
		// apply external configurations
		for (PdfBuilderConfig builderConfig : config) {
			builderConfig.configure(builder);
		}

		builder.run();

	}
	
	/**
	 * Renders the given HTML to PDF and writes it to the given file, creating or truncating it.
	 *
	 * @param html    HTML document to render
	 * @param outPath path of the PDF file to write
	 * @param config  optional PDF builder configurations, applied in order
	 * @throws IOException if the content cannot be read or the file cannot be written
	 */
	public void toPdf(String html, String outPath,PdfBuilderConfig... config) throws IOException {

		try (OutputStream os = new FileOutputStream(outPath)) {
			toPdf(html, os, config);
		}
		
	}

	/**
	 * Renders the given HTML to PDF and returns the PDF bytes.
	 *
	 * @param html   HTML document to render
	 * @param config optional PDF builder configurations, applied in order
	 * @return the rendered PDF content
	 * @throws IOException if the content cannot be read or the PDF cannot be produced
	 */
	public byte[] toPdf(String html,PdfBuilderConfig... config) throws IOException {

		try (ByteArrayOutputStream actual = new ByteArrayOutputStream()){
			toPdf(html, actual, config);
			return actual.toByteArray();
		}
		
	}
	
	/**
	 * Renders the given HTML and writes the first page to a PNG file.
	 *
	 * @param html    HTML document to render
	 * @param outPath path of the PNG file to write
	 * @throws IOException if the content cannot be read or the file cannot be written
	 */
	public void toPng(String html, String outPath) throws IOException {

		BufferedImage image = toPng(html);

		ImageIO.write(image, "PNG", new File(outPath));

	}

	/**
	 * Renders the given HTML and returns the first page as an image ready to be written as PNG.
	 *
	 * @param html HTML document to render
	 * @return the rendered first page
	 * @throws IOException if the content cannot be read or the rendering fails
	 */
	public BufferedImage toPng(String html) throws IOException {

		BufferedImage image = toImage(html, BuilderConfig.WITH_DEFAULT);

		return image;
	}

	/**
	 * Builder configuration that registers every {@code .ttf} and {@code .otf} file found in
	 * {@link #fontPath(String)} with the renderer builder.
	 *
	 * <p>Each file is registered under its main name, so {@code AlibabaPuHuiTi.ttf} becomes
	 * available as {@code font-family: AlibabaPuHuiTi;} in CSS. Does nothing when no font path is
	 * configured or the path is not a directory.</p>
	 */
	public final BaseBuilderConfig WITH_FONTS = (builder) -> {
		if (null != fontPath) {
			File f = new File(fontPath);
			
			 
			if (f.isDirectory()) {
				File[] files = f.listFiles(new FilenameFilter() {
					public boolean accept(File dir, String name) {
						String lower = name.toLowerCase();
						return lower.endsWith(".otf") || lower.endsWith(".ttf");
					}
				});
				for (int i = 0; i < files.length; i++) {
					String family = FileNameUtil.mainName(files[i]);
					// Document, SVG and MathML text all use the same registered font.
					builder.useFont(files[i], family, 400, BaseRendererBuilder.FontStyle.NORMAL, true,
							EnumSet.of(BaseRendererBuilder.FSFontUseCase.DOCUMENT,
									BaseRendererBuilder.FSFontUseCase.SVG,
									BaseRendererBuilder.FSFontUseCase.MATHML));
				}
			}
		}

	};

	/**
	 * Returns the configured page width.
	 *
	 * @return page width in {@link #units()}, or {@code null} when it has not been configured
	 */
	public Float pageWidth() {
		return pageWidth;
	}

	/**
	 * Sets the page width.
	 *
	 * @param pageWidth page width, expressed in {@link #units()}
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit pageWidth(Float pageWidth) {
		this.pageWidth = pageWidth;
		return this;
	}

	/**
	 * Returns the configured page height.
	 *
	 * @return page height in {@link #units()}, or {@code null} when it has not been configured
	 */
	public Float pageHeight() {
		return pageHeight;
	}

	/**
	 * Sets the page height.
	 *
	 * @param pageHeight page height, expressed in {@link #units()}
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit pageHeight(Float pageHeight) {
		this.pageHeight = pageHeight;
		return this;
	}

	/**
	 * Returns the unit used for the page size.
	 *
	 * @return the page size unit, {@link PageSizeUnits#MM} by default
	 */
	public PageSizeUnits units() {
		return units;
	}

	/**
	 * Sets the unit used for the page size.
	 *
	 * @param units page size unit, either {@link PageSizeUnits#MM} or {@link PageSizeUnits#INCHES}
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit units(PageSizeUnits units) {
		this.units = units;
		return this;
	}

	/**
	 * Returns the {@link BufferedImage} type used for rendered images.
	 *
	 * @return an image type constant, {@code TYPE_INT_RGB} by default
	 */
	public int imageType() {
		return imageType;
	}

	/**
	 * Sets the {@link BufferedImage} type used for rendered images.
	 *
	 * @param imageType an image type constant, for example {@code TYPE_INT_ARGB} when the
	 *                  background must stay transparent
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit imageType(int imageType) {
		this.imageType = imageType;
		return this;
	}

	/**
	 * Returns the rendering scale factor.
	 *
	 * @return the scale multiplier, {@code 1.0} by default
	 */
	public double scale() {
		return scale;
	}

	/**
	 * Sets the rendering scale factor, used to render at a higher or lower resolution.
	 *
	 * @param scale scale multiplier, {@code 2.0} renders at twice the default resolution
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit scale(double scale) {
		this.scale = scale;
		return this;
	}

	/**
	 * Returns the directory whose font files are registered before rendering.
	 *
	 * @return the font directory path, or {@code null} when no directory is configured
	 */
	public String fontPath() {
		return fontPath;
	}

	/**
	 * Sets the directory whose {@code .ttf} and {@code .otf} files are registered before rendering.
	 *
	 * <p>A registered file is available under its main name, so {@code AlibabaPuHuiTi.ttf} can be
	 * used from CSS as {@code font-family: AlibabaPuHuiTi;}. This is independent of
	 * {@link #useEnvFont(boolean)}, which only controls the environment fonts.</p>
	 *
	 * @param fontPath path of a directory containing font files
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit fontPath(String fontPath) {
		this.fontPath = fontPath;
		return this;
	}

	/**
	 * Registers a font directory; alias of {@link #fontPath(String)}.
	 *
	 * @param fontPath path of a directory containing font files
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit addFontDirectory(String fontPath) {
		this.fontPath = fontPath;
		return this;
	}

	/**
	 * Returns whether the SVG, MathML and JFreeChart drawers are registered automatically from the
	 * HTML content.
	 *
	 * @return {@code true} when automatic registration is enabled, which is the default
	 */
	public boolean autoDrawer() {
		return autoDrawer;
	}

	/**
	 * Enables or disables automatic registration of the SVG, MathML and JFreeChart drawers based on
	 * the HTML content.
	 *
	 * <p>Enabled by default. When disabled the caller has to add
	 * {@link BuilderConfig#WITH_SVG}, {@link BuilderConfig#WITH_MATHML},
	 * {@link BuilderConfig#WITH_CHART} or {@link BuilderConfig#WITH_DRAWER} itself. The value is read
	 * at render time, so a change only affects subsequent render calls.</p>
	 *
	 * @param autoDrawer {@code true} to detect and register the needed drawers, {@code false} to
	 *                   leave every drawer to the caller
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit autoDrawer(boolean autoDrawer) {
		this.autoDrawer = autoDrawer;
		return this;
	}

	/**
	 * Returns the chart colours used by the JFreeChart drawers.
	 *
	 * @return the configured theme, or {@code null} when the default theme is used
	 */
	public JFreeChartTheme chartTheme() {
		return chartTheme;
	}

	/**
	 * Sets the colours used by the JFreeChart drawers: backgrounds, text, grid lines, legend, series
	 * palette and pie labels. Fonts are still resolved from the document styles.
	 *
	 * <p>The theme is applied to the drawers registered by {@link #autoDrawer(boolean)} and to the
	 * PDF render path. A configuration registered through {@link #configures(BaseBuilderConfig...)}
	 * or passed to a render call is applied later, so it still overrides this theme.</p>
	 *
	 * @param chartTheme colours to use, {@code null} to restore the official default colours
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit chartTheme(JFreeChartTheme chartTheme) {
		this.chartTheme = chartTheme;
		return this;
	}

	/**
	 * Returns whether OpenHTMLToPDF internal logging is enabled.
	 *
	 * @return {@code true} when logging is enabled, {@code false} otherwise
	 */
	public Boolean loggingEnabled() {
		return loggingEnabled;
	}

	/**
	 * Enables or disables OpenHTMLToPDF internal logging for the next render call.
	 *
	 * @param loggingEnabled {@code true} to collect log output, {@code false} to disable logging
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit loggingEnabled(Boolean loggingEnabled) {
		this.loggingEnabled = loggingEnabled;
		return this;
	}

	/**
	 * Returns the buffer that collects log output.
	 *
	 * @return the log buffer, or {@code null} when logging is disabled or nothing has been logged
	 */
	public StringBuilder logStringBuilder() {
		return logStringBuilder;
	}

	/**
	 * Returns the collected log output as text.
	 *
	 * @return the log text, or {@code null} when logging is disabled or nothing has been logged
	 */
	public String logString() {
		return logStringBuilder!=null? logStringBuilder.toString() : null;
	}

	/**
	 * Selects whether layout is calculated in pixel dimensions or in physical units.
	 *
	 * <p>Pixel dimensions describe a raster image by its width and height in pixels, for example
	 * {@code 1920 x 1080}. When enabled, CSS lengths are interpreted in {@code px}, which matches
	 * screen-oriented content; when disabled, the page size unit set through {@link #units()} is
	 * used instead.</p>
	 *
	 * @param usePx {@code true} to lay out in pixel dimensions, {@code false} to use physical units
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit usePx(boolean usePx) {
		this.usePx = usePx;
		return this;
	}

	/**
	 * Enables pixel dimensions for layout; shortcut for {@code usePx(true)}.
	 *
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit usePx() {
		this.usePx = true;
		return this;
	}

	/**
	 * Selects whether fonts installed in the running environment are used.
	 *
	 * <p>{@code true} (default): the builder scans the JRE and OS font directories, so HTML can
	 * reference system fonts directly by name, for example {@code font-family: "微软雅黑";} or
	 * {@code font-family: SimSun;}, without registering any font file.</p>
	 *
	 * <p>{@code false}: only fonts registered through {@link #fontPath(String)} or added directly
	 * on the builder are available. Use this when rendering must be deterministic across machines,
	 * or when environment font scanning is slow or pulls in unwanted font sets.</p>
	 *
	 * <p>Environment fonts are scanned at render time ({@code toImage}, {@code toImages},
	 * {@code toPdf}), so a change only affects subsequent render calls.</p>
	 *
	 * @param useEnvFont {@code true} to use environment fonts, {@code false} to use only registered fonts
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit useEnvFont(boolean useEnvFont) {
		this.useEnvFont = useEnvFont;
		return this;
	}

	/**
	 * Registers builder configurations applied to every render call of this kit.
	 *
	 * <p>Accepts any number of {@link BaseBuilderConfig} instances, for example
	 * {@code configures(BuilderConfig.WITH_BASE, BuilderConfig.WITH_TEST)}; they are applied in the
	 * given order, and before the configurations passed directly to
	 * {@link #toImage(String, BaseBuilderConfig...)} or {@link #toImages(String, BaseBuilderConfig...)}.
	 * Calling this method more than once appends to the registered list instead of replacing it.</p>
	 *
	 * @param configs builder configurations to register, applied in order on every render call
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit configures(BaseBuilderConfig... configs) {
		if (configs != null) {
			for (BaseBuilderConfig config : configs) {
				if (config != null) {
					this.configures.add(config);
				}
			}
		}
		return this;
	}

	/**
	 * Returns the builder configurations registered through
	 * {@link #configures(BaseBuilderConfig...)}.
	 *
	 * @return the registered configurations, in application order; never {@code null}
	 */
	public List<BaseBuilderConfig> configures() {
		return configures;
	}

	/**
	 * Returns the base URI used to resolve relative resources.
	 *
	 * @return the base document URI, or {@code null} when it has not been configured
	 */
	public String baseDocumentUri() {
		return baseDocumentUri;
	}

	/**
	 * Sets the base URI used to resolve relative resources such as images and style sheets.
	 *
	 * @param baseDocumentUri base URI, for example {@code file:///D:/docs/} or an HTTP URL
	 * @return this kit, so configuration calls can be chained
	 */
	public JhtmlKit baseDocumentUri(String baseDocumentUri) {
		this.baseDocumentUri = baseDocumentUri;
		return this;
	}

	/**
	 * Returns the renderer produced by the most recent render call.
	 *
	 * @return the renderer, or {@code null} when no rendering has been performed yet
	 */
	public JhtmlRenderer asRenderer() {
		return jhtmlRenderer;
	}

	/* --------------------------------------------------------------------- */
	/* Static factory helpers                                                */
	/* --------------------------------------------------------------------- */

	/**
	 * Creates a kit with the default configuration.
	 *
	 * @return a new kit
	 */
	public static JhtmlKit create() {
		return new JhtmlKit();
	}

	/**
	 * Creates a kit with the given page size, using the default unit.
	 *
	 * @param pageWidth  page width in {@link PageSizeUnits#MM}
	 * @param pageHeight page height in {@link PageSizeUnits#MM}
	 * @return a new kit
	 */
	public static JhtmlKit create(Float pageWidth, Float pageHeight) {
		return new JhtmlKit(pageWidth, pageHeight);
	}

	/**
	 * Creates a kit with the given page size and unit.
	 *
	 * @param pageWidth  page width
	 * @param pageHeight page height
	 * @param units      unit the width and height are expressed in
	 * @return a new kit
	 */
	public static JhtmlKit create(Float pageWidth, Float pageHeight, PageSizeUnits units) {
		return new JhtmlKit(pageWidth, pageHeight, units);
	}

	/**
	 * Creates a kit with the given image type.
	 *
	 * @param imageType {@link BufferedImage} type constant, for example {@code TYPE_INT_RGB}
	 * @return a new kit
	 */
	public static JhtmlKit create(int imageType) {
		return new JhtmlKit(imageType);
	}

	/**
	 * Creates a kit with the given image type and scale factor.
	 *
	 * @param imageType {@link BufferedImage} type constant, for example {@code TYPE_INT_RGB}
	 * @param scale     rendering scale multiplier, {@code 1.0} means 1:1
	 * @return a new kit
	 */
	public static JhtmlKit create(int imageType, double scale) {
		return new JhtmlKit(imageType, scale);
	}

	/**
	 * Creates a kit with the full set of rendering options.
	 *
	 * @param pageWidth  page width
	 * @param pageHeight page height
	 * @param units      unit the width and height are expressed in
	 * @param imageType  {@link BufferedImage} type constant, for example {@code TYPE_INT_RGB}
	 * @param scale      rendering scale multiplier, {@code 1.0} means 1:1
	 * @return a new kit
	 */
	public static JhtmlKit create(Float pageWidth, Float pageHeight, PageSizeUnits units, int imageType, double scale) {
		return new JhtmlKit(pageWidth, pageHeight, units, imageType, scale);
	}

	/**
	 * Reads an HTML document from an absolute file path.
	 *
	 * @param absResPath absolute path of the HTML file
	 * @return the file content, decoded as UTF-8
	 * @throws IOException if the file cannot be read
	 */
	public static String readHtml(String absResPath) throws IOException {

		try (InputStream htmlIs = new FileInputStream(absResPath)) {
			byte[] htmlBytes = IOUtils.toByteArray(htmlIs);
			return new String(htmlBytes, StandardCharsets.UTF_8);
		}

	}

	/* --------------------------------------------------------------------- */
	/* Deprecated samples kept for reference                                 */
	/* --------------------------------------------------------------------- */
	/**
	 * Renders the first page with hard-coded sample settings.
	 *
	 * @param html     HTML document to render
	 * @param filename target file name; currently only used by the commented-out sample code
	 * @return the rendered first page
	 * @throws IOException if the rendering fails
	 * @deprecated Sample code kept for reference only; use {@link #toImage(String, BaseBuilderConfig...)}.
	 */
	@SuppressWarnings("unused")
	@Deprecated
	private BufferedImage runRendererSingle(String html, final String filename) throws IOException {

		JhtmlRendererBuilder builder = new JhtmlRendererBuilder();

		builder.withHtmlContent(html, baseDocumentUri);

		JhtmlPageProcessor jhtmlPageProcessor = new JhtmlPageProcessor(BufferedImage.TYPE_INT_RGB, 2.0);

		builder.useDefaultPageSize(650, 700, JhtmlRendererBuilder.PageSizeUnits.MM);
		builder.useEnvironmentFonts(useEnvFont);
		// Fast mode and test mode are enabled for development diagnostics.
		builder.useFastMode();
		builder.testMode(true);

		String FONT_PATH = "D:\\myfonts";
		builder.useFont(new File(FONT_PATH + "/zitijiaaizaoziyikong.ttf"), "bzff");

		builder.toSinglePage(jhtmlPageProcessor);

		builder.runFirstPage();

		// Return the rendered first page.
		return jhtmlPageProcessor.getPageImages().get(0);

		// ImageIO.write(image, "PNG", new File(filename));

		// builder.toPageProcessor(new DefaultPageProcessor(zeroBasedPageNumber -> new FileOutputStream(filename.replace(".png", "_" + zeroBasedPageNumber + ".png")), BufferedImage.TYPE_INT_ARGB, "PNG")).runPaged();

	}

	/**
	 * Renders every page with hard-coded sample settings.
	 *
	 * @param resourcePath resource path, only used in the error message
	 * @param html         HTML document to render
	 * @return one image per page, or {@code null} when rendering fails
	 * @deprecated Sample code kept for reference only; use {@link #toImages(String, BaseBuilderConfig...)}.
	 */
	@Deprecated
	@SuppressWarnings("unused")
	private List<BufferedImage> runRendererPaged(String resourcePath, String html) {
		JhtmlRendererBuilder builder = new JhtmlRendererBuilder();
		builder.withHtmlContent(html, baseDocumentUri);
		builder.useFastMode();
		builder.testMode(true);

		JhtmlPageProcessor jhtmlPageProcessor = new JhtmlPageProcessor(BufferedImage.TYPE_INT_RGB, 1.0);

		builder.toPageProcessor(jhtmlPageProcessor);

		// BuilderConfig.J2D_WITH_FONT.configure(builder);

		try {
			builder.runPaged();
		} catch (Exception e) {
			System.err.println("Failed to render resource (" + resourcePath + ")");
			e.printStackTrace();
			return null;
		}

		return jhtmlPageProcessor.getPageImages();
	}

	/**
	 * Renders an HTML document to a PNG file and, additionally, to one PNG file per page.
	 *
	 * @param html     HTML document to render
	 * @param filename first output file name; paged output appends {@code _<page>.png}
	 * @throws IOException if the rendering or the file writing fails
	 * @deprecated Sample code kept for reference only; use {@link #toPng(String, String)}.
	 */
	@Deprecated
	@SuppressWarnings("unused")
	private void renderSamplePNG(String html, final String filename) throws IOException {
		try (SVGDrawer svg = new BatikSVGDrawer(); SVGDrawer mathMl = new MathMLDrawer()) {

			JhtmlRendererBuilder builder = new JhtmlRendererBuilder();
			builder.useSVGDrawer(svg);
			builder.useMathMLDrawer(mathMl);

			builder.withHtmlContent(html, baseDocumentUri);

			JhtmlPageProcessor jhtmlPageProcessor = new JhtmlPageProcessor(BufferedImage.TYPE_INT_ARGB, 2.0);

			builder.useDefaultPageSize(150, 130, JhtmlRendererBuilder.PageSizeUnits.MM);

			builder.useEnvironmentFonts(useEnvFont);
			// 开发模式下开启可以打印信息
			builder.useFastMode();
			builder.testMode(true);

			String FONT_PATH = "D:\\myfonts";
			builder.useFont(new File(FONT_PATH + "/zitijiaaizaoziyikong.ttf"), "bzff");

			// Render the single page image.
			builder.toSinglePage(jhtmlPageProcessor).runFirstPage();
			BufferedImage image = jhtmlPageProcessor.getPageImages().get(0);

			ImageIO.write(image, "PNG", new File(filename));

			// Render the paged image files.
			builder.toPageProcessor(new DefaultPageProcessor(zeroBasedPageNumber -> new FileOutputStream(filename.replace(".png", "_" + zeroBasedPageNumber + ".png")), BufferedImage.TYPE_INT_ARGB, "PNG")).runPaged();

		}
	}

	/**
	 * Renders an HTML document to PDF with SVG, MathML and LaTeX support, using the given
	 * PDF/A conformance level.
	 *
	 * @param html            HTML document to render
	 * @param pdfaConformance PDF/A conformance level to target
	 * @param outputStream    stream that receives the PDF bytes
	 * @throws IOException if the rendering or the writing fails
	 */
	@SuppressWarnings("unused")
	private void renderPDF(String html, PdfAConformance pdfaConformance, OutputStream outputStream) throws IOException {
		try (SVGDrawer svg = new BatikSVGDrawer(); SVGDrawer mathMl = new MathMLDrawer()) {

			PdfRendererBuilder builder = JpdfRendererBuilder.create();
			builder.useSVGDrawer(svg);
			builder.useMathMLDrawer(mathMl);
			builder.addDOMMutator(LaTeXDOMMutator.INSTANCE);
			builder.usePdfAConformance(pdfaConformance);
			builder.withHtmlContent(html, baseDocumentUri);
			builder.toStream(outputStream);
			builder.run();
		}
	}

	/**
	 * Enables HTML pre-processing with jsoup and returns the processor.
	 *
	 * <p>Once enabled, the HTML handed to {@code toImage} and {@code toImages} is converted by the
	 * processor first; the returned processor can then be used to query element positions with the
	 * {@code findBy*} / {@code selectFirst} helpers.</p>
	 *
	 * @return the installed {@link JhtmlJsoupProcessor}
	 */
	public JhtmlJsoupProcessor useJsoup() {
		 
		this.jhtmlProcessor = new JhtmlJsoupProcessor();
		
		return (JhtmlJsoupProcessor) this.jhtmlProcessor;
	}
}

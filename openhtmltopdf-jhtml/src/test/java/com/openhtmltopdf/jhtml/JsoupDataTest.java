package com.openhtmltopdf.jhtml;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;

import javax.imageio.ImageIO;

import com.openhtmltopdf.jhtml.processor.JhtmlJsoupProcessor;

import cn.alotus.core.io.resource.ResourceUtil;

/**
 * Checks the jsoup preprocessing of chart objects written in XML style.
 *
 * <p>The HTML parser of jsoup does not treat {@code <data ... />} as self closing, so without the
 * flattening step in {@link JhtmlJsoupProcessor} the data elements end up nested and the XHTML
 * carries a run of closing tags. The test asserts the flattened markup and renders the charts to
 * confirm the data is still read.</p>
 */
public class JsoupDataTest {

	/**
	 * Parses the sample markup, prints the resulting XHTML and renders it as PNG.
	 *
	 * @param args not used
	 * @throws IOException if the rendering or the write fails
	 */
	public static void main(String[] args) throws IOException {

		URL fonts = ResourceUtil.getResource("fonts");

		JhtmlKit kit = JhtmlKit.create(BufferedImage.TYPE_INT_RGB);
		kit.addFontDirectory(fonts.getPath());
		kit.pageWidth(800f);
		kit.pageHeight(620f);
		kit.scale(1f);
		JhtmlJsoupProcessor processor = kit.useJsoup();

		ImageIO.write(kit.toImage(sampleHtml()), "PNG", TestOut.file("jsoup-data.html.png"));

		String xhtml = processor.getJsoupDoc().html();
		System.out.println("---- XHTML ----");
		System.out.println(xhtml);
		System.out.println("---- CHECKS ----");
		check(!xhtml.contains("</data></data>"), "no nested data closing tags");
		check(countOf(xhtml, "<data ") == 4, "four data elements kept");
		check(countMatches(xhtml, "<data\\b[^>]*/>") == 4, "every data element self closed");
		System.out.println("done:" + TestOut.path("jsoup-data.html.png"));
	}

	/**
	 * Builds the sample document: a pie chart and a bar chart whose data elements use the XML
	 * self closing form.
	 *
	 * @return the sample HTML
	 */
	private static String sampleHtml() {
		return "<html><head><meta charset=\"utf-8\"/></head><body style=\"font-family:TestFont;margin:0;\">"
				+ "<div class=\"chart-title\" style=\"height:32px;line-height:32px;font-size:20px;\">饼图：原价构成</div>"
				+ "<object class=\"chart\" type=\"jfreechart/pie\" style=\"width:370px;height:260px;\" title=\"原价构成饼图\">"
				+ "<data name=\"促销价\" value=\"0.76\" fill=\"#27ae60\" />"
				+ "<data name=\"让利\" value=\"9.23\" fill=\"#e74c3c\" />"
				+ "</object>"
				+ "<div class=\"chart-title\" style=\"height:32px;line-height:32px;font-size:20px;\">柱状图：价格对比</div>"
				+ "<object class=\"chart\" type=\"jfreechart/bar\" style=\"width:370px;height:280px;\""
				+ " title=\"价格对比柱状图\" categories-title=\"价格类型\" series-title=\"金额（元）\">"
				+ "<data series=\"价格\" category=\"原价\" value=\"9.99\" fill=\"#2980b9\" />"
				+ "<data series=\"价格\" category=\"促销价\" value=\"0.76\" fill=\"#16a085\" />"
				+ "</object>"
				+ "</body></html>";
	}

	/**
	 * Prints the result of one assertion.
	 *
	 * @param passed whether the assertion holds
	 * @param label  what is being checked
	 */
	private static void check(boolean passed, String label) {
		System.out.println((passed ? "OK   " : "FAIL ") + label);
	}

	/**
	 * Counts the matches of a regular expression.
	 *
	 * @param text  text to search
	 * @param regex regular expression to count
	 * @return number of matches
	 */
	private static int countMatches(String text, String regex) {
		java.util.regex.Matcher matcher = java.util.regex.Pattern.compile(regex).matcher(text);
		int count = 0;
		while (matcher.find()) {
			count++;
		}
		return count;
	}

	/**
	 * Counts the occurrences of a substring.
	 *
	 * @param text   text to search
	 * @param needle substring to count
	 * @return number of occurrences
	 */
	private static int countOf(String text, String needle) {
		int count = 0;
		int index = text.indexOf(needle);
		while (index >= 0) {
			count++;
			index = text.indexOf(needle, index + needle.length());
		}
		return count;
	}
}

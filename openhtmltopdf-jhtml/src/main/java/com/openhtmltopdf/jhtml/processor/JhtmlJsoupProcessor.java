package com.openhtmltopdf.jhtml.processor;

import java.awt.Rectangle;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.text.html.HTML;

import org.jsoup.Jsoup;
import org.jsoup.helper.W3CDom;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Document.OutputSettings.Syntax;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import com.openhtmltopdf.jhtml.api.JhtmlRenderer;
import com.openhtmltopdf.render.BlockBox;
import com.openhtmltopdf.render.Box;

/**
 * An AsProcessor implementation that uses Jsoup to parse and manipulate HTML, adding unique IDs to elements and allowing for element retrieval based on various criteria.
 */
public class JhtmlJsoupProcessor implements JhtmlProcessor {

	private JhtmlRenderer jhtmlRenderer;
	private Document _doc;

	private Document processHtmlWithIds(String html, String idAttribute) {
		Document doc = Jsoup.parse(html);
		doc.outputSettings().syntax(Syntax.xml);
		doc.outputSettings().prettyPrint(false);

		
		flattenObjectData(doc);

		AtomicInteger counter = new AtomicInteger(1);

		doc.traverse(new org.jsoup.select.NodeVisitor() {
			@Override
			public void head(org.jsoup.nodes.Node node, int depth) {
				if (node instanceof Element) {
					Element element = (Element) node;
					if (!element.tagName().equals("#root")) {
						element.attr(idAttribute, "id-" + counter.getAndIncrement());
					}
				}
			}

			@Override
			public void tail(org.jsoup.nodes.Node node, int depth) {
				// 不需要实现
			}
		});

		return doc;
	}

	/**
	 * Moves the {@code <data>} elements of every {@code <object>} back to the object as direct
	 * children.
	 *
	 * <p>The HTML parser of jsoup does not take {@code <data ... />} for a self closing tag, so a
	 * chart object written in XML style ends up with each data element nested in the previous one,
	 * and the generated XHTML carries a matching run of closing tags. Detaching them all and
	 * appending them in document order restores the flat structure, and clearing each one drops the
	 * indentation the parser left inside it, so an empty data element is written back as
	 * {@code <data ... />}.</p>
	 *
	 * <p>Only the data elements are touched; other content of the object, such as fallback text,
	 * stays where it is and therefore precedes the data elements.</p>
	 *
	 * @param doc document parsed from the HTML
	 */
	private static void flattenObjectData(Document doc) {
		for (Element object : doc.getElementsByTag("object")) {
			Elements dataElements = object.getElementsByTag("data");
			if (dataElements.size() < 2) {
				continue;
			}
			// an outer data element still holds the following ones, so detach before re-adding
			for (Element data : dataElements) {
				data.remove();
			}
			for (Element data : dataElements) {
				data.empty();
				object.appendChild(data);
			}
		}
	}

	@Override
	public String asHtml(String html) {

		_doc = processHtmlWithIds(html, BlockBox.JHTML_BOX_ID);

		return _doc.html();
	}

	/**
	 * Processes the HTML and hands the document over as W3C DOM, without serialising it to HTML
	 * first.
	 *
	 * <p>The converter is namespace aware, so the elements end up in the XHTML namespace the
	 * renderer matches on. Skipping the string round trip also keeps XML style markup intact: an
	 * empty element is passed on as an empty element instead of being written out and parsed again.</p>
	 *
	 * @param html HTML document to render
	 * @return the document to render
	 */
	@Override
	public org.w3c.dom.Document asDoc(String html) {

		_doc = processHtmlWithIds(html, BlockBox.JHTML_BOX_ID);

		W3CDom w3cDom = new W3CDom();
		w3cDom.namespaceAware(true);
		return w3cDom.fromJsoup(_doc);
	}

	@Override
	public void jhtmlRenderer(JhtmlRenderer jhtmlRenderer) {

		this.jhtmlRenderer = jhtmlRenderer;

	}

	/**
	 * Find elements by ID and return their content area rectangles.
	 *
	 * Requires that a previous render has initialized the internal AsRenderer.
	 *
	 * @param id The ID of the element to find.
	 * @return A map of DOM Element to its content Rectangle
	 */
	public Map<Element, Rectangle> getElementById(String id) {
		Element element = _doc.getElementById(id);
		if (element == null)
			return null;
		return new java.util.HashMap<Element, Rectangle>() {
			/**
			 * 
			 */
			private static final long serialVersionUID = 1L;

			{
				put(element, getContentAreaEdge(element));
			}
		};
	}

	/**
	 * Find elements by name attribute and return their content area rectangles.
	 *
	 * @param name The value of the name attribute to match.
	 * @return Map of Element to Rectangle for matched elements
	 */
	public Map<Element, Rectangle> getElementsByName(String name) {
		Map<Element, Rectangle> result = new java.util.HashMap<>();
		Elements elements = _doc.getElementsByAttributeValue(HTML.Attribute.NAME.toString(), name);
		if (elements == null)
			return null;
		elements.forEach(element -> {
			result.put(element, getContentAreaEdge(element));

		});
		return result;
	}

	/**
	 * Find elements by CSS class (class attribute) and return their rectangles.
	 *
	 * @param cssClass CSS class string to match
	 * @return Map of Element to Rectangle for matched elements
	 */
	public Map<Element, Rectangle> getElementsByClass(String cssClass) {
		Map<Element, Rectangle> result = new java.util.HashMap<>();
		Elements elements = _doc.getElementsByClass(cssClass);
		if (elements == null)
			return null;
		elements.forEach(element -> {
			result.put(element, getContentAreaEdge(element));
		});
		return result;
	}

	/**
	 * Find elements by tag name and return their rectangles.
	 *
	 * Matches element tag names (case-sensitive as provided by DOM).
	 *
	 * @param tagName element tag name to match
	 * @return Map of Element to Rectangle for matched elements
	 */
	public Map<Element, Rectangle> getElementsByTag(String tagName) {
		Map<Element, Rectangle> result = new java.util.HashMap<>();
		Elements elements = _doc.getElementsByTag(tagName);
		if (elements == null)
			return null;
		elements.forEach(element -> {
			result.put(element, getContentAreaEdge(element));
		});
		return result;
	}

	/**
	 * Find first element by arbitrary CSS query and return its rectangle.
	 *
	 * @param cssQuery CSS query string to match
	 * @return Map of Element to Rectangle for matched element
	 */
	public Map<Element, Rectangle> selectFirst(String cssQuery) {
		
		Element element = _doc.selectFirst(cssQuery);
		if (element == null)
			return null;
		String jbi = element.attr(BlockBox.JHTML_BOX_ID);
		if (jbi == null)
			return null;
		return new java.util.HashMap<Element, Rectangle>() {
			/**
			 * 
			 */
			private static final long serialVersionUID = 1L;

			{
				put(element, getContentAreaEdge(element));
			}
		};
	}

	/**
	 * Find elements by arbitrary CSS query and return their rectangles.
	 *
	 * @param cssQuery CSS query string to match
	 * @return Map of Element to Rectangle for matched elements
	 */
	public Map<Element, Rectangle> select(String cssQuery) {
		
		Map<Element, Rectangle> result = new java.util.HashMap<>();
		Elements elements = _doc.select(cssQuery);
		if (elements == null)
			return null;
		elements.forEach(element -> {
			result.put(element, getContentAreaEdge(element));

		});
		return result;
	}
	
	/**
	 * Find elements by XPath expression and return their rectangles.
	 *
	 * @param xpath XPath expression to match
	 * @return Map of Element to Rectangle for matched elements
	 */
	public Map<Element, Rectangle> selectXpath(String xpath) {
		
		Map<Element, Rectangle> result = new java.util.HashMap<>();
		Elements elements = _doc.selectXpath(xpath);
		if (elements == null)
			return null;
		elements.forEach(element -> {
			result.put(element, getContentAreaEdge(element));
		});
		return result;
	}

	/**
	 * Find first element by arbitrary CSS query and return its rectangle.
	 *
	 * @param cssQuery CSS query string to match
	 * @return Rectangle of matched element
	 */
	public Rectangle findFirst(String cssQuery) {
		Element element = _doc.selectFirst(cssQuery);
		return getContentAreaEdge(element);
	}

	/**
	 * Find element by ID and return its rectangle.
	 *
	 * @param id The ID of the element to find.
	 * @return Rectangle of matched element
	 */
	public Rectangle findById(String id) {
		Element element = _doc.getElementById(id);
		return getContentAreaEdge(element);
	}

	/**
	 * Get content area rectangle for a given Element.
	 *
	 * @param element The Jsoup Element
	 * @return Rectangle of the element's content area
	 */
	public Rectangle getContentAreaEdge(Element element) {
		if (element == null)
			return null;
		String jbi = element.attr(BlockBox.JHTML_BOX_ID);
		if (jbi == null)
			return null;
		return getContentAreaEdge(jhtmlRenderer.getRenderingContext().getBoxById(jbi));
	}

	/**
	 * Get content area rectangle for a given Box.
	 *
	 * @param box The Box object
	 * @return Rectangle of the box's content area
	 */
	public Rectangle getContentAreaEdge(Box box) {
		if (box == null)
			return null;
		return jhtmlRenderer.getContentAreaEdge(box);
	}

	/**
	 * Get the processed Jsoup Document.
	 *
	 * @return The Jsoup Document
	 */
	public Document getJsoupDoc() {
		return _doc;
	}
	
}

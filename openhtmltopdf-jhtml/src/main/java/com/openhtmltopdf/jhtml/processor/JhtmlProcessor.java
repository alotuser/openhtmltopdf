package com.openhtmltopdf.jhtml.processor;

import com.openhtmltopdf.jhtml.api.JhtmlRenderer;

/**
 * Pre-processes the HTML before a render call.
 *
 * <p>A processor can hand the document over in either form. Returning a W3C document skips the
 * HTML serialisation round trip, so the renderer receives an XML document and empty elements keep
 * their self closing form; returning HTML text keeps the old behaviour for processors that only
 * rewrite the markup.</p>
 */
public interface JhtmlProcessor {

	/**
	 * Called after every render with the renderer that was produced.
	 *
	 * @param jhtmlRenderer renderer of the last render call
	 */
	void jhtmlRenderer(JhtmlRenderer jhtmlRenderer);

	/**
	 * Processes the HTML and returns printable HTML text.
	 *
	 * @param html HTML document to render
	 * @return the processed HTML
	 */
	String asHtml(String html);

	/**
	 * Processes the HTML and returns the document to render.
	 *
	 * <p>The default returns {@code null}, which tells the kit to fall back to
	 * {@link #asHtml(String)}. An implementation that returns a document avoids the serialisation
	 * to HTML and back, which is what keeps XML style markup such as {@code <data ... />} intact.</p>
	 *
	 * @param html HTML document to render
	 * @return the document to render, or {@code null} to use {@link #asHtml(String)} instead
	 */
	default org.w3c.dom.Document asDoc(String html) {
		return null;
	}

}

package com.openhtmltopdf.jhtml;

import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.URL;
import java.util.Map;

import javax.imageio.ImageIO;

import com.openhtmltopdf.jhtml.config.BuilderConfig;
import com.openhtmltopdf.jhtml.processor.JhtmlJsoupProcessor;
import com.openhtmltopdf.jhtml.support.JFreeChartTheme;
import com.openhtmltopdf.jhtml.util.ImageCropUtil;

import cn.alotus.core.io.resource.ResourceUtil;

public class JhtmlTest {

	public static void main(String[] args) throws IOException {
		
		 
		String resHtml="10.html";
		String html = ResourceUtil.readUtf8Str(resHtml);
		URL fonts= ResourceUtil.getResource("fonts");
		
		JhtmlKit htmlRender = JhtmlKit.create(BufferedImage.TYPE_INT_RGB);
		htmlRender.addFontDirectory(fonts.getPath());
		htmlRender.pageWidth(800f);
		htmlRender.pageHeight(300f);
		htmlRender.scale(1f);
		htmlRender.loggingEnabled(true);
		
		// register several builder configurations at once; each render call applies them in order
//		htmlRender.configures(
//				BuilderConfig.WITH_CHART,
//				BuilderConfig.WITH_DRAWER
//		);
		htmlRender.chartTheme(JFreeChartTheme.simple());
		 
		JhtmlJsoupProcessor ajp= htmlRender.useJsoup();
		
		// htmlRender.toImage(html, BuilderConfig.WITH_CUSTOM);

//		htmlRender.toImage(html, builder->{
//			 builder.useFont(new File("myfont"), "myfont");
//		});
//		
		htmlRender.toPng(html, TestOut.path(resHtml + ".png"));

		System.out.println("log:"+htmlRender.logString());
		// "old-price" is the original-price block in 1.html
		String className=".old-price";

		Map<org.jsoup.nodes.Element, Rectangle> mers = ajp.selectFirst(className);
 
		System.out.println(mers);
		// the sample document may not have that block, then there is nothing to crop
		if (mers == null || mers.isEmpty()) {
			return;
		}
		Rectangle f = mers.values().stream().findFirst().get();
		BufferedImage original = ImageIO.read(TestOut.file(resHtml + ".png"));
		Rectangle rect = new Rectangle(f.x, f.y, f.width, f.height);
		BufferedImage cropped = ImageCropUtil.cropImage(original, rect);
		ImageIO.write(cropped, "png", TestOut.file(resHtml + "-cropped.png"));

	}
	
}

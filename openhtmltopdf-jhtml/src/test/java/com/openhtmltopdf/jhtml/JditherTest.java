package com.openhtmltopdf.jhtml;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

import javax.imageio.ImageIO;

import com.openhtmltopdf.jhtml.swing.dither.strategy.SimpleDitherStrategy;
import com.openhtmltopdf.jhtml.swing.dither.strategy.SimpleDitherStrategy.ColorMode;
import com.openhtmltopdf.jhtml.swing.dither.strategy.SimpleDitherStrategy.DitherKernel;

import cn.alotus.core.io.FileUtil;

public class JditherTest {

	public static void main(String[] args) throws IOException {
		
		
		// 输入、输出都放在 target/test-output/JditherTest 下，源图需自行放进来或先用其他测试生成
		File file = TestOut.file("ai15.html.png");
		if (!file.exists()) {
			System.out.println("缺少输入图片：" + file.getAbsolutePath());
			return;
		}

//		ColorMode colorMode = ColorMode.BWRY;
//		DitherKernel ditherKernel = DitherKernel.SHIAU_FAN;
//		write(file, colorMode, ditherKernel);
		
		
		for (ColorMode colorMode : ColorMode.values()) {
			for (DitherKernel ditherKernel : DitherKernel.values()) {
				write(file, colorMode, ditherKernel);
			}
		}
 
		
	}
	
	public static void write(File file,ColorMode colorMode, DitherKernel ditherKernel) throws IOException {
		
		String prefix = FileUtil.getPrefix(file);
		String suffix = FileUtil.getSuffix(file);
		String newName = prefix + "_" + colorMode.name() + "_" + ditherKernel.name() + "." + suffix;
		File newFile = new File(file.getParent(), newName);
		
		float useGamma = 1;

		BufferedImage newImgs = ImageIO.read(file);

		BufferedImage newImg3 = SimpleDitherStrategy.Builder.create().src(newImgs).colorMode(colorMode).kernel(ditherKernel).gamma(useGamma).dither();

		ImageIO.write(newImg3, "png", newFile);

		System.out.println(newFile.getAbsolutePath());
		
		
		
	}
	
	
}

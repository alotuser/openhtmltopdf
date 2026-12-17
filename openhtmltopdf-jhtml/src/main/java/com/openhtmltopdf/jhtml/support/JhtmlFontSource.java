package com.openhtmltopdf.jhtml.support;

import java.awt.Font;
import java.awt.FontFormatException;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;

import com.openhtmltopdf.extend.FSSupplier;
import com.openhtmltopdf.outputdevice.helper.FontCache;

/**
 * 字体来源：描述一个字体从哪里来，并负责取出可缓存的 AWT 字体实例。
 *
 * <p>
 * 支持三种来源：
 * </p>
 * <ul>
 * <li>{@link #of(File)}：字体文件，通常来自磁盘或解包后的临时文件；</li>
 * <li>{@link #of(byte[])}：内存中的字体字节，适用于打包进 jar 的字体资源，无需落地成文件；</li>
 * <li>{@link #of(FSSupplier)}：流供应器，每次需要时重新提供流，适用于线上字体的场景。</li>
 * </ul>
 *
 * <p>
 * 取字体实例统一委托官方 {@link FontCache}：文件按路径与修改时间缓存，字节按内容哈希缓存，
 * 流按 {@link FSSupplier#cacheKey()} 缓存，因此同一来源不会被重复解析。缓存失效由
 * {@link FontCache#invalidateAll()} 统一处理。
 * </p>
 */
public final class JhtmlFontSource {

	/** 字体文件；字节与流来源时为 {@code null}。 */
	private final File file;

	/** 字体字节；文件与流来源时为 {@code null}。 */
	private final byte[] bytes;

	/** 字体流供应器；文件与字节来源时为 {@code null}。 */
	private final FSSupplier<InputStream> supplier;

	private JhtmlFontSource(File file, byte[] bytes, FSSupplier<InputStream> supplier) {
		this.file = file;
		this.bytes = bytes;
		this.supplier = supplier;
	}

	/**
	 * 以字体文件作为来源。
	 *
	 * @param fontFile 字体文件，支持 {@code .ttf} 与 {@code .otf}
	 * @return 字体来源；文件为空或不存在时返回 {@code null}
	 */
	public static JhtmlFontSource of(File fontFile) {
		if (fontFile == null || !fontFile.isFile()) {
			return null;
		}
		return new JhtmlFontSource(fontFile, null, null);
	}

	/**
	 * 以内存中的字体字节作为来源。
	 *
	 * @param fontBytes 字体字节
	 * @return 字体来源；字节为空时返回 {@code null}
	 */
	public static JhtmlFontSource of(byte[] fontBytes) {
		if (fontBytes == null || fontBytes.length == 0) {
			return null;
		}
		return new JhtmlFontSource(null, fontBytes.clone(), null);
	}

	/**
	 * 以字体流供应器作为来源。
	 *
	 * @param fontSupplier 字体流供应器，建议实现 {@link FSSupplier#cacheKey()} 以便缓存
	 * @return 字体来源；供应器为空时返回 {@code null}
	 */
	public static JhtmlFontSource of(FSSupplier<InputStream> fontSupplier) {
		if (fontSupplier == null) {
			return null;
		}
		return new JhtmlFontSource(null, null, fontSupplier);
	}

	/**
	 * 取出该来源对应的 AWT 字体实例，字号与字形为字体文件本身声明的值。
	 *
	 * <p>
	 * 实例由官方 {@link FontCache} 提供并缓存，这里不重复创建字体、也不自建缓存。
	 * </p>
	 *
	 * @return AWT 字体；来源不可读或格式不支持时返回 {@code null}
	 */
	public Font load() {
		try {
			if (file != null) {
				return FontCache.getTrueTypeFont(file);
			}
			if (bytes != null) {
				return FontCache.getTrueTypeFont(bytes);
			}
			return FontCache.getTrueTypeFont(supplier);
		} catch (IOException | FontFormatException ex) {
			return null;
		}
	}

	/**
	 * 取出用于注册到渲染构建器的流供应器。
	 *
	 * <p>
	 * 文件与字节来源会被包装成每次返回新流的供应器，使同一份字体既能用于文档，
	 * 也能用于 SVG、MathML 等需要多次读取的场景。
	 * </p>
	 *
	 * @return 字体流供应器
	 */
	public FSSupplier<InputStream> supplier() {
		if (supplier != null) {
			return supplier;
		}
		if (bytes != null) {
			final byte[] content = bytes;
			return new FSSupplier<InputStream>() {
				@Override
				public InputStream supply() {
					return new ByteArrayInputStream(content);
				}
			};
		}
		final File fontFile = file;
		return new FSSupplier<InputStream>() {
			@Override
			public InputStream supply() {
				try {
					return new FileInputStream(fontFile);
				} catch (IOException ex) {
					return null;
				}
			}

			@Override
			public String cacheKey() {
				return "file:" + fontFile.getAbsolutePath();
			}

			@Override
			public long lastModified() {
				return (fontFile.lastModified() * 31) + fontFile.length();
			}
		};
	}
}

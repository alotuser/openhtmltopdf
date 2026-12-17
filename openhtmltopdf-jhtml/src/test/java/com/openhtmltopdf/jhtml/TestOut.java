package com.openhtmltopdf.jhtml;

import java.io.File;

/**
 * 测试输出目录统一管理。
 *
 * <p>
 * 所有测试产出一律落在 {@code target/test-output/<调用者类名>/} 下，调用者类名由调用栈自动识别，
 * 测试类里只写 {@code TestOutput.path("8.html.png")} 即可，不再重复传类名。
 * </p>
 */
public final class TestOut {

	private TestOut() {
	}

	/**
	 * 取当前调用测试类的输出目录，不存在时创建。
	 *
	 * @return 输出目录 {@code target/test-output/<调用者类名>}
	 */
	public static File dir() {
		File dir = new File(new File("target", "test-output"), callerName());
		if (!dir.exists() && !dir.mkdirs() && !dir.exists()) {
			throw new IllegalStateException("无法创建测试输出目录: " + dir.getAbsolutePath());
		}
		return dir;
	}

	/**
	 * 取当前调用测试类的输出文件，父目录不存在时创建。
	 *
	 * @param relativeName 相对输出目录的文件名，允许带子目录
	 * @return 输出文件
	 */
	public static File file(String relativeName) {
		File file = new File(dir(), relativeName);
		File parent = file.getParentFile();
		if (parent != null && !parent.exists() && !parent.mkdirs() && !parent.exists()) {
			throw new IllegalStateException("无法创建测试输出目录: " + parent.getAbsolutePath());
		}
		return file;
	}

	/**
	 * 取当前调用测试类的输出文件路径，供 {@code toPng}/{@code toPdf} 这类按字符串收路径的接口使用。
	 *
	 * @param relativeName 相对输出目录的文件名
	 * @return 输出文件的路径
	 */
	public static String path(String relativeName) {
		return file(relativeName).getPath();
	}

	/**
	 * 从调用栈里取第一个不属于本工具类的类名，作为输出子目录名。
	 *
	 * @return 调用者类简称，例如 {@code JhtmlTest}
	 */
	private static String callerName() {
		for (StackTraceElement element : Thread.currentThread().getStackTrace()) {
			String className = element.getClassName();
			if (className.equals(TestOut.class.getName())
					|| className.equals(Thread.class.getName())
					|| className.startsWith("java.lang.reflect.")) {
				continue;
			}
			return className.substring(className.lastIndexOf('.') + 1);
		}
		return "Tests";
	}
}

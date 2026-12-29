package spdcoop.tools;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.imageio.ImageIO;

/** Draws the icon of the apps: two adventurers side by side. It is code, because the repo has no pictures, and nothing of it is the game's. */
public final class Icon {
	private static final int SIZE = 16;
	private static final String[] DOTS = {
			".kkkkkkkkkkkkkk.",
			"kssssssssssssssk",
			"ksddddddddddddsk",
			"ksddddddddddddsk",
			"ksdkkkkddkkkkdsk",
			"kskbBBbkkrRRrksk",
			"kskBffBkkRffRksk",
			"kskfeefkkfeefksk",
			"kskbffbkkrffrksk",
			"ksdkbbkddkrrkdsk",
			"kskbBBbkkrRRrksk",
			"kskbyybkkryyrksk",
			"kskbBBbkkrRRrksk",
			"ksdkkkkddkkkkdsk",
			"kssssssssssssssk",
			".kkkkkkkkkkkkkk.",
	};
	private static final Map<Character, Integer> COLOURS = Map.of('.', 0, 'k', 0xFF14121C, 's', 0xFF6E6A78, 'd', 0xFF34303F, 'b', 0xFF2B5FA8,
			'B', 0xFF4F8FE0, 'r', 0xFFA82F35, 'R', 0xFFE0585A, 'f', 0xFFF0C49A, 'e', 0xFF2A1A16);
	private static final int GOLD = 0xFFF2C94C;

	private Icon() {}

	/** Writes spd-coop.ico, .icns and .png into the folder. */
	public static void main(String[] args) throws IOException {
		Path to = Files.createDirectories(Path.of(args[0]));
		Files.write(to.resolve("spd-coop.png"), png(256));
		Files.write(to.resolve("spd-coop.ico"), ico(16, 32, 48, 64, 256));
		Map<String, Integer> mac = new LinkedHashMap<>();
		mac.put("ic11", 32);
		mac.put("ic12", 64);
		mac.put("ic07", 128);
		mac.put("ic08", 256);
		mac.put("ic09", 512);
		mac.put("ic10", 1024);
		Files.write(to.resolve("spd-coop.icns"), icns(mac));
	}

	static byte[] png(int size) throws IOException {
		BufferedImage i = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		for (int y = 0; y < size; y++) {
			for (int x = 0; x < size; x++) i.setRGB(x, y, COLOURS.getOrDefault(DOTS[y * SIZE / size].charAt(x * SIZE / size), GOLD));
		}
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		ImageIO.write(i, "png", out);
		return out.toByteArray();
	}

	/** For Windows: a list of the pictures, and then the pictures. Its numbers have the low byte first. */
	static byte[] ico(int... sizes) throws IOException {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream(), pictures = new ByteArrayOutputStream();
		DataOutputStream out = new DataOutputStream(bytes);
		low(out, 0, 1, sizes.length);
		for (int size : sizes) {
			byte[] png = png(size);
			out.writeByte(size); // 256 is written as 0
			out.writeByte(size);
			low(out, 0, 1, 32);
			out.writeInt(Integer.reverseBytes(png.length));
			out.writeInt(Integer.reverseBytes(6 + 16 * sizes.length + pictures.size()));
			pictures.write(png);
		}
		pictures.writeTo(out);
		return bytes.toByteArray();
	}

	private static void low(DataOutputStream out, int... shorts) throws IOException {
		for (int s : shorts) out.writeShort(Short.reverseBytes((short) s));
	}

	/** For a Mac: each picture after its name and length, which counts those too. */
	static byte[] icns(Map<String, Integer> sizes) throws IOException {
		ByteArrayOutputStream pictures = new ByteArrayOutputStream(), bytes = new ByteArrayOutputStream();
		DataOutputStream each = new DataOutputStream(pictures), out = new DataOutputStream(bytes);
		for (Map.Entry<String, Integer> e : sizes.entrySet()) {
			byte[] png = png(e.getValue());
			each.write(e.getKey().getBytes(StandardCharsets.US_ASCII));
			each.writeInt(png.length + 8);
			each.write(png);
		}
		out.write("icns".getBytes(StandardCharsets.US_ASCII));
		out.writeInt(pictures.size() + 8);
		pictures.writeTo(out);
		return bytes.toByteArray();
	}
}

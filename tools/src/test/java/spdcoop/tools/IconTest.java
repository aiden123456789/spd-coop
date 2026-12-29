package spdcoop.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class IconTest {
	private static int width(byte[] all, int at, int length) throws Exception { return ImageIO.read(new ByteArrayInputStream(all, at, length)).getWidth(); }

	@Test void windowsFindsEachPicture() throws Exception {
		byte[] all = Icon.ico(16, 48, 256);
		ByteBuffer b = ByteBuffer.wrap(all).order(ByteOrder.LITTLE_ENDIAN);
		assertEquals(3, b.getShort(4));
		int[] sizes = {16, 48, 256};
		for (int i = 0; i < 3; i++) assertEquals(sizes[i], width(all, b.getInt(6 + 16 * i + 12), b.getInt(6 + 16 * i + 8)));
		assertEquals(all.length, b.getInt(6 + 32 + 12) + b.getInt(6 + 32 + 8));
	}

	@Test void aMacDoesToo() throws Exception {
		byte[] all = Icon.icns(Map.of("ic07", 128));
		ByteBuffer b = ByteBuffer.wrap(all);
		assertEquals(all.length, b.getInt(4));
		assertEquals(all.length - 8, b.getInt(12));
		assertEquals(128, width(all, 16, all.length - 16));
	}
}

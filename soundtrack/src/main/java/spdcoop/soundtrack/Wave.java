package spdcoop.soundtrack;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/** Cuts a piece out of a plain wav file: 16 bits, one channel, and the usual 44 bytes in front. */
final class Wave {
	private static final int HEAD = 44;

	private Wave() {}

	/** {@code from} is 0 for the first piece of that length and 1 for the last. It fades in and out for {@code fade} seconds and is {@code gain} times as strong. */
	static byte[] cut(byte[] wav, float from, float seconds, float fade, float gain) {
		ByteBuffer in = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
		if (in.getInt(0) != 0x46464952 || in.getShort(20) != 1 || in.getShort(22) != 1 || in.getShort(34) != 16 || in.getInt(36) != 0x61746164)
			throw new IllegalArgumentException("not a plain wav file");
		int rate = in.getInt(24), all = Math.min(in.getInt(40), wav.length - HEAD) / 2;
		int n = Math.min(all, Math.round(seconds * rate)), edge = Math.max(1, Math.min(n / 2, Math.round(fade * rate)));
		int first = Math.round((all - n) * Math.max(0, Math.min(1, from)));
		ByteBuffer out = ByteBuffer.wrap(Arrays.copyOf(wav, HEAD + 2 * n)).order(ByteOrder.LITTLE_ENDIAN);
		out.putInt(4, 36 + 2 * n);
		out.putInt(40, 2 * n);
		for (int i = 0; i < n; i++) {
			float level = Math.min(1, Math.min(i, n - 1 - i) / (float) edge);
			out.putShort(HEAD + 2 * i, (short) Math.max(-32768, Math.min(32767, in.getShort(HEAD + 2 * (first + i)) * level * gain)));
		}
		return out.array();
	}
}

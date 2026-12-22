package spdcoop.net;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** RFC 6455 frame layer: encode one frame, parse a byte stream back into frames. */
public final class WsFrame {
	/** Opcode: continuation of a fragmented message. */
	public static final int OP_CONT = 0x0;
	/** Opcode: UTF-8 text. */
	public static final int OP_TEXT = 0x1;
	/** Opcode: arbitrary bytes. */
	public static final int OP_BINARY = 0x2;
	/** Opcode: close. */
	public static final int OP_CLOSE = 0x8;
	/** Opcode: ping. */
	public static final int OP_PING = 0x9;
	/** Opcode: pong. */
	public static final int OP_PONG = 0xA;
	/** Close code: normal. */
	public static final int CLOSE_NORMAL = 1000;
	/** Close code: going away. */
	public static final int CLOSE_GOING_AWAY = 1001;
	/** Close code: protocol error. */
	public static final int CLOSE_PROTOCOL = 1002;
	/** Close code: policy violation - the peer is sending more than we will hold. */
	public static final int CLOSE_POLICY = 1008;
	/** Close code: too big. */
	public static final int CLOSE_TOO_BIG = 1009;
	/** Most payload bytes one frame may declare. */
	public static final int MAX_FRAME = 1 << 20;
	/** Most payload bytes one message may hold across its fragments. */
	public static final int MAX_MESSAGE = 4 << 20;
	private static final SecureRandom RANDOM = new SecureRandom();

	private WsFrame() {
	}

	/** Rule 6: one frame; the payload is copied in, the accessor hands back the stored array. */
	public record Frame(int opcode, boolean fin, byte[] payload) {
		/** Rule 6: defensive copy on the way in. */
		public Frame {
			payload = payload == null ? new byte[0] : payload.clone();
		}
	}

	/** Rules 1 to 3: one frame, masking key taken from a secure random. */
	public static byte[] encode(int opcode, byte[] payload, boolean mask) {
		byte[] key = null;
		if (mask) {
			key = new byte[4];
			RANDOM.nextBytes(key);
		}
		return encode(opcode, payload, mask, key);
	}

	/** Rules 1 to 5: one frame with an explicit masking key, ignored when mask is false. */
	public static byte[] encode(int opcode, byte[] payload, boolean mask, byte[] key) {
		checkOp(opcode); // rule 5
		byte[] body = payload;
		if (body == null) {
			if (!mask) {
				throw new ProtocolException("null payload"); // rule 5
			}
			body = new byte[0]; // rule 5
		}
		if (mask && (key == null || key.length != 4)) {
			throw new ProtocolException("mask key must be 4 bytes"); // rule 4
		}
		int n = body.length;
		int ext = n < 126 ? 0 : n < 65536 ? 2 : 8; // rule 2: shortest form that fits
		byte[] out = new byte[2 + ext + (mask ? 4 : 0) + n];
		out[0] = (byte) (0x80 | opcode); // rule 1: FIN set, no RSV bits
		out[1] = (byte) ((mask ? 0x80 : 0) | (ext == 0 ? n : ext == 2 ? 126 : 127));
		if (ext == 2) {
			out[2] = (byte) (n >>> 8);
			out[3] = (byte) n;
		} else if (ext == 8) {
			// Shift counts are masked to five bits, so 8 * (7 - i) wraps for i < 4 and would
			// scatter the bytes; peel them off the bottom of the value instead.
			long v = n;
			for (int i = 7; i >= 0; i--) {
				out[2 + i] = (byte) v;
				v >>>= 8;
			}
		}
		int at = 2 + ext;
		if (mask) {
			out[at] = key[0];
			out[at + 1] = key[1];
			out[at + 2] = key[2];
			out[at + 3] = key[3];
			for (int i = 0; i < n; i++) {
				out[at + 4 + i] = (byte) (body[i] ^ key[i & 3]); // rule 3
			}
		} else {
			System.arraycopy(body, 0, out, at, n);
		}
		return out;
	}

	/** Rule 21: an unmasked CLOSE frame, 2-byte status then the UTF-8 reason. */
	public static byte[] close(int code, String reason) {
		if (code < 1000 || code > 4999) {
			throw new ProtocolException("close code out of range: " + code);
		}
		byte[] text = reason == null ? new byte[0] : reason.getBytes(StandardCharsets.UTF_8);
		if (text.length > 123) {
			throw new ProtocolException("close reason too long for a control frame");
		}
		byte[] body = new byte[2 + text.length];
		body[0] = (byte) (code >>> 8);
		body[1] = (byte) code;
		System.arraycopy(text, 0, body, 2, text.length);
		return encode(OP_CLOSE, body, false);
	}

	/** Rule 22: the status of a CLOSE frame, or CLOSE_NORMAL when it carries no payload. */
	public static int status(Frame close) {
		byte[] p = closeBytes(close);
		if (p.length == 0) {
			return CLOSE_NORMAL;
		}
		if (p.length == 1) {
			throw new ProtocolException("close payload too short for a status code");
		}
		return ((p[0] & 0xFF) << 8) | (p[1] & 0xFF);
	}

	/** Rule 22: the reason of a CLOSE frame, or "" when there is none. */
	public static String reason(Frame close) {
		byte[] p = closeBytes(close);
		if (p.length <= 2) {
			return "";
		}
		return new String(p, 2, p.length - 2, StandardCharsets.UTF_8);
	}

	private static byte[] closeBytes(Frame close) {
		if (close == null) {
			throw new ProtocolException("null close frame");
		}
		if (close.opcode() != OP_CLOSE) {
			throw new ProtocolException("not a close frame");
		}
		return close.payload();
	}

	private static void checkOp(int op) {
		switch (op) {
		case OP_CONT:
		case OP_TEXT:
		case OP_BINARY:
		case OP_CLOSE:
		case OP_PING:
		case OP_PONG:
			return;
		default:
			throw new ProtocolException("unknown opcode " + op); // rule 5
		}
	}

	/** Rule 7: incremental parser for one peer; not thread-safe. */
	public static final class Parser {
		private final boolean expectMasked;
		private byte[] buf = new byte[64];
		private int len;
		private int msgOp = -1;
		private byte[] msg = new byte[0];
		private int msgLen;
		private boolean closed;

		/** Rule 7: same as {@code Parser(true)}, the peer is a client and must mask. */
		public Parser() {
			this(true);
		}

		/** Rule 7: @param expectMasked true when the peer is a client and its frames must be masked. */
		public Parser(boolean expectMasked) {
			this.expectMasked = expectMasked;
		}

		/** Rule 9: true once a close frame has been returned. */
		public boolean closed() {
			return closed;
		}

		/** Rule 8: feed the bytes just read, get the messages they completed, in order. */
		public List<Frame> feed(byte[] data, int off, int n) {
			try {
				return feed0(data, off, n);
			} catch (ProtocolException e) {
				throw e;
			} catch (Exception e) { // rule 20: nothing else escapes
				throw new ProtocolException("feed failed: " + e);
			}
		}

		private List<Frame> feed0(byte[] data, int off, int n) {
			if (data == null) {
				throw new ProtocolException("null data");
			}
			if (off < 0 || n < 0 || off > data.length - n) {
				throw new ProtocolException("bad range");
			}
			append(data, off, n);
			List<Frame> out = new ArrayList<>();
			while (true) {
				int before = len;
				Frame f = next();
				if (f != null) {
					out.add(f);
				} else if (len == before) {
					return out; // nothing whole left; an unfinished message's fragment does use bytes
				}
			}
		}

		private void append(byte[] data, int off, int n) {
			if (n == 0) {
				return;
			}
			if (len + n > buf.length) {
				buf = grow(buf, len, len + n);
			}
			System.arraycopy(data, off, buf, len, n);
			len += n;
		}

		private static byte[] grow(byte[] old, int used, int need) {
			byte[] bigger = new byte[Math.max(old.length * 2, need)];
			System.arraycopy(old, 0, bigger, 0, used);
			return bigger;
		}

		/** Rule 18: append one fragment, refusing a message past MAX_MESSAGE. */
		private void add(byte[] p) {
			if (msgLen + p.length > MAX_MESSAGE) {
				throw new ProtocolException("message over MAX_MESSAGE");
			}
			if (msgLen + p.length > msg.length) {
				msg = grow(msg, msgLen, msgLen + p.length);
			}
			System.arraycopy(p, 0, msg, msgLen, p.length);
			msgLen += p.length;
		}

		/** One whole frame out of the buffer, or null while it is still partial. */
		private Frame next() {
			if (len < 2) {
				return null;
			}
			int b0 = buf[0] & 0xFF;
			int b1 = buf[1] & 0xFF;
			if ((b0 & 0x70) != 0) {
				throw new ProtocolException("RSV bits set"); // rule 11
			}
			boolean fin = (b0 & 0x80) != 0;
			int op = b0 & 0x0F;
			checkOp(op); // rule 12
			boolean mask = (b1 & 0x80) != 0;
			if (!mask && expectMasked) {
				throw new ProtocolException("frame not masked"); // rule 14
			}
			int code = b1 & 0x7F;
			int ext;
			long declared;
			if (code < 126) {
				ext = 0;
				declared = code;
			} else if (code == 126) {
				if (len < 4) {
					return null;
				}
				ext = 2;
				declared = ((buf[2] & 0xFF) << 8) | (buf[3] & 0xFF);
			} else {
				if (len < 10) {
					return null;
				}
				ext = 8;
				if ((buf[2] & 0xFF) != 0) {
					throw new ProtocolException("64-bit length does not fit"); // rule 13
				}
				declared = 0;
				for (int i = 3; i < 10; i++) {
					declared = (declared << 8) | (buf[i] & 0xFF);
				}
			}
			if (declared > MAX_FRAME) {
				throw new ProtocolException("frame over MAX_FRAME"); // rule 13
			}
			if (op >= 0x8) {
				if (!fin) {
					throw new ProtocolException("control frame not final"); // rule 15
				}
				if (declared > 125) {
					throw new ProtocolException("control payload over 125 bytes"); // rule 15
				}
			}
			int head = 2 + ext + (mask ? 4 : 0);
			int total = head + (int) declared;
			if (len < total) {
				return null;
			}
			byte[] payload = new byte[(int) declared];
			System.arraycopy(buf, head, payload, 0, payload.length);
			if (mask) {
				int key = 2 + ext;
				for (int i = 0; i < payload.length; i++) {
					payload[i] ^= buf[key + (i & 3)];
				}
			}
			System.arraycopy(buf, total, buf, 0, len - total);
			len -= total;
			if (op >= 0x8) {
				if (op == OP_CLOSE) {
					if (payload.length == 1) {
						throw new ProtocolException("close payload too short"); // rule 19
					}
					closed = true; // rule 9
				}
				return new Frame(op, true, payload); // rule 10: control frames stand alone
			}
			if (op == OP_CONT && msgOp < 0) {
				throw new ProtocolException("continuation with no message open"); // rule 16
			}
			if (op != OP_CONT && msgOp >= 0) {
				throw new ProtocolException("data frame inside an open message"); // rule 17
			}
			if (op != OP_CONT) {
				msgOp = op;
			}
			add(payload);
			if (!fin) {
				return null;
			}
			int done = msgOp;
			byte[] full = msg;
			int n = msgLen;
			msgOp = -1;
			msg = new byte[0];
			msgLen = 0;
			return new Frame(done, true, Arrays.copyOf(full, n)); // rule 10: one entry per message
		}
	}
}

package spdcoop.net;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** RFC 6455 opening handshake: parse a request head, test it, and build the reply bytes. */
public final class WsHandshake {
	/** The fixed GUID of RFC 6455 section 1.3 (rule 1). */
	public static final String GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
	private WsHandshake() {
	}
	/** A parsed request head: request line fields plus lower-cased, insertion-ordered headers (rule 4). */
	public record Request(String method, String path, Map<String, String> headers) {
	}
	/** The request a client opens with; {@code key} is 16 random bytes in base64. */
	public static byte[] request(String host, String key) {
		checkKey(key);
		if (host == null || host.isBlank() || host.chars().anyMatch(c -> c <= ' ' || c > '~')) {
			throw new ProtocolException("bad host name");
		}
		String head = "GET / HTTP/1.1\r\nHost: " + host + "\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
				+ "Sec-WebSocket-Version: 13\r\nSec-WebSocket-Key: " + key + "\r\n\r\n";
		return head.getBytes(StandardCharsets.US_ASCII);
	}
	/** Whether a response head accepts the request made with {@code key}. */
	public static boolean accepted(String head, String key) {
		if (head == null) {
			return false;
		}
		String[] lines = head.split("\r\n|\n", -1);
		if (!lines[0].startsWith("HTTP/1.1 101")) {
			return false;
		}
		for (String line : lines) {
			int colon = line.indexOf(':');
			if (colon > 0 && line.substring(0, colon).trim().equalsIgnoreCase("sec-websocket-accept")) {
				return line.substring(colon + 1).trim().equals(accept(key));
			}
		}
		return false;
	}
	/** The Sec-WebSocket-Accept value: base64 of SHA-1 of key + GUID (rule 2). */
	public static String accept(String key) {
		checkKey(key);
		MessageDigest sha1;
		try {
			sha1 = MessageDigest.getInstance("SHA-1");
		} catch (NoSuchAlgorithmException e) {
			throw new ProtocolException("SHA-1 is not available");
		}
		byte[] digest = sha1.digest((key + GUID).getBytes(StandardCharsets.US_ASCII));
		return Base64.getEncoder().encodeToString(digest);
	}
	/** Parses the request head up to the blank line; CRLF or bare LF both accepted (rule 5). */
	public static Request parse(String head) {
		if (head == null) {
			throw new ProtocolException("null request head");
		}
		String[] lines = head.split("\r\n|\n", -1);
		String[] request = lines[0].trim().split(" ", -1);
		if (request.length != 3 || request[0].isEmpty() || request[1].isEmpty() || !"HTTP/1.1".equals(request[2])) {
			throw new ProtocolException("bad request line: " + lines[0]);
		}
		Map<String, String> headers = new LinkedHashMap<>();
		for (int i = 1; i < lines.length; i++) {
			if (lines[i].isBlank()) {
				break;
			}
			int colon = lines[i].indexOf(':');
			if (colon < 0) {
				throw new ProtocolException("header line without colon: " + lines[i]);
			}
			String name = lines[i].substring(0, colon).trim().toLowerCase(Locale.ROOT);
			headers.putIfAbsent(name, lines[i].substring(colon + 1).trim());
		}
		return new Request(request[0], request[1], headers);
	}
	/** True for a GET that asks to switch to websocket over HTTP/1.1 (rule 6). */
	public static boolean upgrade(Request r) {
		if (r == null || r.headers() == null || !"GET".equals(r.method())) {
			return false;
		}
		Map<String, String> h = r.headers();
		if (!"websocket".equalsIgnoreCase(h.get("upgrade"))) {
			return false;
		}
		if (!hasToken(h.get("connection"), "upgrade")) {
			return false;
		}
		return "13".equals(h.get("sec-websocket-version"));
	}
	/** The Sec-WebSocket-Key value, or null when absent; no validation here (rule 7). */
	public static String key(Request r) {
		if (r == null || r.headers() == null) {
			return null;
		}
		return r.headers().get("sec-websocket-key");
	}
	/** The 101 Switching Protocols head as ASCII bytes (rule 8). */
	public static byte[] response(String key) {
		String accept = accept(key);
		String head = "HTTP/1.1 101 Switching Protocols\r\n"
				+ "Upgrade: websocket\r\n"
				+ "Connection: Upgrade\r\n"
				+ "Sec-WebSocket-Accept: " + accept + "\r\n"
				+ "\r\n";
		return head.getBytes(StandardCharsets.US_ASCII);
	}
	/** A plain 4xx/5xx HTTP head as ASCII bytes; null reason gives the status alone (rule 9). */
	public static byte[] reject(int status, String reason) {
		if (status < 400 || status > 599) {
			throw new ProtocolException("status out of range: " + status);
		}
		String line = reason == null ? "HTTP/1.1 " + status : "HTTP/1.1 " + status + " " + reason;
		String head = line + "\r\nContent-Length: 0\r\nConnection: close\r\n\r\n";
		return head.getBytes(StandardCharsets.US_ASCII);
	}
	private static void checkKey(String key) {
		if (key == null || key.isEmpty()) {
			throw new ProtocolException("empty Sec-WebSocket-Key");
		}
		byte[] raw;
		try {
			raw = Base64.getDecoder().decode(key);
		} catch (IllegalArgumentException e) {
			throw new ProtocolException("Sec-WebSocket-Key is not base64");
		}
		if (raw.length != 16) {
			throw new ProtocolException("Sec-WebSocket-Key must decode to 16 bytes, got " + raw.length);
		}
	}
	private static boolean hasToken(String list, String token) {
		if (list == null) {
			return false;
		}
		for (String part : list.split(",")) {
			if (token.equalsIgnoreCase(part.trim())) {
				return true;
			}
		}
		return false;
	}
}

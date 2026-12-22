package spdcoop.net;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Tests for {@link WsHandshake}: every rule and every listed edge case. */
final class WsHandshakeTest {
	private static final String KEY = "dGhlIHNhbXBsZSBub25jZQ==";
	private static final String ACCEPT = "s3pPLMBiTxaQ9kYGzzhZRbK+xOo=";
	@Test
	void guidIsTheRfcConstant() {
		assertEquals("258EAFA5-E914-47DA-95CA-C5AB0DC85B11", WsHandshake.GUID);
	}
	@Test
	void acceptMatchesRfcVector() {
		assertEquals("the sample nonce", new String(Base64.getDecoder().decode(KEY), StandardCharsets.US_ASCII));
		assertEquals(ACCEPT, WsHandshake.accept(KEY));
		assertEquals(WsHandshake.accept(KEY), WsHandshake.accept(KEY));
		assertEquals(28, WsHandshake.accept(Base64.getEncoder().encodeToString(new byte[16])).length()); // 20 bytes of SHA-1
	}
	@Test
	void acceptRejectsBadKeys() {
		String[] bad = {null, "", " ", "!!!!", "a b", "dGhlIHNhbXBsZSBub25jZQ=",
				Base64.getEncoder().encodeToString(new byte[15]),
				Base64.getEncoder().encodeToString(new byte[17])};
		for (String k : bad) {
			assertThrows(ProtocolException.class, () -> WsHandshake.accept(k));
		}
	}
	@Test
	void parseRealisticHead() {
		String head = "GET /chat?room=1 HTTP/1.1\r\n"
				+ "Host: example.test\r\n"
				+ "Upgrade: websocket\r\n"
				+ "Connection: keep-alive, Upgrade\r\n"
				+ "Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\n"
				+ "Sec-WebSocket-Version: 13\r\n"
				+ "Origin: https://example.test\r\n"
				+ "User-Agent:   Mozilla/5.0 (X11; Linux x86_64)   \r\n"
				+ "\r\n";
		WsHandshake.Request r = WsHandshake.parse(head);
		assertEquals("GET", r.method());
		assertEquals("/chat?room=1", r.path());
		assertEquals(List.of("host", "upgrade", "connection", "sec-websocket-key",
				"sec-websocket-version", "origin", "user-agent"), List.copyOf(r.headers().keySet()));
		assertEquals("example.test", r.headers().get("host"));
		assertEquals("websocket", r.headers().get("upgrade"));
		assertEquals("keep-alive, Upgrade", r.headers().get("connection"));
		assertEquals(KEY, r.headers().get("sec-websocket-key"));
		assertEquals("13", r.headers().get("sec-websocket-version"));
		assertEquals("https://example.test", r.headers().get("origin"));
		assertEquals("Mozilla/5.0 (X11; Linux x86_64)", r.headers().get("user-agent"));
		assertTrue(WsHandshake.upgrade(r));
		assertEquals(KEY, WsHandshake.key(r));
	}
	@Test
	void parseStopsAtBlankLine() {
		WsHandshake.Request r = WsHandshake.parse("GET / HTTP/1.1\r\nHost: a\r\n\r\nbroken line\r\n");
		assertEquals(1, r.headers().size());
		assertEquals("a", r.headers().get("host"));
	}
	@Test
	void parseRejectsBadHeads() {
		String[] bad = {null, "", "\r\n\r\n", "GET /chat", "GET / HTTP/2\r\n", "GET  / HTTP/1.1\r\n",
				"GET / HTTP/1.1\r\nBadHeader\r\n", "GET / HTTP/1.1\nHost: a\nNoColon\n"};
		for (String h : bad) {
			assertThrows(ProtocolException.class, () -> WsHandshake.parse(h));
		}
	}
	@Test
	void parseNormalizesNamesAndKeepsFirstDuplicate() {
		WsHandshake.Request r = WsHandshake.parse("GET / HTTP/1.1\r\nX-Mixed-Case:   first  \r\nx-mixed-case: second\r\nX-Other: v\r\n");
		assertEquals(2, r.headers().size());
		assertEquals("first", r.headers().get("x-mixed-case"));
		assertEquals("v", r.headers().get("x-other"));
	}
	@Test
	void upgradeAcceptsGoodRequests() {
		assertTrue(WsHandshake.upgrade(req("GET", "upgrade", "websocket", "connection", "Upgrade", "sec-websocket-version", "13")));
		assertTrue(WsHandshake.upgrade(req("GET", "upgrade", "WebSocket", "connection", "keep-alive, Upgrade", "sec-websocket-version", "13")));
		assertTrue(WsHandshake.upgrade(req("GET", "upgrade", "WEBSOCKET", "connection", "KEEP-ALIVE,UPGRADE", "sec-websocket-version", "13")));
	}
	@Test
	void upgradeRejectsEverythingElse() {
		assertFalse(WsHandshake.upgrade(req("POST", "upgrade", "websocket", "connection", "Upgrade", "sec-websocket-version", "13")));
		assertFalse(WsHandshake.upgrade(req("GET", "connection", "Upgrade", "sec-websocket-version", "13")));
		assertFalse(WsHandshake.upgrade(req("GET", "upgrade", "h2c", "connection", "Upgrade", "sec-websocket-version", "13")));
		assertFalse(WsHandshake.upgrade(req("GET", "upgrade", "websocket", "sec-websocket-version", "13")));
		assertFalse(WsHandshake.upgrade(req("GET", "upgrade", "websocket", "connection", "keep-alive", "sec-websocket-version", "13")));
		assertFalse(WsHandshake.upgrade(req("GET", "upgrade", "websocket", "connection", "xupgrade", "sec-websocket-version", "13")));
		assertFalse(WsHandshake.upgrade(req("GET", "upgrade", "websocket", "connection", "Upgrade", "sec-websocket-version", "8")));
		assertFalse(WsHandshake.upgrade(req("GET", "upgrade", "websocket", "connection", "Upgrade")));
		assertFalse(WsHandshake.upgrade(null));
	}
	@Test
	void keyReadsHeaderOrNull() {
		assertEquals(KEY, WsHandshake.key(req("GET", "sec-websocket-key", KEY)));
		assertNull(WsHandshake.key(req("GET")));
		assertNull(WsHandshake.key(null));
	}
	@Test
	void responseIsExactAscii() {
		byte[] b = WsHandshake.response(KEY);
		String expected = "HTTP/1.1 101 Switching Protocols\r\n"
				+ "Upgrade: websocket\r\n"
				+ "Connection: Upgrade\r\n"
				+ "Sec-WebSocket-Accept: s3pPLMBiTxaQ9kYGzzhZRbK+xOo=\r\n"
				+ "\r\n";
		assertTrue(Arrays.equals(expected.getBytes(StandardCharsets.US_ASCII), b));
		assertEquals(expected, new String(b, StandardCharsets.US_ASCII));
	}
	@Test
	void responseRejectsBadKey() {
		assertThrows(ProtocolException.class, () -> WsHandshake.response(""));
		assertThrows(ProtocolException.class, () -> WsHandshake.response(null));
		assertThrows(ProtocolException.class, () -> WsHandshake.response("!!!!"));
	}
	@Test
	void rejectBuildsPlainResponse() {
		assertEquals("HTTP/1.1 400 Bad Request\r\nContent-Length: 0\r\nConnection: close\r\n\r\n",
				new String(WsHandshake.reject(400, "Bad Request"), StandardCharsets.US_ASCII));
		assertEquals("HTTP/1.1 426 Upgrade Required\r\nContent-Length: 0\r\nConnection: close\r\n\r\n",
				new String(WsHandshake.reject(426, "Upgrade Required"), StandardCharsets.US_ASCII));
		assertEquals("HTTP/1.1 400\r\nContent-Length: 0\r\nConnection: close\r\n\r\n",
				new String(WsHandshake.reject(400, null), StandardCharsets.US_ASCII));
		assertEquals("HTTP/1.1 599 x\r\nContent-Length: 0\r\nConnection: close\r\n\r\n",
				new String(WsHandshake.reject(599, "x"), StandardCharsets.US_ASCII));
	}
	@Test
	void rejectRejectsBadStatus() {
		int[] bad = {200, 301, 399, 600, 700, -1};
		for (int s : bad) {
			assertThrows(ProtocolException.class, () -> WsHandshake.reject(s, "x"));
		}
	}
	private static WsHandshake.Request req(String method, String... pairs) {
		Map<String, String> headers = new LinkedHashMap<>();
		for (int i = 0; i + 1 < pairs.length; i += 2) {
			headers.put(pairs[i], pairs[i + 1]);
		}
		return new WsHandshake.Request(method, "/chat", headers);
	}

	/** The client's half: a request the server half accepts, and the server's answer accepted back. */
	@Test
	void bothHalvesAgree() {
		String key = "dGhlIHNhbXBsZSBub25jZQ==";
		WsHandshake.Request r = WsHandshake.parse(new String(WsHandshake.request("example.com", key), java.nio.charset.StandardCharsets.US_ASCII));
		org.junit.jupiter.api.Assertions.assertTrue(WsHandshake.upgrade(r));
		org.junit.jupiter.api.Assertions.assertEquals(key, WsHandshake.key(r));
		String answer = new String(WsHandshake.response(key), java.nio.charset.StandardCharsets.US_ASCII);
		org.junit.jupiter.api.Assertions.assertTrue(WsHandshake.accepted(answer, key));
		org.junit.jupiter.api.Assertions.assertFalse(WsHandshake.accepted(answer, "AAAAAAAAAAAAAAAAAAAAAA=="));
		org.junit.jupiter.api.Assertions.assertFalse(WsHandshake.accepted("HTTP/1.1 200 OK", key));
		org.junit.jupiter.api.Assertions.assertThrows(ProtocolException.class, () -> WsHandshake.request("a\r\nX: y", key));
	}
}

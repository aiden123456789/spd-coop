package spdcoop.client;

import com.watabou.utils.GameSettings;
import java.security.SecureRandom;
import java.util.HexFormat;

/**
 * Tells a host that this is the same player as last time, so that nobody else gets their hero. Made
 * up once for this installation and kept with the game's own settings.
 */
final class Identity {
	private static final String TOKEN = "spdcoop_token";

	private Identity() {}

	static String token() {
		String t = GameSettings.getString(TOKEN, "");
		if (!t.isEmpty()) return t;
		byte[] b = new byte[16];
		new SecureRandom().nextBytes(b);
		t = HexFormat.of().formatHex(b);
		GameSettings.put(TOKEN, t);
		return t;
	}
}

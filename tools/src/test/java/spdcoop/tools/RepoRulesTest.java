package spdcoop.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RepoRulesTest {
	private static final byte[] GAME_FILE = "pretend this text came out of the game jar".getBytes(StandardCharsets.UTF_8);
	private static final Map<String, String> GAME = Map.of(RepoRules.hash(GAME_FILE), "messages/actors/actors.properties");

	private static byte[] bytes(String s) { return s.getBytes(StandardCharsets.UTF_8); }

	/** Class whose constant pool names something browsers lack. */
	static class UsesThreads { Object o = new Thread(); }

	@Test void cleanFilesPass() {
		assertEquals(0, RepoRules.checkFile("docs/plan.md", bytes("hello"), GAME).size());
		assertEquals(0, RepoRules.checkFile("base/A.java", bytes("package spdcoop.base;\nimport com.watabou.noosa.Game;"), GAME).size());
		assertEquals(0, RepoRules.checkFile("gradle/wrapper/gradle-wrapper.jar", bytes("x"), GAME).size());
	}

	@Test void gameFilesAreCaughtEvenWhenRenamed() {
		assertEquals(1, RepoRules.checkFile("data/notes.txt", GAME_FILE, GAME).size());
		assertEquals(1, RepoRules.checkEntry("mod.jar", "notes.txt", GAME_FILE, GAME).size());
	}

	@Test void assetsAndGamePackagesAreCaught() {
		assertEquals(1, RepoRules.checkFile("art/rat.PNG", bytes("x"), GAME).size());
		assertEquals(1, RepoRules.checkFile("A.java", bytes("// hi\npackage com.shatteredpixel.shatteredpixeldungeon.actors;"), GAME).size());
		assertEquals(1, RepoRules.checkEntry("mod.jar", "com/watabou/noosa/Game.class", bytes("x"), GAME).size());
	}

	@Test void onlyTheSoundtracksOwnMusicMayBeHere() {
		String own = "soundtrack/src/main/resources/spdcoop/soundtrack/broken_piano.ogg";
		assertEquals(0, RepoRules.checkFile(own, bytes("x"), GAME).size());
		assertEquals(1, RepoRules.checkFile(own, GAME_FILE, GAME).size());
		assertEquals(0, RepoRules.checkFile(own.replace("ogg", "wav"), bytes("x"), GAME).size());
		assertEquals(1, RepoRules.checkFile("soundtrack/theme.ogg", bytes("x"), GAME).size());
	}

	@Test void browserOnlyRuleAppliesToSharedCode() throws Exception {
		byte[] cls;
		try (InputStream in = UsesThreads.class.getResourceAsStream("RepoRulesTest$UsesThreads.class")) { cls = in.readAllBytes(); }
		assertTrue(RepoRules.checkEntry("api.jar", "spdcoop/api/X.class", cls, GAME).toString().contains("java/lang/Thread"));
		assertEquals(0, RepoRules.checkEntry("base.jar", "spdcoop/base/X.class", cls, GAME).size());
	}
}

package spdcoop.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ServerConfigTest {
	/** What spdcoop.server.Rules writes when nothing was chosen. */
	private static final String USUAL = "respawns=fast,bosses=normal,public=no";

	@Test void theFirstFileIsOnePrivateGameForThisComputer() {
		ServerConfig c = ServerConfig.parse(ServerConfig.FIRST);
		assertFalse(c.open());
		assertEquals("", c.game());
		assertEquals(List.of(new ServerConfig.Room("", "", 25570, "NORMAL", 5, USUAL, true)), c.rooms());
	}

	@Test void oneGameCanDifferFromTheOthers() {
		ServerConfig c = ServerConfig.parse("rooms=2\nport=30000\nopen = YES\ngame = \"C:\\Games\\new\\SPD\"\nname=Halls\npassword=a=b\n2.password=x\n2.difficulty=easy\n2.lives=no\nbosses=PARTY\n1.bosses=normal\n2.public=yes\n2.respawns=normal\n1.players=3\n");
		assertTrue(c.open());
		assertEquals("C:\\Games\\new\\SPD", c.game());
		assertEquals(List.of(new ServerConfig.Room("Halls 1", "a=b", 30000, "NORMAL", 3, USUAL, true), new ServerConfig.Room("Halls 2", "x", 30001, "EASY", 5, "respawns=normal,bosses=party,public=yes", false)), c.rooms());
	}

	@Test void bossesCanBeTwiceAsTough() {
		assertEquals("respawns=fast,bosses=double,public=no", ServerConfig.parse("bosses = Double").rooms().get(0).rules());
	}

	@Test void aFileWithOldRulesStillWorks() {
		assertEquals(List.of(new ServerConfig.Room("", "", 25570, "NORMAL", 5, USUAL, true)), ServerConfig.parse("masks = each\n1.masks = one\nrewards = each\n2.rewards = one").rooms());
	}

	@Test void hardcoreIsNormalWithoutExtraLives() {
		assertEquals(List.of(new ServerConfig.Room("", "", 25570, "NORMAL", 5, USUAL, false)), ServerConfig.parse("difficulty=hardcore").rooms());
	}

	@Test void mistakesAreNamed() {
		for (String bad : List.of("prot=1", "port=80", "rooms=99", "players=6", "open=maybe", "difficulty=hard", "bosses=two", "public=maybe", "lives=9", "4.bosses=party", "2.name=x", "just words"))
			assertThrows(IllegalArgumentException.class, () -> ServerConfig.parse(bad), bad);
	}
}

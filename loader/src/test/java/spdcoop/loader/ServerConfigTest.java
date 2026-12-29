package spdcoop.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ServerConfigTest {
	@Test void theFirstFileIsOnePrivateGameForThisComputer() {
		ServerConfig c = ServerConfig.parse(ServerConfig.FIRST);
		assertFalse(c.open());
		assertEquals("", c.game());
		assertEquals(List.of(new ServerConfig.Room("", "", 25570, false, 5)), c.rooms());
	}

	@Test void oneGameCanDifferFromTheOthers() {
		ServerConfig c = ServerConfig.parse("rooms=2\nport=30000\nopen = YES\ngame = \"C:\\Games\\new\\SPD\"\nname=Halls\npassword=a=b\n2.password=x\n2.difficulty=easy\n1.players=3\n");
		assertTrue(c.open());
		assertEquals("C:\\Games\\new\\SPD", c.game());
		assertEquals(List.of(new ServerConfig.Room("Halls 1", "a=b", 30000, "NORMAL", 3), new ServerConfig.Room("Halls 2", "x", 30001, "EASY", 5)), c.rooms());
	}

	@Test void mistakesAreNamed() {
		for (String bad : List.of("prot=1", "port=80", "rooms=99", "players=6", "open=maybe", "difficulty=hard", "2.name=x", "just words"))
			assertThrows(IllegalArgumentException.class, () -> ServerConfig.parse(bad), bad);
	}
}

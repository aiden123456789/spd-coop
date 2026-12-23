package spdcoop.base.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class UpdateCheckTest {
	@Test
	void onceADay() {
		assertTrue(UpdateCheck.due(0, 20000)); // never checked
		assertFalse(UpdateCheck.due(20000, 20000));
		assertTrue(UpdateCheck.due(20000, 20001));
	}

	@Test
	void whatWasFoundIsThereAgainAfterARestart() {
		Map<String, String> found = Map.of("a/b", "0.4.0", "c/d", ""); // c/d has no release yet
		assertEquals(found, UpdateCheck.unpack(UpdateCheck.pack(found)));
		assertTrue(UpdateCheck.unpack("").isEmpty());
	}

	@Test
	void newerGoesNumberByNumber() {
		assertTrue(UpdateCheck.newer("0.10.0", "0.9.1"));
		assertFalse(UpdateCheck.newer("0.3.0", "0.3.0"));
		assertFalse(UpdateCheck.newer("0.2.9", "0.3.0"));
	}
}

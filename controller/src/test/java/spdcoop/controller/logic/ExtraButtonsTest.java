package spdcoop.controller.logic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ExtraButtonsTest {
	private static final String MAPPING = "03000000c82d00000660000000000000,Some Pad,a:b1,b:b0,back:b10,dpup:h0.1,guide:b12,lefttrigger:a4,leftx:a0,x:b4,y:b3,start:b11,crc:b002,platform:Windows,";

	@Test void whatHasNoNameGoesByNumber() {
		ExtraButtons e = new ExtraButtons(MAPPING, 13);
		assertEquals(List.of(2, 5, 6, 7, 8, 9), e.all());
		Map<String, Float> m = new HashMap<>(Map.of("b0", 1f));
		e.read(b -> b == 2 || b == 1, m);
		assertEquals(Map.of("b0", 1f, "b102", 1f), m);
		assertTrue(new PadMap(true).assign(PadAction.EXTRA_1, PadAction.Kind.PRESS, 0, "b102").done());
		assertEquals("Button 3", PadNames.of("b102", PadNames.Family.XBOX, true));
		assertEquals(List.of("b102"), PadMap.read("JOURNAL=b102", true).inputs(PadAction.JOURNAL));
	}

	@Test void nothingIsExtraWithoutAMapping() { assertTrue(new ExtraButtons(null, 20).all().isEmpty()); }

	@Test void aTriggerIsNotAButtonAsWell() {
		ExtraButtons e = new ExtraButtons(MAPPING, 13);
		Map<String, Float> m = new HashMap<>(Map.of("a4+", 0.4f));
		e.read(b -> b == 6, m);
		assertEquals(Map.of("a4+", 0.4f), m);
		m = new HashMap<>();
		e.read(b -> b == 6, m); // the trigger is up, and the button not yet
		assertTrue(m.isEmpty());
		e.read(b -> false, m);
		e.read(b -> b == 6, m);
		assertEquals(Map.of("b106", 1f), m);
	}
}

package spdcoop.realtime.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import spdcoop.realtime.QuestLog.Quest;
import spdcoop.realtime.QuestLog.Step;

class QuestStepsTest {
	private static final float BEAT = 0.1f;

	private final QuestSteps line = new QuestSteps();

	private static Quest quest(String title, int... states) {
		List<Step> steps = new ArrayList<>();
		for (int i = 0; i < states.length; i++) steps.add(new Step(title + i, states[i]));
		return new Quest(null, title, 1, 5, steps);
	}

	private void see(float seconds, Quest... log) {
		for (float t = 0; t < seconds; t += BEAT) line.update(List.of(log), 1, BEAT);
	}

	@Test void aStepThatIsDoneIsCheckedFadesAndMakesRoomForTheNext() {
		see(1, quest("a", 0, 0));
		assertEquals("a0", line.text());
		assertFalse(line.done());
		assertEquals(1f, line.alpha());
		see(1, quest("a", 1, 0));
		assertEquals("a0", line.text());
		assertTrue(line.done());
		assertEquals(1f, line.alpha());
		see(2.5f, quest("a", 1, 0));
		assertEquals("a0", line.text());
		assertTrue(line.alpha() < 0.7f && line.alpha() > 0.1f, "" + line.alpha());
		see(1.5f, quest("a", 1, 0));
		assertEquals("a1", line.text());
		assertFalse(line.done());
	}

	@Test void afterTheLastStepThereIsNothing() {
		see(1, quest("a", 1, 0));
		assertEquals("a1", line.text());
		see(1, quest("a", 1, 1));
		assertTrue(line.done());
		see(5, quest("a", 1, 1));
		assertNull(line.text());
	}

	@Test void twoStepsDoneAtOnceAreTickedOffOneAfterTheOther() {
		see(1, quest("a", 0, 0, 0));
		see(1, quest("a", 1, 1, 0));
		assertEquals("a0", line.text());
		see(4, quest("a", 1, 1, 0));
		assertEquals("a1", line.text());
		assertTrue(line.done());
		see(5, quest("a", 1, 1, 0));
		assertEquals("a2", line.text());
	}

	@Test void aStepThatIsNoLongerToBeDoneIsSkipped() {
		see(1, quest("a", 0, 0, 0));
		see(1, quest("a", 2, 2, 0));
		assertEquals("a2", line.text());
		assertFalse(line.done());
	}

	@Test void theLatestQuestIsTheOneOnTheScreen() {
		see(1, quest("a", 0));
		see(1, quest("b", 0), quest("a", 0));
		assertEquals("b0", line.text());
	}

	@Test void whoComesBackLaterSeesTheStepTheyAreAt() {
		see(BEAT, quest("a", 1, 1, 0));
		assertEquals("a2", line.text());
		assertFalse(line.done());
	}

	@Test void aQuestThatIsFarBehindIsNotShown() {
		line.update(List.of(quest("a", 0)), 6, BEAT);
		assertNull(line.text());
	}

	@Test void anotherRunWithTheSameQuestBeginsAnew() {
		see(1, quest("a", 1, 1, 0));
		see(1, quest("a", 0, 0, 0));
		assertEquals("a0", line.text());
	}
}

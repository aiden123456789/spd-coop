package spdcoop.realtime.ui;

import java.util.List;
import spdcoop.realtime.QuestLog;
import spdcoop.realtime.QuestLog.Quest;

/**
 * Which step of the latest quest is on the screen, and how clearly. A step that is done stays for a moment with its
 * check, fades away slowly, and makes room for the next.
 */
public final class QuestSteps {
	static final float STAYS = 2, FADES = 2.5f, COMES = 0.6f;

	private String title;
	private int step = -1;
	private boolean done;
	/** How long the step has been there, or done. */
	private float time;
	private String text;

	/** The words on the screen, or null for none. */
	public String text() { return text; }
	public boolean done() { return done; }

	public float alpha() {
		if (done) return Math.max(0, Math.min(1, (STAYS + FADES - time) / FADES));
		return Math.min(1, time / COMES);
	}

	public void update(List<Quest> log, int floor, float elapsed) {
		Quest q = log.isEmpty() || floor > log.get(0).last() ? null : log.get(0);
		if (q == null) {
			title = text = null;
			return;
		}
		time += elapsed;
		if (!q.title().equals(title)) {
			title = q.title();
			show(q.current());
		}
		if (step >= q.steps().size()) show(-1); // another run
		if (done && time >= STAYS + FADES) show(next(q));
		int state = step < 0 ? QuestLog.OVER : q.steps().get(step).state();
		if (!done && state == QuestLog.DONE) {
			done = true;
			time = 0;
		} else if (state == QuestLog.OPEN && done) {
			show(step);
		}
		// Something before it is to do again, or this one is not any more.
		if (!done && q.current() != step && state != QuestLog.DONE && (state == QuestLog.OVER || q.current() < step)) show(q.current());
		text = step < 0 ? null : q.steps().get(step).text();
	}

	/** The step after this one, also if it is done already, so that nothing is ticked off unseen. */
	private int next(Quest q) {
		for (int i = step + 1; i < q.steps().size(); i++) if (q.steps().get(i).state() != QuestLog.OVER) return i;
		return q.current();
	}

	private void show(int which) {
		step = which;
		done = false;
		time = 0;
	}
}

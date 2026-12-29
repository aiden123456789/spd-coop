package spdcoop.controller.logic;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import spdcoop.controller.logic.PadAction.Kind;

/**
 * Which inputs do what on one kind of controller. Each action is either pressed, held or double tapped. Can be written as a
 * line of text and read back.
 */
public final class PadMap {
	/** Marks text written since holding and double tapping can be chosen. Older versions skip it. */
	private static final String VERSION = "version=4";
	private final boolean known;
	private final Map<PadAction, List<String>> inputs = new EnumMap<>(PadAction.class);
	private final Map<PadAction, Kind> kinds = new EnumMap<>(PadAction.class);

	/** {@code known}: SDL knows this controller's buttons, so the usual layout fits. */
	public PadMap(boolean known) {
		this.known = known;
		reset();
	}

	public void reset() { for (PadAction a : PadAction.values()) set(a, a.usual, a.defaults(known)); }

	private void set(PadAction a, Kind kind, List<String> in) {
		kinds.put(a, kind);
		inputs.put(a, new ArrayList<>(in));
	}

	public List<String> inputs(PadAction a) { return List.copyOf(inputs.get(a)); }
	/** What has to be done with them. */
	public Kind kind(PadAction a) { return kinds.get(a); }
	public boolean has(PadAction a) { return !inputs.get(a).isEmpty(); }

	/** The input at this place, or "" when it is empty. */
	public String input(PadAction a, int place) {
		List<String> in = inputs.get(a);
		return place < in.size() ? in.get(place) : "";
	}

	public String input(PadAction a, Kind kind, int place) { return kinds.get(a) == kind ? input(a, place) : ""; }

	/** Everything that this does when it is done to this input. */
	List<PadAction> on(String input, Kind kind) {
		List<PadAction> out = new ArrayList<>();
		for (PadAction a : PadAction.values()) if (kinds.get(a) == kind && inputs.get(a).contains(input)) out.add(a);
		return out;
	}

	/** The same for an input as it is called on a controller that SDL knows. */
	List<PadAction> on(String plain, Kind kind, boolean known) {
		if (known) return on(plain, kind);
		List<PadAction> out = new ArrayList<>();
		for (PadAction a : PadAction.values()) if (kinds.get(a) == kind && inputs.get(a).stream().anyMatch(in -> plain.equals(PadWords.plain(in, false, null)))) out.add(a);
		return out;
	}

	/** Whether both are on one input, whatever has to be done with it. */
	public boolean same(PadAction a, PadAction b) {
		for (String in : inputs.get(a)) if (inputs.get(b).contains(in)) return true;
		return false;
	}

	/** How far an action is pushed: as far as the furthest of its inputs. */
	float pushed(PadAction a, Map<String, Float> now) {
		float most = 0;
		for (String i : inputs.get(a)) most = Math.max(most, now.getOrDefault(i, 0f));
		return most;
	}

	/** @param done whether anything changed; @param from the action the input was taken from, or null */
	public record Change(boolean done, PadAction from) {}

	/**
	 * Puts {@code input} in this place. An action goes by one kind only, so what it had of another kind goes. If the input already
	 * did something else in this way that could be wanted at the same time, the two trade places. Refused if that would leave the
	 * player without something essential, and for holding what is a direction.
	 */
	public Change assign(PadAction a, Kind kind, int place, String input) {
		if (input.isEmpty() || !a.allows(kind) || a.with() != null && a.with().extra() && !has(a.with())) return new Change(false, null);
		boolean stays = kinds.get(a) == kind;
		place = Math.min(place, kind.inputs - 1);
		String old = stays ? input(a, place) : "";
		if (old.equals(input)) return new Change(false, null);
		if (kind == Kind.HOLD) for (PadAction o : on(input, Kind.PRESS)) if (o.direct()) return new Change(false, o);
		Map<PadAction, String> before = firsts();
		List<String> mine = stays ? inputs.get(a) : new ArrayList<>();
		if (mine.contains(input)) { // it only moves to the other place
			mine.remove(input);
			if (!old.isEmpty()) mine.set(0, old);
			mine.add(Math.min(place, mine.size()), input);
			follow(before, a);
			return new Change(true, null);
		}
		List<PadAction> owners = new ArrayList<>();
		for (PadAction o : on(input, kind)) if (o != a && !a.shares(o)) owners.add(o);
		for (PadAction o : owners) if (old.isEmpty() && o.essential() && inputs.get(o).size() == 1) return new Change(false, o);
		// What belongs to an extra ability goes when that has no button left.
		if (owners.contains(a.with()) && a.with().extra() && old.isEmpty() && inputs.get(a.with()).size() == 1) return new Change(false, a.with());
		if (place < mine.size()) mine.set(place, input);
		else mine.add(input);
		inputs.put(a, mine);
		kinds.put(a, kind);
		for (PadAction o : owners) {
			List<String> theirs = inputs.get(o);
			int at = theirs.indexOf(input);
			boolean last = theirs.size() == 1, taken = old.isEmpty() || theirs.contains(old);
			for (PadAction p : PadAction.values()) {
				if (taken || p == o || kinds.get(p) != kind || p.shares(o) || !inputs.get(p).contains(old)) continue;
				if (o.essential() && last) inputs.get(p).remove(old); // something has to go, but not this
				else taken = true;
			}
			if (taken) theirs.remove(at);
			else theirs.set(at, old);
		}
		follow(before, a);
		return new Change(true, owners.isEmpty() ? null : owners.get(0));
	}

	/** Empties this place. Returns false, and changes nothing, if the player could not do without it. */
	public boolean clear(PadAction a, int place) {
		List<String> in = inputs.get(a);
		if (place >= in.size() || a.essential() && in.size() == 1) return false;
		Map<PadAction, String> before = firsts();
		in.remove(place);
		follow(before, a);
		return true;
	}

	private Map<PadAction, String> firsts() {
		Map<PadAction, String> out = new EnumMap<>(PadAction.class);
		for (PadAction a : PadAction.values()) out.put(a, input(a, 0));
		return out;
	}

	/** What was held or double tapped on the button of another action moves along with that, unless its new place is taken. {@code not} has just been set. */
	private void follow(Map<PadAction, String> before, PadAction not) {
		List<PadAction> moved = new ArrayList<>();
		for (PadAction a : PadAction.SECOND) {
			PadAction with = a.with();
			String was = before.get(with), its = input(a, 0);
			if (!has(with)) {
				if (with.extra()) set(a, a.usual, List.of()); // it is not on the list any more
			} else if (with.extra() && was.isEmpty() && its.isEmpty()) {
				moved.add(a); // a new one
			} else if (a != not && !its.isEmpty() && its.equals(was) && its.equals(before.get(a)) && !inputs.get(with).contains(its)) {
				moved.add(a);
			}
		}
		for (PadAction a : moved) inputs.get(a).clear();
		for (PadAction a : moved) {
			if (fits(a, input(a.with(), 0))) inputs.get(a).add(input(a.with(), 0));
			else if (!before.get(a).isEmpty() && fits(a, before.get(a))) inputs.get(a).add(before.get(a));
		}
		// A direction goes on for as long as it is held, so nothing else can be there.
		for (PadAction a : PadAction.values()) if (kinds.get(a) == Kind.HOLD) inputs.get(a).removeIf(in -> on(in, Kind.PRESS).stream().anyMatch(PadAction::direct));
	}

	/** Whether nothing else is done in the same way as this action is. */
	private boolean fits(PadAction a, String input) {
		Kind kind = kinds.get(a);
		for (PadAction o : on(input, kind)) if (o != a && !a.shares(o)) return false;
		if (kind == Kind.HOLD) for (PadAction o : on(input, Kind.PRESS)) if (o.direct()) return false;
		return true;
	}

	/** Whether the settings list it: all but the extra abilities after the first that has no button yet, and what belongs to them. */
	public boolean shown(PadAction a) {
		if (a.with() != null && a.with().extra()) return has(a.with());
		if (!a.extra() || has(a)) return true;
		for (PadAction e : PadAction.EXTRAS) if (!has(e)) return e == a;
		return false;
	}

	/** One line of text with everything in it. */
	public String write() {
		StringBuilder s = new StringBuilder(VERSION);
		for (PadAction a : PadAction.values()) {
			s.append(";").append(a.name()).append('=');
			if (kinds.get(a) != Kind.PRESS) s.append(kinds.get(a).name()).append(':');
			s.append(String.join(",", inputs.get(a)));
		}
		return s.toString();
	}

	/** Reads {@link #write} back. What it doesn't mention, or can't be read, stays at its default. */
	public static PadMap read(String text, boolean known) {
		PadMap m = new PadMap(known);
		String from = text == null ? "" : text;
		boolean older = !from.contains(VERSION);
		Set<PadAction> chosen = EnumSet.noneOf(PadAction.class);
		for (String part : from.split(";")) {
			int eq = part.indexOf('=');
			if (eq < 0) continue;
			PadAction a;
			Kind kind = Kind.PRESS;
			String its = part.substring(eq + 1);
			int colon = its.indexOf(':');
			try {
				a = PadAction.valueOf(part.substring(0, eq));
				if (colon >= 0) kind = Kind.valueOf(its.substring(0, colon));
			} catch (IllegalArgumentException e) {
				continue; // from another version
			}
			if (!a.allows(kind)) continue;
			List<String> in = new ArrayList<>();
			for (String i : its.substring(colon + 1).split(",")) if (valid(i) && !in.contains(i) && in.size() < kind.inputs) in.add(i);
			if (in.isEmpty() && (a.essential() || older && a.usual != Kind.PRESS)) continue; // without a button of its own it was held, and nobody could change that
			m.set(a, kind, in);
			chosen.add(a);
		}
		if (older && !from.contains("version=3") && !from.contains("version=2")) m.renew(chosen);
		// An action newer than the text gets its usual button only if the player has not given that away.
		for (PadAction a : PadAction.values()) {
			if (chosen.contains(a) || a.essential() || a.usual != Kind.PRESS) continue;
			for (PadAction o : chosen) if (!a.shares(o) && m.kinds.get(o) == Kind.PRESS) m.inputs.get(a).removeAll(m.inputs.get(o));
		}
		for (PadAction a : PadAction.SECOND) if (!chosen.contains(a)) m.inputs.get(a).clear();
		for (PadAction a : PadAction.SECOND) if (!chosen.contains(a) && m.has(a.with()) && m.fits(a, m.input(a.with(), 0))) m.inputs.get(a).add(m.input(a.with(), 0));
		return m;
	}

	/** Text from long before: what still has its old button gets the new one, unless the player gave that something else to do. */
	private void renew(Set<PadAction> chosen) {
		if (chosen.contains(PadAction.QUICK) && inputs.get(PadAction.QUICK).equals(List.of("b17"))) chosen.remove(PadAction.QUICK);
		if (!chosen.contains(PadAction.QUICK)) set(PadAction.QUICK, Kind.HOLD, List.of());
		if (!chosen.contains(PadAction.QUICKSWAP) || !inputs.get(PadAction.QUICKSWAP).equals(known ? List.of("b18") : List.of())) return;
		for (PadAction o : chosen) if (o != PadAction.QUICKSWAP && !PadAction.QUICKSWAP.shares(o) && inputs.get(o).contains("b2")) return;
		inputs.put(PadAction.QUICKSWAP, new ArrayList<>(List.of("b2")));
	}

	static boolean valid(String input) { return input.matches("b\\d{1,3}|a\\d{1,2}[+-]|h\\d[udlr]"); }
}

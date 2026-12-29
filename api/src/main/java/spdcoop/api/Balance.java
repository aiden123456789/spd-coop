package spdcoop.api;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.json.JSONObject;

/** Timing numbers in seconds, taken from the online version. See data/balance.json. */
public final class Balance {
	private static final Balance DEFAULT = load();

	private final JSONObject root;

	public Balance(JSONObject root) {
		this.root = root;
	}

	public static Balance get() {
		return DEFAULT;
	}

	public float heroStep() { return number("hero", "step"); }
	/** Seconds that mining takes while nobody is fighting. */
	public float heroMine() { return number("hero", "mine"); }
	public float heroAttack() { return number("hero", "attack"); }
	/** Real seconds a turn lasts while an enemy is in the hero's line of sight or after them. It is one second otherwise. */
	public float combatTurn() { return number("hero", "combatTurn"); }
	public float enemyStep() { return number("enemy", "step"); }
	public float enemyWindup() { return number("enemy", "windup"); }

	/** Seconds for one turn's worth of enemy attack, the counterpart of {@link #heroAttack}. */
	public float enemyAttack(Difficulty d) {
		return (float) root.getJSONObject("enemy").getJSONObject("attack").getDouble(d.key);
	}

	/**
	 * Fields of one original class (by simple name) that change by a fixed step each turn, with
	 * that step. Empty if the class has none.
	 */
	public java.util.Map<String, Double> turnCounters(String className) {
		JSONObject all = root.getJSONObject("enemy").optJSONObject("turnCounters");
		java.util.Map<String, Double> out = new java.util.LinkedHashMap<>();
		JSONObject mine = all == null ? null : all.optJSONObject(className);
		if (mine != null) for (String k : mine.keySet()) out.put(k, mine.getDouble(k));
		return out;
	}

	/** Original classes (simple names) that heal a set amount every turn, e.g. Goo in water. */
	public boolean healsEachTurn(String className) {
		org.json.JSONArray all = root.getJSONObject("enemy").optJSONArray("turnHeals");
		if (all != null) for (int i = 0; i < all.length(); i++) if (all.getString(i).equals(className)) return true;
		return false;
	}

	private float number(String group, String key) {
		return (float) root.getJSONObject(group).getDouble(key);
	}

	private static Balance load() {
		try (InputStream in = Balance.class.getResourceAsStream("/spdcoop/balance.json")) {
			if (in == null) throw new IllegalStateException("balance.json is missing from the api jar");
			return new Balance(new JSONObject(new String(in.readAllBytes(), StandardCharsets.UTF_8)));
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
	}
}

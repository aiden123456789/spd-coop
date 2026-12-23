package spdcoop.base.ui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.fabricmc.loader.api.metadata.CustomValue;
import net.fabricmc.loader.api.metadata.ModMetadata;

/**
 * Which mods to list, what to call them and where to get them. The core modules are one line between
 * them; every other mod has a line of its own. The game itself, api and base are not listed.
 */
public final class Mods {

	/** One line on the Mods window and the title screen. */
	public static final class Entry {
		/** What the line says. */
		public final String name;
		/** The version that is installed. */
		public final String version;
		/** The page to download from, or null if the mod does not name one. */
		public final String page;
		/** "owner/name" on GitHub to look for releases at, or null if there is nothing to check. */
		public final String repo;

		Entry(String name, String version, String page, String repo) {
			this.name = name;
			this.version = version;
			this.page = page;
			this.repo = repo;
		}
	}

	private static final String REPO = "brandoncamp16/spd-coop";
	private static final String PAGE = "https://github.com/" + REPO;
	/** The key a mod names its download page with in its fabric.mod.json. */
	private static final String UPDATE_PAGE = "update_page";
	/** The core modules share one line, counted once whatever of them is installed. */
	private static final String[] COOP = {"spdcoop-client", "spdcoop-server", "spdcoop-net"};
	private static final String[][] OURS = {
			{"spdcoop-realtime", "Real Time Combat"},
			{"spdcoop-controller", "Controller Support"},
			{"spdcoop-quickslots", "Expanded Quick Slots"},
			{"spdcoop-soundtrack", "Better Soundtrack"},
			{"spdcoop-shopkeeper", "Killable Shopkeeper"},
			{"spdcoop-dropamount", "Drop Amount"}
	};
	/** What mods run on, and not mods to anyone who plays. */
	private static final Set<String> HIDDEN = Set.of("shatteredpd", "fabric", "java", "fabricloader", "mixinextras");

	private Mods() {}

	/** Everything worth listing, in the order the pictures show, ours first. */
	public static List<Entry> installed() {
		List<Entry> out = new ArrayList<>();
		try {
			Collection<ModContainer> all = FabricLoader.getInstance().getAllMods();
			String coop = versionOf(all, COOP);
			if (coop != null) out.add(new Entry("Co-op Multiplayer", coop, PAGE, REPO));
			for (String[] ours : OURS) {
				String v = versionOf(all, new String[] {ours[0]});
				if (v != null) out.add(new Entry(ours[1], v, PAGE, REPO));
			}
			for (ModContainer mod : all) {
				ModMetadata m = mod.getMetadata();
				String id = m.getId();
				if (id == null || id.startsWith("spdcoop-") || HIDDEN.contains(id)) continue;
				String page = null;
				if (m.containsCustomValue(UPDATE_PAGE) && m.getCustomValue(UPDATE_PAGE).getType() == CustomValue.CvType.STRING) {
					page = m.getCustomValue(UPDATE_PAGE).getAsString().strip();
					if (page.isEmpty()) page = null;
				}
				out.add(new Entry(m.getName(), m.getVersion().toString(), page, repoOf(page)));
			}
		} catch (Throwable t) {
			// not under Fabric, or the metadata could not be read: there is nothing to list
		}
		return out;
	}

	/** The version of the co-op mod itself, for the title screen. */
	public static String coopVersion() {
		try {
			String v = versionOf(FabricLoader.getInstance().getAllMods(), COOP);
			return v != null ? v : "0.0.0";
		} catch (Throwable t) {
			return "0.0.0";
		}
	}

	private static String versionOf(Collection<ModContainer> all, String[] ids) {
		for (ModContainer mod : all) {
			ModMetadata m = mod.getMetadata();
			for (String id : ids) if (id.equals(m.getId())) return m.getVersion().toString();
		}
		return null;
	}

	/** The owner and name of a GitHub page, or null if the page is somewhere else. */
	static String repoOf(String page) {
		if (page == null) return null;
		String prefix = "https://github.com/";
		if (!page.startsWith(prefix)) return null;
		String rest = page.substring(prefix.length());
		int slash = rest.indexOf('/');
		if (slash <= 0) return null;
		String owner = rest.substring(0, slash);
		int end = rest.indexOf('/', slash + 1);
		String repo = end < 0 ? rest.substring(slash + 1) : rest.substring(slash + 1, end);
		return repo.isEmpty() ? null : owner + "/" + repo;
	}
}
package spdcoop.server;

import java.io.IOException;
import java.nio.file.Path;
import java.util.function.Consumer;

/** What whoever runs a server can type, and what they are told. All of it on the host's thread. */
final class Console {
	private static final String HELP = "list, say TEXT, kick NAME, ban NAME, unban NAME, release NAME (their hero then goes to whoever next joins under that name), save, stop";
	private final GameServer server;
	private final Bans bans;
	private final Consumer<String> out;

	Console(GameServer server, Path bans, Consumer<String> out) {
		this.server = server;
		this.bans = new Bans(bans);
		this.out = out;
	}

	void tell(String line) { out.accept(line); }

	boolean banned(String address, String owner) { return bans.has(address, owner); }

	void run(String line) {
		String[] words = line.strip().split("\\s+", 2);
		String rest = words.length > 1 ? words[1].strip() : "";
		try {
			switch (words[0].toLowerCase(java.util.Locale.ROOT)) {
				case "" -> { }
				case "list" -> server.people().forEach(out);
				case "say" -> { if (!rest.isEmpty()) server.announce(rest); }
				case "kick" -> out.accept(server.kick(rest, "You were removed from the game") == null ? nobody(rest) : rest + " was removed. They can join again.");
				case "ban" -> ban(rest);
				case "unban" -> out.accept(bans.remove(rest) ? rest + " may join again." : rest + " is not banned.");
				case "release" -> out.accept(server.release(rest) ? "The hero " + rest + " belongs to whoever joins under that name next." : "There is no hero called " + rest + " whose player is away.");
				case "save" -> out.accept(server.saveNow() ? "Saved." : "There is nothing to save, or it did not work.");
				case "stop" -> server.stop();
				default -> out.accept("Commands: " + HELP);
			}
		} catch (IOException e) {
			out.accept("The list of bans could not be written: " + e.getMessage());
		} catch (RuntimeException e) {
			e.printStackTrace();
			out.accept("That went wrong: " + e);
		}
	}

	private void ban(String name) throws IOException {
		GameServer.Gone gone = server.kick(name, "You are banned from this server");
		if (gone == null) {
			out.accept(nobody(name));
			return;
		}
		bans.add(name, gone.address(), gone.owner());
		out.accept(name + " was removed and is banned.");
	}

	private static String nobody(String name) { return name.isEmpty() ? "Which player?" : "Nobody called " + name + " is here."; }
}

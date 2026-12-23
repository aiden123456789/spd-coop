package spdcoop.testkit;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import spdcoop.net.Messages;
import spdcoop.net.Protocol;
import spdcoop.server.GameServer;

/** What whoever runs a dedicated server can do from its console, and that it saves by itself. */
final class ConsoleCheck {
	private final NetCheck.Check check;
	private final Path folder = Files.createTempDirectory("spdcoop"), file = folder.resolve("run.dat"), bans = folder.resolve("bans.txt"), ops = folder.resolve("ops.txt");
	private final GameServer server;
	private final List<NetCheck.Client> clients = new ArrayList<>();
	private final List<String> said = new ArrayList<>();
	private long now = 1_000_000;

	private ConsoleCheck(NetCheck.Check check) throws IOException {
		this.check = check;
		server = new GameServer(0, InetAddress.getLoopbackAddress(), "", 4242, file, false);
		server.console(bans, ops, said::add);
		server.limit(2);
	}

	static void run(NetCheck.Check check) {
		try {
			ConsoleCheck c = new ConsoleCheck(check);
			try {
				c.play();
			} finally {
				for (NetCheck.Client x : c.clients) x.conn.close(1000, "");
				c.server.close();
				try (Stream<Path> all = Files.walk(c.folder)) {
					for (Path p : all.sorted(Comparator.reverseOrder()).toList()) Files.delete(p);
				}
			}
		} catch (Exception e) {
			e.printStackTrace();
			check.check("a server is run from its console", false, e.toString());
		}
	}

	private boolean until(int beats, BooleanSupplier done) throws IOException, InterruptedException {
		for (int i = 0; i < beats; i++) {
			server.beat(now += 25);
			if (i % 80 == 79) for (NetCheck.Client c : clients) if (!c.conn.closed()) c.send(new Messages.Ping(now));
			Thread.sleep(1);
			for (NetCheck.Client c : clients) c.read();
			if (done.getAsBoolean()) return true;
		}
		return false;
	}

	private NetCheck.Client join(String name, String token) throws IOException, InterruptedException {
		NetCheck.Client c = new NetCheck.Client(server.port(), name, "", Protocol.VERSION, "WARRIOR", token);
		clients.add(c);
		until(2000, () -> c.refused != null || c.welcome != null);
		return c;
	}

	/** Types a line and returns what was said about it. */
	private String type(String line) throws IOException, InterruptedException {
		said.clear();
		server.command(line);
		until(3, () -> false);
		return String.join("; ", said);
	}

	private boolean closed(NetCheck.Client c, String why) throws IOException, InterruptedException { return until(400, c.conn::closed) && c.conn.closeReason().equals(why); }

	private void play() throws Exception {
		NetCheck.Client ann = join("ann", "a"), bob = join("bob", "b");
		String full = join("cat", "c").refused, list = type("list");
		check.check("the console lists who plays, and the limit holds", "This game is full".equals(full) && list.startsWith("2 of 2 players") && list.contains("ann, warrior, level 1, floor 1, from 127.0.0.1") && list.contains("bob"), full + " / " + list);

		type("say back in five");
		check.check("what the console says reaches everyone", until(100, () -> ann.lines.stream().anyMatch(l -> l.contains("back in five")) && bob.lines.stream().anyMatch(l -> l.contains("back in five"))), "" + ann.lines);

		String kick = type("KICK Bob");
		boolean out = closed(bob, "You were removed from the game");
		NetCheck.Client again = join("bob", "b");
		check.check("somebody who is kicked can come back to their hero", out && again.welcome != null && again.welcome.heroId() == bob.welcome.heroId(), kick);

		String ban = type("ban bob");
		out = closed(again, "You are banned from this server");
		String other = join("carl", "b").refused;
		boolean stillAnn = !ann.conn.closed();
		String unban = type("unban BOB");
		NetCheck.Client back = join("bob", "b");
		check.check("somebody who is banned cannot, under any name, until that is taken back", out && "You are banned from this server".equals(other) && stillAnn && back.welcome != null, ban + " / " + other + " / " + unban);

		type("kick bob");
		String taken = join("bob", "new computer").refused;
		String release = type("release bob");
		NetCheck.Client moved = join("bob", "new computer");
		check.check("a hero can be given to a player who lost their secret", taken != null && taken.contains("belongs to another") && moved.welcome != null && moved.welcome.heroId() == bob.welcome.heroId(), taken + " / " + release);

		moved.send(new Messages.Chat("/kick ann"));
		boolean refused = until(100, () -> moved.lines.stream().anyMatch(l -> l.contains("Only operators"))) && !ann.conn.closed() && !ann.chat.contains("/kick ann");
		String op = type("op ann"), twice = type("op Ann"), nobody = type("op zoe"), names = type("ops");
		boolean told = until(100, () -> ann.members.stream().anyMatch(m -> m.name().equals("ann") && m.op()) && ann.members.stream().noneMatch(m -> m.name().equals("bob") && m.op()));
		check.check("only operators can use commands in the chat", refused && told && names.equals("Operators: ann") && twice.contains("already") && nobody.startsWith("Nobody"), op + " / " + twice + " / " + nobody + " / " + names);

		ann.lines.clear();
		ann.send(new Messages.Chat("/list"));
		ann.send(new Messages.Chat("/stop"));
		ann.send(new Messages.Chat("/kick ann"));
		boolean listed = until(100, () -> ann.lines.stream().anyMatch(l -> l.contains("cannot remove yourself")));
		ann.send(new Messages.Chat("/kick BOB"));
		check.check("an operator lists and removes players, but sees no addresses and cannot stop the server", closed(moved, "You were removed from the game") && listed && !ann.conn.closed()
				&& ann.lines.stream().anyMatch(l -> l.contains("bob")) && ann.lines.stream().noneMatch(l -> l.contains("127.0.0.1")) && ann.lines.stream().anyMatch(l -> l.contains("own console")), "" + ann.lines);
		String deop = type("deop ANN");
		ann.send(new Messages.Chat("/say hello"));
		check.check("an operator can lose that again", until(100, () -> ann.lines.stream().anyMatch(l -> l.contains("Only operators"))) && type("ops").contains("no operators"), deop);

		Files.deleteIfExists(file);
		String save = type("save");
		boolean asked = Files.exists(file);
		Files.deleteIfExists(file);
		boolean itself = until(2500, () -> Files.exists(file));
		check.check("the run is saved on request, and every minute by itself", asked && save.equals("Saved.") && itself, save + ", by itself " + itself);

		check.check("nonsense is answered with the commands", type("dance").startsWith("Commands: list") && type("kick").equals("Which player?") && type("kick zoe").startsWith("Nobody"), "" + said);
	}
}

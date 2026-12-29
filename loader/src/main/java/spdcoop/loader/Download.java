package spdcoop.loader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.List;
import java.util.Properties;
import java.util.function.DoubleConsumer;

/** Gets the game from its maker's own release page. Nothing but the very file the mods were written for is kept. */
final class Download {
	private static final Properties GAME = read();
	static final String NAME = GAME.getProperty("name"), PAGE = GAME.getProperty("page"), VERSION = GAME.getProperty("version");

	private final String name;
	private final URI from;
	private final String sha256;
	private final long size;
	private volatile boolean stopped;
	private volatile InputStream open;

	/** The one these mods are for. */
	Download() { this(NAME, URI.create(GAME.getProperty("from")), GAME.getProperty("sha256"), Long.parseLong(GAME.getProperty("size"))); }

	Download(String name, URI from, String sha256, long size) {
		this.name = name;
		this.from = from;
		this.sha256 = sha256;
		this.size = size;
	}

	private static Properties read() {
		Properties p = new Properties();
		try (InputStream in = Download.class.getResourceAsStream("/game.properties")) {
			p.load(in);
		} catch (IOException e) {
			throw new IllegalStateException(e);
		}
		return p;
	}

	/**
	 * Puts the game into the first of these folders that takes it, and says where. A file of that name that is there already is left alone, and
	 * the next folder is tried. {@code progress} hears of it from 0 to 1. Takes its time, so not on Swing's thread.
	 */
	Path into(List<Path> folders, DoubleConsumer progress) throws IOException, InterruptedException {
		Path part = null, to = null;
		IOException why = null;
		for (Path f : folders) {
			if (Files.exists(f.resolve(name))) continue;
			try {
				Files.createDirectories(f);
				part = Files.createTempFile(f, name, ".part");
				part.toFile().deleteOnExit(); // the window can be closed in the middle of it
				to = f.resolve(name);
				break;
			} catch (IOException e) { // the mods' jar can lie where nobody may write
				why = e;
			}
		}
		if (part == null) throw why != null ? why : new IOException(name + " is there already, but it is not the right one.");
		try {
			fetch(part, progress);
			if (stopped) throw new IOException("Stopped");
			if (!GameLocator.sha256(part).equals(sha256)) throw new IOException("What arrived is not the game.");
			return Files.move(part, to, StandardCopyOption.ATOMIC_MOVE);
		} finally {
			Files.deleteIfExists(part);
		}
	}

	private void fetch(Path part, DoubleConsumer progress) throws IOException, InterruptedException {
		HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(20)).build();
		HttpResponse<InputStream> r = client.send(HttpRequest.newBuilder(from).timeout(Duration.ofSeconds(60)).build(), HttpResponse.BodyHandlers.ofInputStream());
		try (InputStream in = r.body(); OutputStream out = Files.newOutputStream(part)) {
			open = in;
			if (r.statusCode() != 200) throw new IOException("The page answered with " + r.statusCode() + ".");
			byte[] some = new byte[1 << 16];
			long done = 0;
			for (int n; !stopped && (n = in.read(some)) >= 0; ) {
				done += n;
				if (done > size) throw new IOException("What arrives is not the game.");
				out.write(some, 0, n);
				progress.accept((double) done / size);
			}
		}
	}

	/** Gives up, also in the middle of it. */
	void stop() {
		stopped = true;
		InputStream in = open;
		if (in == null) return;
		try {
			in.close();
		} catch (IOException e) {
			// then it ends by itself
		}
	}

	boolean stopped() { return stopped; }
}

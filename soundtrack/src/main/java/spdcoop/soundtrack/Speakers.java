package spdcoop.soundtrack;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.audio.Music;
import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.files.FileHandle;
import com.watabou.noosa.Game;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

/** Plays the recordings, several at once. The game's own player can only do one. */
final class Speakers implements Deck {
	private static final class Voice {
		final Music music;
		final boolean loop;
		float level;

		Voice(Music music, boolean loop, float level) {
			this.music = music;
			this.loop = loop;
			this.level = level;
		}
	}

	private final Map<Clip, Voice> voices = new EnumMap<>(Clip.class);
	/** Recordings that could not be played; each is reported once and left out after that. */
	private final Set<Clip> broken = EnumSet.noneOf(Clip.class);
	/** Short sounds by file name; null for one that could not be loaded. */
	private final Map<String, Sound> effects = new HashMap<>();
	private float volume;
	private boolean paused;

	@Override
	public void start(Clip clip, boolean loop, float level) {
		stop(clip);
		if (broken.contains(clip)) return;
		try {
			Music m = Gdx.audio.newMusic(new Recording(clip.file));
			voices.put(clip, new Voice(m, loop, level));
			m.setLooping(loop);
			m.setVolume(volume * level);
			if (!paused) m.play();
		} catch (RuntimeException e) {
			broken.add(clip);
			Game.reportException(e);
		}
	}

	@Override
	public void level(Clip clip, float level) {
		Voice v = voices.get(clip);
		if (v == null) return;
		v.level = level;
		v.music.setVolume(volume * level);
	}

	@Override
	public void stop(Clip clip) {
		Voice v = voices.remove(clip);
		if (v != null) v.music.dispose();
	}

	/** Follows the game's music volume, and its pause while the window is minimized. */
	void follow(float volume, boolean paused) {
		if (volume != this.volume) {
			this.volume = volume;
			for (Voice v : voices.values()) v.music.setVolume(volume * v.level);
		}
		if (paused != this.paused) {
			this.paused = paused;
			for (Voice v : voices.values()) {
				if (paused) v.music.pause();
				else v.music.play();
			}
		}
		// Too many sounds at once can leave none of the sound card's voices for one that starts.
		if (!paused) for (Voice v : voices.values()) if (v.loop && !v.music.isPlaying()) v.music.play();
	}

	void effect(String file, float volume) {
		try {
			if (!effects.containsKey(file)) {
				effects.put(file, null);
				effects.put(file, Gdx.audio.newSound(new Recording(file)));
			}
			Sound s = effects.get(file);
			if (s == null) return;
			s.stop(); // they ring for seconds, and quick repeats would pile up
			s.play(volume);
		} catch (RuntimeException e) {
			Game.reportException(e);
		}
	}

	void close() {
		for (Voice v : voices.values()) v.music.dispose();
		voices.clear();
		for (Sound s : effects.values()) if (s != null) s.dispose();
		effects.clear();
	}

	/** A file inside our own jar, which the game's file system does not have to know about. */
	static final class Recording extends FileHandle {
		private final String path;

		Recording(String name) {
			super(name);
			path = "/spdcoop/soundtrack/" + name;
		}

		@Override
		public InputStream read() {
			InputStream in = Recording.class.getResourceAsStream(path);
			if (in == null) throw new IllegalStateException("missing " + path);
			return in;
		}

		@Override
		public long length() {
			try (InputStream in = read()) {
				return in.readAllBytes().length;
			} catch (IOException e) {
				return 0;
			}
		}

		@Override public boolean exists() { return true; }
	}
}

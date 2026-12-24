package spdcoop.soundtrack;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import java.util.List;
import spdcoop.api.tutorial.GuidePage;
import spdcoop.api.tutorial.TutorialPart;

/** This mod's page in the guidebook. */
public final class SoundtrackTutorial implements TutorialPart {
	@Override public String name() { return "Better Soundtrack"; }
	@Override public String news() { return "A second soundtrack."; }
	@Override public int order() { return 70; }

	@Override
	public List<GuidePage> pages() {
		return List.of(new GuidePage("Another Soundtrack", ItemSpriteSheet.ARTIFACT_HORN1, () -> "Switch on _Better Soundtrack_ in the _Audio Settings_ to hear music and dungeon sounds recorded by a player. The original music is still there when you switch it off."));
	}
}

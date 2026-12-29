package spdcoop.client;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.shatteredpixel.shatteredpixeldungeon.levels.CavesBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import org.junit.jupiter.api.Test;

class DecorTest {
	@Test
	void findsWhatPaintsTheWaysOutBehindTheBosses() {
		assertNotNull(Decor.painter(CavesBossLevel.ArenaVisuals.class));
		assertNotNull(Decor.painter(HallsBossLevel.CenterPieceVisuals.class));
		assertNotNull(Decor.painter(HallsBossLevel.CenterPieceWalls.class));
		assertNull(Decor.painter(CavesBossLevel.CityEntrance.class));
	}
}

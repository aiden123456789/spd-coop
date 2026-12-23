package spdcoop.net;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * The delta payload helpers. Every round trip goes through the real codec rather than through a
 * second writer, so these tests fail if {@code Deltas} and {@code Codec} ever disagree.
 */
class DeltasTest {

	/** Encodes one change as part of a Delta and decodes the change back out. */
	private static Messages.Delta.Change throughTheCodec(int entityId, int kind, byte[] payload) {
		Messages.Delta sent = new Messages.Delta(List.of(new Messages.Delta.Change(entityId, kind, payload)));
		Messages.Delta back = (Messages.Delta) Codec.decode(Codec.encode(sent));
		assertEquals(1, back.changes().size());
		Messages.Delta.Change got = back.changes().get(0);
		assertEquals(entityId, got.entityId());
		assertEquals(kind, got.kind());
		return got;
	}

	@Test
	void moveRoundTripsThroughTheCodec() {
		Messages.Delta.Change got = throughTheCodec(7, Messages.Delta.KIND_MOVE, Deltas.move(-3, 128));
		assertArrayEquals(new int[] {-3, 128}, Deltas.readMove(got.payload()));
	}

	@Test
	void hpRoundTripsThroughTheCodec() {
		Messages.Delta.Change got = throughTheCodec(9, Messages.Delta.KIND_HP, Deltas.hp(-17));
		assertEquals(-17, Deltas.readHp(got.payload()));
	}

	@Test
	void zigzagMatchesTheDocumentedEncoding() {
		// zigzag maps 0, -1, 1, -2, 2 ... onto 0, 1, 2, 3, 4 ..., and each of those is one byte
		assertArrayEquals(new byte[] {0}, Deltas.hp(0));
		assertArrayEquals(new byte[] {1}, Deltas.hp(-1));
		assertArrayEquals(new byte[] {2}, Deltas.hp(1));
		assertArrayEquals(new byte[] {3}, Deltas.hp(-2));
		assertArrayEquals(new byte[] {4}, Deltas.hp(2));
	}

	@Test
	void movePayloadIsBothVarintsBackToBack() {
		assertArrayEquals(new byte[] {2, 2}, Deltas.move(1, 1));
		assertArrayEquals(new byte[] {0, 1}, Deltas.move(0, -1));
	}

	@Test
	void extremesSurviveARoundTrip() {
		int[][] cases = {{0, 0}, {-1, 1}, {1, -1}, {127, -128}, {63, 64},
				{Integer.MAX_VALUE, Integer.MIN_VALUE}, {Integer.MIN_VALUE, Integer.MAX_VALUE}};
		for (int[] xy : cases) {
			Messages.Delta.Change got = throughTheCodec(1, Messages.Delta.KIND_MOVE, Deltas.move(xy[0], xy[1]));
			assertArrayEquals(xy, Deltas.readMove(got.payload()), "x=" + xy[0] + " y=" + xy[1]);
		}
		for (int hp : new int[] {0, 1, -1, Integer.MAX_VALUE, Integer.MIN_VALUE, 255, -255}) {
			Messages.Delta.Change got = throughTheCodec(1, Messages.Delta.KIND_HP, Deltas.hp(hp));
			assertEquals(hp, Deltas.readHp(got.payload()), "hp=" + hp);
		}
	}

	@Test
	void aPayloadThatIsNotExactlyTheShapeIsRefused() {
		byte[] withExtra = Arrays.copyOf(Deltas.hp(1), 2); // a trailing zero the reader never asked for
		assertThrows(ProtocolException.class, () -> Deltas.readHp(withExtra));
		assertThrows(ProtocolException.class, () -> Deltas.readMove(new byte[] {2})); // one varint, not two
		assertThrows(ProtocolException.class, () -> Deltas.readMove(Deltas.hp(1))); // one byte cannot hold two varints
	}

	@Test
	void aNullOrEmptyPayloadIsRefused() {
		assertThrows(ProtocolException.class, () -> Deltas.readHp(null));
		assertThrows(ProtocolException.class, () -> Deltas.readMove(null));
		assertThrows(ProtocolException.class, () -> Deltas.readMove(new byte[0]));
	}

	@Test
	void anEnemysTurnComesBackInSeconds() {
		Messages.Delta.Change got = throughTheCodec(7, Messages.Delta.KIND_FOE_TURN, Deltas.foeTurn(0.76f, 0.5f));
		assertArrayEquals(new float[] {0.76f, 0.5f}, Deltas.readFoeTurn(got.payload()), 1e-3f);
		assertArrayEquals(new float[] {5.1f, 5.1f}, Deltas.readFoeTurn(Deltas.foeTurn(60, 59)), 1e-3f);
		assertThrows(ProtocolException.class, () -> throughTheCodec(7, Messages.Delta.KIND_FOE_TURN, new byte[] {1, 2}));
		assertThrows(ProtocolException.class, () -> throughTheCodec(7, Messages.Delta.KIND_TURN, new byte[] {1, 2}));
		assertThrows(ProtocolException.class, () -> throughTheCodec(7, Messages.Delta.KIND_TURN, new byte[] {0, 0}));
		assertArrayEquals(Deltas.foeTurn(0.76f, 0.5f), throughTheCodec(7, Messages.Delta.KIND_TURN, Deltas.foeTurn(0.76f, 0.5f)).payload());
		assertThrows(ProtocolException.class, () -> throughTheCodec(7, Messages.Delta.KIND_FOE_TURN, new byte[1]));
		assertEquals(300, Deltas.readHp(throughTheCodec(7, Messages.Delta.KIND_HIT, Deltas.hp(300)).payload()));
		assertThrows(ProtocolException.class, () -> throughTheCodec(7, Messages.Delta.KIND_HIT, Deltas.hp(0)));
		assertThrows(ProtocolException.class, () -> throughTheCodec(7, Messages.Delta.KIND_HIT, Deltas.move(3, 4)));
	}

	@Test
	void whatSomeoneDidComesBack() {
		Deltas.Act a = new Deltas.Act(1, 300, 12, -1, "crimson potion");
		assertEquals(a, Deltas.readAct(throughTheCodec(7, Messages.Delta.KIND_ACT, Deltas.act(a)).payload()));
		String longest = "x".repeat(Protocol.ITEM_MAX);
		assertEquals(longest, Deltas.readAct(Deltas.act(new Deltas.Act(1, 0, 0, 0, longest + "yz"))).item());
		assertThrows(ProtocolException.class, () -> throughTheCodec(7, Messages.Delta.KIND_ACT, new byte[0]));
		assertThrows(ProtocolException.class, () -> throughTheCodec(7, Messages.Delta.KIND_ACT, new byte[] {1, 0, 0, 0, 0, 0}));
		assertThrows(ProtocolException.class, () -> throughTheCodec(7, Messages.Delta.KIND_ACT, new byte[] {1, 0, 0, 3, 0})); // icon -2
	}

	@Test
	void severalChangesInOneDeltaKeepTheirsApart() {
		Messages.Delta sent = new Messages.Delta(List.of(
				new Messages.Delta.Change(1, Messages.Delta.KIND_MOVE, Deltas.move(4, -5)),
				new Messages.Delta.Change(2, Messages.Delta.KIND_HP, Deltas.hp(-3)),
				new Messages.Delta.Change(3, Messages.Delta.KIND_REMOVE, new byte[0])));
		Messages.Delta back = (Messages.Delta) Codec.decode(Codec.encode(sent));
		assertEquals(3, back.changes().size());
		assertArrayEquals(new int[] {4, -5}, Deltas.readMove(back.changes().get(0).payload()));
		assertEquals(-3, Deltas.readHp(back.changes().get(1).payload()));
		assertEquals(0, back.changes().get(2).payload().length);
	}
}
package spdcoop.server.headless;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Empties the static "update the screen" methods that rule code calls, as their classes load. */
public final class HeadlessPlugin implements IMixinConfigPlugin {
	/** Classes where only these methods are emptied; every other listed class loses all of them. */
	private static final Map<String, Set<String>> ONLY = Map.of(
			"com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene", Set.of("shake", "showBadge"),
			// Badges belong to a player's own profile, and a network game leaves those alone.
			"com.shatteredpixel.shatteredpixeldungeon.Badges", Set.of("displayBadge"),
			"com.watabou.noosa.Game", Set.of("resetScene"),
			// One player's death is not the end of the run, and the host has a save of its own.
			"com.shatteredpixel.shatteredpixeldungeon.Dungeon", Set.of("saveAll", "deleteGame", "fail"),
			"com.shatteredpixel.shatteredpixeldungeon.Bones", Set.of("leave"));

	@Override
	public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {
		if (!mixin.endsWith(".BlankedClasses") && !mixin.endsWith(".GameSceneMixin")) return;
		Set<String> only = ONLY.get(target);
		for (MethodNode m : node.methods) {
			boolean ours = (m.access & Opcodes.ACC_STATIC) != 0 && (m.access & Opcodes.ACC_SYNTHETIC) == 0
					&& !m.name.startsWith("<") && (only == null || only.contains(m.name));
			if (ours) blank(m);
		}
	}

	private static void blank(MethodNode m) {
		Type type = Type.getReturnType(m.desc);
		m.instructions.clear();
		m.tryCatchBlocks.clear();
		if (m.localVariables != null) m.localVariables.clear();
		int zero = switch (type.getSort()) {
			case Type.VOID -> Opcodes.NOP;
			case Type.OBJECT, Type.ARRAY -> Opcodes.ACONST_NULL;
			case Type.FLOAT -> Opcodes.FCONST_0;
			case Type.LONG -> Opcodes.LCONST_0;
			case Type.DOUBLE -> Opcodes.DCONST_0;
			default -> Opcodes.ICONST_0;
		};
		m.instructions.add(new InsnNode(zero));
		m.instructions.add(new InsnNode(type.getOpcode(Opcodes.IRETURN)));
		m.maxStack = 2;
	}

	@Override public void onLoad(String mixinPackage) {}
	@Override public String getRefMapperConfig() { return null; }
	/** This mod also ships to players, whose window must stay whole: only a headless process is emptied. */
	@Override public boolean shouldApplyMixin(String target, String mixin) { return Boolean.getBoolean("spdcoop.headless"); }
	@Override public void acceptTargets(Set<String> mine, Set<String> others) {}
	@Override public List<String> getMixins() { return null; }
	@Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}

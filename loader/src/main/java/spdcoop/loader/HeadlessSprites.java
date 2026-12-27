package spdcoop.loader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import net.fabricmc.loader.impl.game.patch.GamePatch;
import net.fabricmc.loader.impl.launch.FabricLauncher;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Headless runs only (tests and the multiplayer server): turns every creature sprite class into a stand-in, in memory.
 *
 * <p>Game rules sometimes cast a creature's sprite to its own class (Goo's code calls its
 * sprite's pump-up animation, for example), so the headless stage must hand out instances of the real
 * classes. Those classes draw, load textures and wait for animations. Here every method of the
 * base creature sprite and its subclasses does nothing, except that anything given a completion
 * callback, and attack, zap and operate, ask the stage to finish at once. Points and emitters
 * come back as harmless objects. What the rules want the creature to show - text above it, a mood,
 * an animation of its own - is reported to the stage, for the players who can see it. The stage
 * creates the objects without running their constructors. A game window never gets this patch: it only runs with {@code --headless}.
 */
final class HeadlessSprites extends GamePatch {
	static final String PACKAGE = "com/shatteredpixel/shatteredpixeldungeon/sprites/";
	static final String BASE = PACKAGE + "CharSprite";
	/** Effect sprites that rules wait on through a callback (a thrown dart, for example). */
	static final Set<String> EXTRA = Set.of(PACKAGE + "MissileSprite");
	static final String CALLBACK = "Lcom/watabou/utils/Callback;";
	/** Called instead of attack, zap and operate: (sprite, action name, target cell, callback or null). */
	static final String HOOK_OWNER = "spdcoop/server/headless/Stage";
	static final String HOOK_DESC = "(Ljava/lang/Object;Ljava/lang/String;I" + CALLBACK + ")V";
	/** What the base class shows on request. Its other methods move and draw, which the players' windows do by themselves. */
	static final Set<String> MOODS = Set.of("showAlert", "hideAlert", "showInvestigate", "hideInvestigate", "showLost", "hideLost",
			"hideEmo", "burst", "aura", "clearAura", "turnTo", "jump");

	@Override
	public void process(FabricLauncher launcher, Function<String, ClassNode> classSource, Consumer<ClassNode> classEmitter) {
		if (SpdGameProvider.entrypoint == null) return; // a window: never
		Map<String, ClassNode> nodes = new HashMap<>();
		for (String name : spriteClassNames()) {
			ClassNode node = classSource.apply(name.replace('/', '.'));
			if (node != null) nodes.put(node.name, node);
		}
		Set<String> base = new HashSet<>();
		for (String s = PACKAGE + "MobSprite"; s != null && !s.equals("java/lang/Object"); ) {
			ClassNode node = nodes.containsKey(s) ? nodes.get(s) : classSource.apply(s.replace('/', '.'));
			if (node == null) break;
			for (MethodNode m : node.methods) base.add(m.name);
			s = node.superName;
		}
		base.removeAll(MOODS);
		base.add("updateArmor"); // the hero's, which goes by what the hero wears
		base.remove("fall");
		for (ClassNode node : nodes.values()) {
			if (!node.name.equals(BASE) && !EXTRA.contains(node.name) && !extendsBase(node, nodes, classSource)) continue;
			for (MethodNode m : node.methods) stub(m, base);
			classEmitter.accept(node);
		}
	}

	private static List<String> spriteClassNames() {
		List<String> names = new ArrayList<>();
		try (ZipFile zip = new ZipFile(SpdGameProvider.game.jar().toFile())) {
			for (ZipEntry e : java.util.Collections.list(zip.entries())) {
				String n = e.getName();
				if (n.startsWith(PACKAGE) && n.endsWith(".class")) names.add(n.substring(0, n.length() - 6));
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return names;
	}

	private static boolean extendsBase(ClassNode node, Map<String, ClassNode> nodes, Function<String, ClassNode> source) {
		for (String s = node.superName; s != null && !s.equals("java/lang/Object"); ) {
			if (s.equals(BASE)) return true;
			ClassNode parent = nodes.containsKey(s) ? nodes.get(s) : source.apply(s.replace('/', '.'));
			if (parent == null) return false;
			s = parent.superName;
		}
		return false;
	}

	static void stub(MethodNode m, Set<String> base) {
		if ((m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_NATIVE | Opcodes.ACC_STATIC)) != 0) return;
		if (m.name.startsWith("<")) return; // constructors never run; static setup is harmless
		InsnList code = new InsnList();
		Type[] args = Type.getArgumentTypes(m.desc);
		boolean action = (m.name.equals("attack") || m.name.equals("zap") || m.name.equals("operate"))
				&& args.length >= 1 && args[0].getSort() == Type.INT;
		int callbackSlot = -1;
		for (int i = 0, slot = 1; i < args.length; slot += args[i].getSize(), i++) {
			if (args[i].getDescriptor().equals(CALLBACK)) callbackSlot = slot;
		}
		int stack = report(m, args, base, code);
		if (action || callbackSlot > 0) {
			code.add(new VarInsnNode(Opcodes.ALOAD, 0));
			code.add(new LdcInsnNode(m.name));
			if (action) code.add(new VarInsnNode(Opcodes.ILOAD, 1)); else code.add(new InsnNode(Opcodes.ICONST_M1));
			if (callbackSlot > 0) code.add(new VarInsnNode(Opcodes.ALOAD, callbackSlot)); else code.add(new InsnNode(Opcodes.ACONST_NULL));
			code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK_OWNER, "spriteAction", HOOK_DESC, false));
		}
		Type r = Type.getReturnType(m.desc);
		switch (r.getSort()) {
			case Type.VOID -> code.add(new InsnNode(Opcodes.RETURN));
			case Type.BOOLEAN, Type.CHAR, Type.BYTE, Type.SHORT, Type.INT -> { code.add(new InsnNode(Opcodes.ICONST_0)); code.add(new InsnNode(Opcodes.IRETURN)); }
			case Type.FLOAT -> { code.add(new InsnNode(Opcodes.FCONST_0)); code.add(new InsnNode(Opcodes.FRETURN)); }
			case Type.LONG -> { code.add(new InsnNode(Opcodes.LCONST_0)); code.add(new InsnNode(Opcodes.LRETURN)); }
			case Type.DOUBLE -> { code.add(new InsnNode(Opcodes.DCONST_0)); code.add(new InsnNode(Opcodes.DRETURN)); }
			default -> {
				String d = r.getDescriptor();
				if (d.equals("Lcom/watabou/utils/PointF;") || d.equals("Lcom/watabou/noosa/particles/Emitter;")) {
					// Callers use these straight away (effect positions, particle bursts).
					code.add(new VarInsnNode(Opcodes.ALOAD, 0));
					code.add(new LdcInsnNode(d.contains("PointF") ? "point" : "emitter"));
					code.add(new LdcInsnNode(m.name));
					code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK_OWNER, "spriteObject", "(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/String;)Ljava/lang/Object;", false));
					code.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, r.getInternalName()));
				} else {
					code.add(new InsnNode(Opcodes.ACONST_NULL));
				}
				code.add(new InsnNode(Opcodes.ARETURN));
			}
		}
		m.instructions = code;
		m.tryCatchBlocks = new ArrayList<>();
		m.localVariables = null;
		m.visibleLocalVariableAnnotations = null;
		m.invisibleLocalVariableAnnotations = null;
		m.maxStack = Math.max(4, stack);
		// maxLocals stays: arguments still occupy their slots.
	}

	/** Adds a call that tells the stage what this method would have shown, if it is worth telling. Returns the stack it needs. */
	private static int report(MethodNode m, Type[] args, Set<String> base, InsnList code) {
		if (m.name.equals("showStatus") || m.name.equals("showStatusWithIcon")) {
			boolean icon = args.length == 4;
			code.add(new VarInsnNode(Opcodes.ALOAD, 0));
			code.add(new VarInsnNode(Opcodes.ILOAD, 1));
			code.add(new VarInsnNode(Opcodes.ALOAD, 2));
			if (icon) code.add(new VarInsnNode(Opcodes.ILOAD, 3)); else code.add(new InsnNode(Opcodes.ICONST_M1));
			code.add(new VarInsnNode(Opcodes.ALOAD, icon ? 4 : 3));
			code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK_OWNER, "status", "(Ljava/lang/Object;ILjava/lang/String;I[Ljava/lang/Object;)V", false));
			return 5;
		}
		if (m.name.equals("bloodBurstA") && args.length == 2) {
			code.add(new VarInsnNode(Opcodes.ALOAD, 0));
			code.add(new VarInsnNode(Opcodes.ALOAD, 1));
			code.add(new VarInsnNode(Opcodes.ILOAD, 2));
			code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK_OWNER, "blood", "(Ljava/lang/Object;Lcom/watabou/utils/PointF;I)V", false));
			return 3;
		}
		if (m.name.equals("reset") && args.length == 4 && args[2].getInternalName().endsWith("/items/Item")) {
			for (int i = 0; i < 3; i++) {
				if (args[i].getSort() == Type.INT) {
					code.add(new VarInsnNode(Opcodes.ILOAD, i + 1));
					code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false));
				} else {
					code.add(new VarInsnNode(Opcodes.ALOAD, i + 1));
				}
			}
			code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK_OWNER, "thrown", "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V", false));
			return 3;
		}
		if ((m.access & Opcodes.ACC_PUBLIC) == 0 || (m.access & Opcodes.ACC_SYNTHETIC) != 0 || base.contains(m.name)
				|| Type.getReturnType(m.desc) != Type.VOID_TYPE) return 0;
		int count = 0;
		for (Type t : args) {
			if (t.getSort() == Type.INT || t.getSort() == Type.BOOLEAN || t.getSort() == Type.FLOAT) count++;
			else if (!t.getDescriptor().equals(CALLBACK)) return 0;
		}
		code.add(new VarInsnNode(Opcodes.ALOAD, 0));
		code.add(new LdcInsnNode(m.name));
		code.add(new IntInsnNode(Opcodes.BIPUSH, count));
		code.add(new IntInsnNode(Opcodes.NEWARRAY, Opcodes.T_INT));
		for (int i = 0, slot = 1, at = 0; i < args.length; slot += args[i].getSize(), i++) {
			if (args[i].getDescriptor().equals(CALLBACK)) continue;
			code.add(new InsnNode(Opcodes.DUP));
			code.add(new IntInsnNode(Opcodes.BIPUSH, at++));
			if (args[i].getSort() == Type.FLOAT) {
				code.add(new VarInsnNode(Opcodes.FLOAD, slot));
				code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Float", "floatToRawIntBits", "(F)I", false));
			} else {
				code.add(new VarInsnNode(Opcodes.ILOAD, slot));
			}
			code.add(new InsnNode(Opcodes.IASTORE));
		}
		code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK_OWNER, "pose", "(Ljava/lang/Object;Ljava/lang/String;[I)V", false));
		return 6;
	}
}

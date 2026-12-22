package spdcoop.loader;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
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
 * come back as harmless objects. The stage creates the objects without running their
 * constructors. A game window never gets this patch: it only runs with {@code --headless}.
 */
final class HeadlessSprites extends GamePatch {
	static final String PACKAGE = "com/shatteredpixel/shatteredpixeldungeon/sprites/";
	static final String BASE = PACKAGE + "CharSprite";
	/** Effect sprites that rules wait on through a callback (a thrown dart, for example). */
	static final java.util.Set<String> EXTRA = java.util.Set.of(PACKAGE + "MissileSprite");
	static final String CALLBACK = "Lcom/watabou/utils/Callback;";
	/** Called instead of attack, zap and operate: (sprite, action name, target cell, callback or null). */
	static final String HOOK_OWNER = "spdcoop/server/headless/Stage";
	static final String HOOK_DESC = "(Ljava/lang/Object;Ljava/lang/String;I" + CALLBACK + ")V";

	@Override
	public void process(FabricLauncher launcher, Function<String, ClassNode> classSource, Consumer<ClassNode> classEmitter) {
		if (SpdGameProvider.entrypoint == null) return; // a window: never
		Map<String, ClassNode> nodes = new HashMap<>();
		for (String name : spriteClassNames()) {
			ClassNode node = classSource.apply(name.replace('/', '.'));
			if (node != null) nodes.put(node.name, node);
		}
		for (ClassNode node : nodes.values()) {
			if (!node.name.equals(BASE) && !EXTRA.contains(node.name) && !extendsBase(node, nodes, classSource)) continue;
			for (MethodNode m : node.methods) stub(m);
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

	static void stub(MethodNode m) {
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
					code.add(new LdcInsnNode(d.contains("PointF") ? "point" : "emitter"));
					code.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK_OWNER, "spriteObject", "(Ljava/lang/String;)Ljava/lang/Object;", false));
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
		m.maxStack = 4;
		// maxLocals stays: arguments still occupy their slots.
	}
}

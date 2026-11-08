import java.nio.file.*;
import java.util.*;
import java.util.jar.JarFile;
import org.objectweb.asm.*;
import org.objectweb.asm.tree.*;

/** Offline control-flow check of the packaged render dispatch, not a live GPU/game test. */
public final class VerifyRitualRendering {
    private static final String CLIENT = "net/guzhenren/shengxian/client/";
    public static void main(String[] args) throws Exception {
        var path = Path.of(args[0]);
        var dispatch = read(path, "ClientAscensionEffects");
        var render = dispatch.methods.stream().filter(m -> m.name.equals("renderWorld")).findFirst().orElseThrow();
        for (boolean cinematic : new boolean[]{false, true}) {
            if (!reachesAura(render, cinematic)) {
                throw new AssertionError("Phase aura is unreachable with cinematic=" + cinematic);
            }
        }
        for (var instruction : render.instructions) {
            if (instruction instanceof MethodInsnNode call
                    && call.owner.equals(CLIENT + "VeilAscensionCloudRenderer")
                    && Set.of("beginFrame", "endFrame", "render", "renderTempest").contains(call.name)) {
                throw new AssertionError("Near-body layer must not own the grand renderer's depth/volume frame");
            }
        }
        var grand = read(path, "GrandRitualRenderer");
        boolean vision = grand.methods.stream().flatMap(m -> Arrays.stream(m.instructions.toArray()))
                .anyMatch(i -> i instanceof MethodInsnNode call
                        && call.owner.equals(CLIENT + "VeilApertureVisionRenderer") && call.name.equals("render"));
        if (!vision) throw new AssertionError("Confirmed aperture vision dispatch missing");
        var preview = read(path, "RitualPreview");
        for (var method : preview.methods) for (var instruction : method.instructions) {
            if (instruction instanceof MethodInsnNode call
                    && (call.owner.contains("/shengxian/server/") || call.owner.contains("PacketDistributor")
                        || call.owner.endsWith("/SessionStore") || call.owner.endsWith("/Connection")
                        || (call.owner.equals(CLIENT + "ClientAscensionEffects") && !call.name.equals("has")))) {
                throw new AssertionError("Local preview must not mutate authoritative streams or send game actions");
            }
        }
        System.out.println("PASS ritual dispatch: cinematic on/off reach phase aura; one depth/volume owner; aperture vision retained; preview is local");
    }
    private static ClassNode read(Path path, String name) throws Exception {
        byte[] bytes;
        String entry = CLIENT + name + ".class";
        if (Files.isDirectory(path)) bytes = Files.readAllBytes(path.resolve(entry));
        else try (var jar = new JarFile(path.toFile()); var in = jar.getInputStream(jar.getJarEntry(entry))) {
            bytes = in.readAllBytes();
        }
        var node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        return node;
    }
    private static boolean reachesAura(MethodNode method, boolean cinematic) {
        var code = method.instructions;
        var pending = new ArrayDeque<Integer>();
        var seen = new HashSet<Integer>();
        pending.add(0);
        while (!pending.isEmpty()) {
            int index = pending.remove();
            if (index < 0 || index >= code.size() || !seen.add(index)) continue;
            var instruction = code.get(index);
            int op = instruction.getOpcode();
            if (instruction instanceof MethodInsnNode call
                    && call.owner.equals(CLIENT + "VeilSanqiAuraRenderer") && call.name.equals("render")) return true;
            if (op == Opcodes.RETURN || op == Opcodes.ATHROW) continue;
            if (instruction instanceof JumpInsnNode jump) {
                int target = code.indexOf(jump.label);
                if (op == Opcodes.GOTO) { pending.add(target); continue; }
                var previous = instruction.getPrevious();
                while (previous != null && previous.getOpcode() < 0) previous = previous.getPrevious();
                if (previous instanceof MethodInsnNode call && call.owner.endsWith("/ShengxianVisualConfig")
                        && call.name.equals("cinematic") && (op == Opcodes.IFEQ || op == Opcodes.IFNE)) {
                    pending.add((op == Opcodes.IFNE) == cinematic ? target : index + 1);
                    continue;
                }
                pending.add(target);
            }
            pending.add(index + 1);
        }
        return false;
    }
}

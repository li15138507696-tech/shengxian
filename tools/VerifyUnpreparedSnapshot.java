import io.netty.buffer.Unpooled;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.guzhenren.shengxian.network.AscensionSnapshotPayload;

/** Exercises pre-session UI state and the real packet codec without starting a game. */
public final class VerifyUnpreparedSnapshot {
    public static void main(String[] args) {
        int checked = 0;
        for (boolean ready : new boolean[]{false, true}) {
            for (String name : new String[]{"", "月光蛊"}) {
                var snapshot = AscensionSnapshotPayload.beforePreparation(ready, "服务器门禁结果", name);
                if (snapshot.exists() || snapshot.phase() != -1 || snapshot.broken()
                        || snapshot.areaMu() != 0 || snapshot.essence() != 0) {
                    throw new AssertionError("Binding must not create a session or an aperture");
                }
                if (snapshot.routeAvailable() != ready || snapshot.vitalGuBound() != !name.isBlank()
                        || !snapshot.vitalGuName().equals(name)) {
                    throw new AssertionError("Pre-session readiness and binding were lost");
                }
                var raw = Unpooled.buffer();
                try {
                    var buffer = new RegistryFriendlyByteBuf(raw, RegistryAccess.EMPTY);
                    AscensionSnapshotPayload.CODEC.encode(buffer, snapshot);
                    var decoded = AscensionSnapshotPayload.CODEC.decode(buffer);
                    if (!snapshot.equals(decoded) || raw.isReadable()) {
                        throw new AssertionError("Pre-session binding did not survive the wire codec");
                    }
                } finally {
                    raw.release();
                }
                checked++;
            }
        }
        var initial = AscensionSnapshotPayload.empty();
        if (initial.routeAvailable() || initial.exists() || initial.vitalGuBound()) {
            throw new AssertionError("No server response must remain unavailable and unbound");
        }
        System.out.println("PASS pre-session binding/readiness and packet roundtrip: " + checked + " cases plus initial state");
    }
}

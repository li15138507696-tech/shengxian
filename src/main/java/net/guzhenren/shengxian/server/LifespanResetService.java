package net.guzhenren.shengxian.server;

import net.guzhenren.shengxian.ShengxianConfig;
import net.guzhenren.shengxian.compat.GuzhenrenPlayerBridge;
import net.guzhenren.shengxian.core.BenMingGuStore;
import net.guzhenren.shengxian.core.SessionStore;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Voids a persisted ascension attempt once the owner's upstream lifespan reaches zero.
 *
 * <p>Lifespan is the base mod's own field and zero means the character is out of lifespan, so an
 * attempt still attached to it cannot be resumed. Without this rule the record keeps answering
 * "该空窍已有升仙记录" and that player can never start the route again — the failure state becomes
 * permanent. The rule only deletes the record and clears the client intent; it grants nothing.</p>
 *
 * <p>Reads are throttled to once per second per player because the upstream snapshot copies a
 * record on every inspect.</p>
 */
public final class LifespanResetService {
    private static final Logger LOGGER = LoggerFactory.getLogger("shengxian");
    private static final int DEFAULT_CHECK_INTERVAL_TICKS = 20;
    private static final GuzhenrenPlayerBridge UPSTREAM = new GuzhenrenPlayerBridge();
    private static final Map<UUID, Integer> TICKS = new HashMap<>();

    private LifespanResetService() {}

    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        int seen = TICKS.merge(player.getUUID(), 1, Integer::sum);
        if (seen % interval() != 0) return;
        check(player);
    }

    /** Operator-tunable, clamped so a bad config cannot turn this into a per-tick scan. */
    private static int interval() {
        try {
            return Math.max(1, ShengxianConfig.lifespanCheckIntervalTicks());
        } catch (RuntimeException unavailable) {
            return DEFAULT_CHECK_INTERVAL_TICKS;
        }
    }

    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) check(player);
    }

    /** Drops the throttle counter; the record itself is already gone. */
    public static void forget(UUID owner) { TICKS.remove(owner); }

    public static void clear() { TICKS.clear(); }

    private static void check(ServerPlayer player) {
        if (!ShengxianConfig.clearRecordWhenLifespanExhausted()) return;
        SessionStore store = AscensionServer.store();
        if (store == null) return;
        double lifespan;
        try {
            lifespan = UPSTREAM.inspect(player).upstreamShouyuanRaw();
        } catch (RuntimeException unavailable) {
            // Upstream absent or the field moved: never delete a record on an unreadable value.
            return;
        }
        if (Double.isNaN(lifespan) || lifespan > 0.0) return;
        boolean hadRecord;
        boolean hadBinding;
        try {
            hadRecord = store.discardPrimary(player.getUUID());
            // Prepare took the real Gu into escrow, so the record alone is not what blocks a retry.
            BenMingGuStore custody = AscensionServer.benming();
            hadBinding = custody != null && custody.release(player.getUUID());
        } catch (IOException failed) {
            LOGGER.warn("Could not void the ascension record for {} after lifespan exhausted",
                    player.getGameProfile().getName(), failed);
            return;
        }
        if (!hadRecord && !hadBinding) return;
        AscensionControlService.clear(player.getUUID());
        LOGGER.info("Voided the ascension record for {}: upstream lifespan reached {} (record={}, custody={})",
                player.getGameProfile().getName(), lifespan, hadRecord, hadBinding);
        player.sendSystemMessage(Component.literal(
                "寿元已尽，升仙尝试作废，已清除升仙记录；托管的本命蛊随本次尝试一并作废。"));
    }
}

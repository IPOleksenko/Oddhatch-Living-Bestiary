package com.ipoleksenko.oddhatch.core.tamed;

import com.ipoleksenko.oddhatch.platform.PlatformServices;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Unified, jitter-free boss riding input &amp; velocity smoothing helper shared by
 * Ender Dragon, Wither, Warden, and Guardian / Elder Guardian.
 * <p>
 * Controls: {@code WASD} (relative to camera), {@code Space} (ascend), {@code C} (descend / burrow),
 * {@code Ctrl} (speed boost), {@code Shift} (dismount).
 */
public final class BossRideInput {
    public record InputState(
        float forward, float strafe, boolean ascend, boolean descend, boolean sprint, float yaw, float pitch
    ) {
        public static final InputState EMPTY = new InputState(0.0f, 0.0f, false, false, false, 0.0f, 0.0f);
    }

    private static final Map<UUID, InputState> SERVER_INPUTS = new ConcurrentHashMap<>();
    private static volatile boolean FORCED_DESCEND = false;

    private BossRideInput() {
    }

    public static void setForcedDescend(boolean descend) {
        FORCED_DESCEND = descend;
    }

    public static void updateServerInput(UUID playerUuid, InputState state) {
        if (playerUuid != null && state != null) {
            SERVER_INPUTS.put(playerUuid, state);
        }
    }

    public static void clearServerInput(UUID playerUuid) {
        if (playerUuid != null) {
            SERVER_INPUTS.remove(playerUuid);
        }
    }

    public static InputState readForRider(Player rider, int entityId, boolean sendFromClient) {
        if (rider.level().isClientSide()) {
            InputState st = com.ipoleksenko.oddhatch.compat.VersionCompat.sampleLocalBossRideInput();
            if (FORCED_DESCEND && !st.descend()) {
                st = new InputState(st.forward(), st.strafe(), st.ascend(), true, st.sprint(), st.yaw(), st.pitch());
            }
            if (sendFromClient) {
                PlatformServices.sendBossRideInput(entityId, st);
            }
            return st;
        }
        InputState cached = SERVER_INPUTS.get(rider.getUUID());
        if (cached != null) {
            return cached;
        }
        return new InputState(rider.zza, rider.xxa, rider.isJumping(), false, rider.isSprinting(), rider.getYRot(), rider.getXRot());
    }

    public static Vec3 computeTargetVelocity(InputState st, double horizSpeed, double vertSpeed, double boostMult) {
        double mult = st.sprint() ? boostMult : 1.0;
        double rad = Math.toRadians(st.yaw());
        double fx = -Math.sin(rad);
        double fz = Math.cos(rad);
        double rx = Math.cos(rad);
        double rz = Math.sin(rad);

        double fwd = st.forward();
        double str = st.strafe() * 0.78;
        double vx = (fx * fwd + rx * str) * horizSpeed * mult;
        double vz = (fz * fwd + rz * str) * horizSpeed * mult;

        double vy;
        if (st.ascend() && !st.descend()) {
            vy = vertSpeed * mult;
        } else if (st.descend() && !st.ascend()) {
            vy = -vertSpeed * mult;
        } else if (Math.abs(fwd) > 0.05) {
            vy = Math.sin(Math.toRadians(-st.pitch())) * fwd * vertSpeed * 0.85 * mult;
        } else {
            vy = 0.0;
        }
        return new Vec3(vx, vy, vz);
    }

    public static Vec3 smoothVelocity(Vec3 current, Vec3 target, double alpha) {
        double vx = Mth.lerp(alpha, current.x, target.x);
        double vy = Mth.lerp(alpha, current.y, target.y);
        double vz = Mth.lerp(alpha, current.z, target.z);
        return new Vec3(
            Math.abs(vx) < 0.002 ? 0.0 : vx,
            Math.abs(vy) < 0.002 ? 0.0 : vy,
            Math.abs(vz) < 0.002 ? 0.0 : vz
        );
    }

    public static float turnYawSmooth(float current, float target, float maxDegPerTick) {
        float diff = Mth.wrapDegrees(target - current);
        float step = Math.clamp(diff, -maxDegPerTick, maxDegPerTick);
        return Mth.wrapDegrees(current + step);
    }
}

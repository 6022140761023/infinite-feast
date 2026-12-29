package local.feast;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Scoreboard;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.registries.ForgeRegistries;

public final class AntiScareServer {
    private static final String FTF_CRASH_OBJECTIVE = "ftf.crash";
    private static final int[] SAFE_Y_OFFSETS = {0, 1, -1, 2};

    private AntiScareServer() {}

    public static boolean canToggle(ServerPlayer player) {
        return player != null && FeastConfig.enableAntiScare()
            && (Rules.hasClarity(DivinityData.flags(player)) || FeastConfig.antiScareWorksWithoutDish());
    }

    public static boolean isActive(ServerPlayer player) {
        return canToggle(player) && DivinityData.antiScareEnabled(player);
    }

    public static void tickPlayer(ServerPlayer player, long now) {
        if (!isActive(player)) return;

        // Zero From The Fog's crash counter only for this protected player.
        if (FeastConfig.defuseFromTheFogCrash()) {
            Scoreboard sb = player.serverLevel().getScoreboard();
            Objective obj = sb.getObjective(FTF_CRASH_OBJECTIVE);
            if (obj != null && sb.hasPlayerScore(player.getScoreboardName(), obj)) {
                Score score = sb.getOrCreatePlayerScore(player.getScoreboardName(), obj);
                if (score.getScore() >= 1) {
                    score.setScore(0);
                }
            }
        }

        if (Math.floorMod(now, 2L) == 0L) {
            if (FeastConfig.clearVisionDebuffs()) {
                player.removeEffect(MobEffects.BLINDNESS);
                player.removeEffect(MobEffects.DARKNESS);
                player.removeEffect(MobEffects.CONFUSION);
            }
            if (FeastConfig.enableGenericAntiScareHeuristics()) {
                for (MobEffectInstance inst : List.copyOf(player.getActiveEffects())) {
                    ResourceLocation effId = ForgeRegistries.MOB_EFFECTS.getKey(inst.getEffect());
                    if (ScareRules.isScareMobEffect(effId, true)) {
                        player.removeEffect(inst.getEffect());
                    }
                }
            }
        }

        if (FeastConfig.restoreSanityInClarity() && Math.floorMod(now, 10L) == 0L) {
            SanityCompat.restoreFullSanity(player);
        }

        if (FeastConfig.enableAmbushRepel()) {
            boolean allowRepel = DivinityData.repelEnabled(player);
            double triggerRange = FeastConfig.ambushRepelTriggerRange();
            double triggerRangeSq = triggerRange * triggerRange;
            double targetDist = Math.max(triggerRange + 1.0, FeastConfig.ambushRepelTargetDistance());
            double horrorTrigger = FeastConfig.enableGenericAntiScareHeuristics() ? Math.max(triggerRange, 7.5) : triggerRange;
            double horrorTriggerSq = horrorTrigger * horrorTrigger;
            double horrorTarget = FeastConfig.enableGenericAntiScareHeuristics() ? Math.max(targetDist, 14.0) : targetDist;
            AABB box = player.getBoundingBox().inflate(horrorTrigger);

            for (LivingEntity mob : player.serverLevel().getEntitiesOfClass(LivingEntity.class, box)) {
                if (mob == player || !mob.isAlive() || isAlwaysProtected(mob) || mob.isAlliedTo(player)) {
                    continue;
                }
                ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
                if (isProtectedNamespace(id)) {
                    continue;
                }
                boolean dummy = isJumpscareDummy(id);
                if (!dummy && !allowRepel) {
                    continue;
                }
                boolean horror = isHorrorEntity(id);
                double effRangeSq = (horror || dummy) ? horrorTriggerSq : triggerRangeSq;
                if (mob.distanceToSqr(player) > effRangeSq) {
                    continue;
                }
                if (dummy) {
                    mob.discard();
                    continue;
                }
                boolean hostile = InfinityGear.isHostileEntityFor(player, mob);
                boolean shouldRepel = horror
                    || (FeastConfig.repelAllCloseHostiles() && hostile)
                    || (hostile && mob.tickCount <= 15);
                if (shouldRepel) {
                    repelEntity(player, mob, horror ? horrorTarget : targetDist, true);
                }
            }
        }
    }

    public static void onEntityJoinLevel(EntityJoinLevelEvent e) {
        if (e.getLevel().isClientSide() || !(e.getLevel() instanceof ServerLevel level) || !(e.getEntity() instanceof LivingEntity mob)) {
            return;
        }
        if (!FeastConfig.enableAntiScare() || !FeastConfig.enableAmbushRepel()) {
            return;
        }
        if (isAlwaysProtected(mob)) {
            return;
        }
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
        if (isProtectedNamespace(id)) {
            return;
        }
        boolean dummy = isJumpscareDummy(id);
        boolean horror = isHorrorEntity(id);
        if (!dummy && !horror) {
            return;
        }

        double triggerRange = FeastConfig.ambushRepelTriggerRange();
        double targetDist = Math.max(triggerRange + 1.0, FeastConfig.ambushRepelTargetDistance());
        double horrorTrigger = FeastConfig.enableGenericAntiScareHeuristics() ? Math.max(triggerRange, 7.5) : triggerRange;
        double horrorTriggerSq = horrorTrigger * horrorTrigger;
        double horrorTarget = FeastConfig.enableGenericAntiScareHeuristics() ? Math.max(targetDist, 14.0) : targetDist;

        for (ServerPlayer player : level.players()) {
            if (!isActive(player) || mob.isAlliedTo(player)) {
                continue;
            }
            if (!dummy && !DivinityData.repelEnabled(player)) {
                continue;
            }
            if (mob.distanceToSqr(player) <= horrorTriggerSq) {
                if (dummy) {
                    e.setCanceled(true);
                } else {
                    repelEntity(player, mob, horrorTarget, false);
                }
                return;
            }
        }
    }

    public static void onContainerOpen(PlayerContainerEvent.Open e) {
        if (e.getEntity() instanceof ServerPlayer player
            && isActive(player)
            && e.getContainer() != null
            && ScareRules.isBlockedScareMenu(e.getContainer().getClass().getName(), FeastConfig.enableGenericAntiScareHeuristics())) {
            player.closeContainer();
        }
    }

    public static boolean isHorrorEntity(ResourceLocation id) {
        return ScareRules.isHorrorEntity(id, FeastConfig.horrorEntityNamespaces(), FeastConfig.enableGenericAntiScareHeuristics());
    }

    private static boolean isJumpscareDummy(ResourceLocation id) {
        return ScareRules.isJumpscareDummy(id, FeastConfig.jumpscareDummyEntityIds(), FeastConfig.enableGenericAntiScareHeuristics());
    }

    private static boolean isAlwaysProtected(LivingEntity entity) {
        return entity instanceof Player
            || entity instanceof AbstractVillager
            || (entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null);
    }

    private static boolean isProtectedNamespace(ResourceLocation id) {
        if (id == null) return false;
        String ns = id.getNamespace();
        return "guardvillagers".equals(ns) || "touhou_little_maid".equals(ns);
    }

    private static void repelEntity(ServerPlayer player, LivingEntity mob, double targetDist, boolean useTeleport) {
        if (mob.isPassenger()) {
            mob.stopRiding();
        }
        double dx = mob.getX() - player.getX();
        double dz = mob.getZ() - player.getZ();
        double lenSq = dx * dx + dz * dz;
        if (lenSq < 1.0E-6) {
            Vec3 look = player.getLookAngle();
            dx = -look.x;
            dz = -look.z;
            lenSq = dx * dx + dz * dz;
        }
        if (lenSq < 1.0E-6) {
            dx = 1.0;
            dz = 0.0;
            lenSq = 1.0;
        }
        double invLen = 1.0 / Math.sqrt(lenSq);
        dx *= invLen;
        dz *= invLen;

        ServerLevel level = player.serverLevel();
        int targetX = Mth.floor(player.getX() + dx * targetDist);
        int targetZ = Mth.floor(player.getZ() + dz * targetDist);
        int baseY = Mth.floor(player.getY());
        BlockPos safePos = findSafePos(level, targetX, baseY, targetZ);

        if (safePos != null) {
            double nx = safePos.getX() + 0.5;
            double ny = safePos.getY();
            double nz = safePos.getZ() + 0.5;
            if (useTeleport) {
                mob.teleportTo(nx, ny, nz);
            } else {
                mob.setPos(nx, ny, nz);
            }
            Vec3 vel = mob.getDeltaMovement();
            double towardDot = vel.x * (-dx) + vel.z * (-dz);
            if (towardDot > 0.0) {
                mob.setDeltaMovement(vel.x + towardDot * dx, vel.y, vel.z + towardDot * dz);
                if (useTeleport) {
                    mob.hurtMarked = true;
                }
            }
        } else {
            Vec3 vel = mob.getDeltaMovement();
            mob.setDeltaMovement(dx * 0.9, Math.max(0.15, vel.y), dz * 0.9);
            mob.hurtMarked = true;
        }
    }

    private static BlockPos findSafePos(ServerLevel level, int x, int baseY, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dy : SAFE_Y_OFFSETS) {
            int y = baseY + dy;
            if (y < level.getMinBuildHeight() || y + 1 >= level.getMaxBuildHeight()) {
                continue;
            }
            pos.set(x, y, z);
            if (!level.isLoaded(pos)) {
                continue;
            }
            BlockPos above = pos.above();
            if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                && level.getBlockState(above).getCollisionShape(level, above).isEmpty()) {
                return pos.immutable();
            }
        }
        return null;
    }
}

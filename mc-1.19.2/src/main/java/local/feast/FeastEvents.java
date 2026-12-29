package local.feast;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerContainerEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = Feast.ID)
public final class FeastEvents {
    private static final long VOID_RESCUE_DEBOUNCE_TICKS = 40L;
    private static final int VOID_DEPTH_MARGIN = 32;

    private FeastEvents() {}

    private static boolean isInGrace(ServerPlayer p, int f, long now, Rules.RuleParams params) {
        long graceEnd = DivinityData.grace(p);
        if (now >= graceEnd) return false;
        long maxGrace = Rules.grace(f, params);
        if (graceEnd - now > maxGrace) {
            DivinityData.setGrace(p, 0L);
            return false;
        }
        return true;
    }

    private static boolean isAdminKill(ServerPlayer p, DamageSource source, float amount) {
        if (source != DamageSource.OUT_OF_WORLD) return false;
        return amount >= 1.0E10f || p.getY() >= p.getLevel().getMinBuildHeight() - VOID_DEPTH_MARGIN;
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onAttack(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || isAdminKill(p, e.getSource(), e.getAmount())) return;
        long now = p.getLevel().getGameTime();
        int f = DivinityData.flags(p);
        if (isInGrace(p, f, now, FeastConfig.toParams())) {
            e.setCanceled(true);
            return;
        }
        Rules.GearBonus gear = InfinityGear.bonus(p);
        if (((Rules.has(f, Rules.DIVINE) && FeastConfig.divineNoFallDamage()) || gear.hasBoots())
            && (e.getSource() == DamageSource.FALL || e.getSource().isFall())) {
            e.setCanceled(true);
            return;
        }
        if (InterdictionField.isBlockingWithInfinityShield(p)) {
            e.setCanceled(true);
            p.getCooldowns().removeCooldown(Feast.INFINITY_SHIELD.get());
            InterdictionField.triggerShieldShockwave(p, e.getSource(), now);
            return;
        }
        if (gear.fullSet() && InfinityGear.isEnvironmentalDamage(e.getSource())) {
            e.setCanceled(true);
            return;
        }
        // Trigger chestplate astral reflect at HIGHEST so AvaritiaNeo 4/4 onLivingAttack cancel at NORMAL cannot swallow it.
        if (e.getAmount() > 0f && gear.hasChestplate()) {
            InfinityGear.onChestplateHurt(p, gear, e.getSource());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onHurt(LivingHurtEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || isAdminKill(p, e.getSource(), e.getAmount())) return;
        long now = p.getLevel().getGameTime();
        int f = DivinityData.flags(p);
        Rules.RuleParams params = FeastConfig.toParams();
        if (isInGrace(p, f, now, params)) {
            e.setCanceled(true);
            return;
        }
        float amount = e.getAmount();
        if (amount <= 0f) return;

        if (f != 0 && FeastConfig.preserveArmorOnFullShieldBlock()) {
            Rules.GearBonus gear = InfinityGear.bonus(p);
            float max = p.getMaxHealth();
            float cap = Rules.capacity(f, max, params, gear);
            float curShield = Math.min(DivinityData.shield(p), cap);
            if (curShield > 0f || Rules.has(f, Rules.LIMIT)) {
                float spent = Rules.has(f, Rules.LIMIT) ? DivinityData.spent(p, now) : 0f;
                Rules.Result r = Rules.resolve(f, max, curShield, spent, amount, params, gear);
                if (r.loss() <= 0f) {
                    DivinityData.setShield(p, r.shield());
                    DivinityData.setLastHit(p, now);
                    byte evt = ClientDivinityState.EVENT_SILENT;
                    if (r.blocked() > 0f) {
                        evt = r.shield() <= 0f
                            ? ClientDivinityState.EVENT_SHIELD_BREAK
                            : ClientDivinityState.EVENT_SHIELD_HIT;
                        FeastNetwork.sync(p, evt);
                    }
                    e.setCanceled(true);
                }
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDamage(LivingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || isAdminKill(p, e.getSource(), e.getAmount())) return;
        int f = DivinityData.flags(p);
        if (f == 0) return;
        long now = p.getLevel().getGameTime();
        Rules.RuleParams params = FeastConfig.toParams();
        if (isInGrace(p, f, now, params)) {
            e.setCanceled(true);
            return;
        }
        float amount = e.getAmount();
        if (amount <= 0f) return;

        DivinityData.setLastHit(p, now);
        Rules.GearBonus gear = InfinityGear.bonus(p);
        float max = p.getMaxHealth();
        float cap = Rules.capacity(f, max, params, gear);
        float curShield = Math.min(DivinityData.shield(p), cap);
        float spent = Rules.has(f, Rules.LIMIT) ? DivinityData.spent(p, now) : 0f;

        Rules.Result r = Rules.resolve(f, max, curShield, spent, amount, params, gear);
        DivinityData.setShield(p, r.shield());
        if (r.loss() > 0f && Rules.has(f, Rules.LIMIT)) {
            DivinityData.record(p, now, r.loss());
        }

        byte evt = ClientDivinityState.EVENT_SILENT;
        if (r.blocked() > 0f) {
            evt = r.shield() <= 0f
                ? ClientDivinityState.EVENT_SHIELD_BREAK
                : ClientDivinityState.EVENT_SHIELD_HIT;
        }

        if (r.loss() <= 0f) {
            e.setCanceled(true);
        } else {
            e.setAmount(r.loss());
        }

        if (evt != ClientDivinityState.EVENT_SILENT || r.loss() > 0f) {
            FeastNetwork.sync(p, evt);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || isAdminKill(p, e.getSource(), 0f)) return;
        int f = DivinityData.flags(p);
        if (!Rules.has(f, Rules.RETURN)) return;

        ServerLevel level = p.getLevel();
        long now = level.getGameTime();
        Rules.RuleParams params = FeastConfig.toParams();
        Rules.GearBonus gear = InfinityGear.bonus(p);

        if (!isInGrace(p, f, now, params)) {
            long ready = DivinityData.ready(p);
            long maxCd = Rules.cooldown(f, params, Rules.GearBonus.NONE);
            if (ready - now > maxCd) {
                ready = now;
                DivinityData.setReady(p, now);
            }
            if (!Rules.canReturn(f, now, ready)) return;
            DivinityData.setReady(p, now + Rules.cooldown(f, params, gear));
            DivinityData.setGrace(p, now + Rules.grace(f, params));
            DivinityData.setShield(p, Rules.capacity(f, p.getMaxHealth(), params, gear));
            p.clearFire();
            p.fallDistance = 0f;
            p.setAirSupply(p.getMaxAirSupply());

            if (Rules.has(f, Rules.DIVINE)) {
                if (FeastConfig.enableCleanse()) {
                    cleanseHarmfulEffects(p);
                }
                if (FeastConfig.enableReviveSlowness()) {
                    int slowTicks = FeastConfig.reviveSlowTicks();
                    double radius = FeastConfig.reviveSlowRadius();
                    if (slowTicks > 0 && radius > 0.0) {
                        double radiusSq = radius * radius;
                        for (LivingEntity mob : level.getEntitiesOfClass(
                            LivingEntity.class,
                            p.getBoundingBox().inflate(radius),
                            m -> InfinityGear.isHostileEntityFor(p, m) && m.distanceToSqr(p) <= radiusSq
                        )) {
                            mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 9));
                        }
                    }
                }
            }

            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, p.getX(), p.getY() + 1.0, p.getZ(), 30, 0.5, 0.8, 0.5, 0.15);
            level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 16, 0.4, 0.7, 0.4, 0.08);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
            p.displayClientMessage(Component.translatable("feast.return"), false);
            FeastNetwork.sync(p, ClientDivinityState.EVENT_REVIVE);

            if (FeastConfig.enableVoidRescue() && Rules.has(f, Rules.DIVINE) && p.getY() < level.getMinBuildHeight() - VOID_DEPTH_MARGIN) {
                rescueFromVoid(p);
            }
        }

        p.setHealth(p.getMaxHealth());
        applyVanillaAbsorption(p, Rules.has(f, Rules.DIVINE));
        DivinityData.saveHealth(p);
        e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onContainerOpen(PlayerContainerEvent.Open e) {
        AntiScareServer.onContainerOpen(e);
    }

    @SubscribeEvent
    public static void onShieldBlock(ShieldBlockEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && InfinityGear.isInfinityShield(p.getUseItem())) {
            e.setShieldTakesDamage(false);
            p.getCooldowns().removeCooldown(Feast.INFINITY_SHIELD.get());
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            InfinityGear.onSwordAttack(p, e.getTarget());
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onLivingAttackForPierce(LivingAttackEvent e) {
        if (!e.isCanceled()) {
            CapPierce.onLivingAttack(e);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttackEntityForPierce(AttackEntityEvent e) {
        if (!e.isCanceled() && e.getEntity() instanceof ServerPlayer p) {
            CapPierce.onAttackEntity(p, e.getTarget());
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) {
            CapPierce.flushPending(e.getServer());
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent e) {
        CapPierce.clearPending();
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem e) {
        if (e.getEntity() instanceof ServerPlayer p && InfinityGear.onSwordRightClick(p, e.getHand(), e.getItemStack())) {
            e.setCanceled(true);
            e.setCancellationResult(InteractionResult.SUCCESS);
        }
    }

    @SubscribeEvent
    public static void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        FeastNetwork.forget(p.getUUID());
        DivinityData.upgradeLegacyFlags(p);
        int f = DivinityData.flags(p);
        DivinityData.applyHealth(p, f);
        DivinityData.restoreSavedHealth(p);
        Rules.GearBonus gear = InfinityGear.bonus(p);
        InfinityGear.applyArmorAttributes(p, gear);
        applyDivineMobilityBuffs(p, f, gear);
        FeastNetwork.sync(p, ClientDivinityState.EVENT_SILENT);
    }

    @SubscribeEvent
    public static void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        DivinityData.saveHealth(p);
        DivinityData.saveWindow(p);
        DivinityData.evict(p.getUUID());
        InfinityGear.evict(p.getUUID());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        int f = DivinityData.flags(p);
        DivinityData.applyHealth(p, f);
        if (!e.isEndConquered() && Rules.has(f, Rules.LIFE)) {
            p.setHealth(p.getMaxHealth());
        } else if (Rules.has(f, Rules.LIFE)) {
            DivinityData.restoreSavedHealth(p);
        }
        Rules.GearBonus gear = InfinityGear.bonus(p);
        InfinityGear.applyArmorAttributes(p, gear);
        applyDivineMobilityBuffs(p, f, gear);
        FeastNetwork.sync(p, ClientDivinityState.EVENT_SILENT);
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        int f = DivinityData.flags(p);
        DivinityData.applyHealth(p, f);
        Rules.GearBonus gear = InfinityGear.bonus(p);
        InfinityGear.applyArmorAttributes(p, gear);
        applyDivineMobilityBuffs(p, f, gear);
        FeastNetwork.sync(p, ClientDivinityState.EVENT_SILENT);
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent e) {
        AntiScareServer.onEntityJoinLevel(e);
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || !p.isAlive()) return;
        int f = DivinityData.flags(p);
        Rules.GearBonus gear = InfinityGear.bonus(p);
        long now = p.getLevel().getGameTime();
        InfinityGear.tickArmor(p, gear, now);
        AntiScareServer.tickPlayer(p, now);
        InterdictionField.tickPlayer(p, now);
        DivinityData.syncDivineFlight(p, f);
        if (Rules.has(f, Rules.DIVINE) && FeastConfig.divineNoFallDamage() && p.fallDistance > 0f) {
            p.fallDistance = 0f;
        }

        if (f == 0 && gear.armorPieces() == 0 && !gear.hasShield() && !CapPierce.hasAccess(p)) {
            if (now % 20L == 0L) FeastNetwork.checkIdle(p);
            return;
        }

        if (f != 0
            && FeastConfig.enableVoidRescue()
            && Rules.has(f, Rules.DIVINE)
            && p.getY() < p.getLevel().getMinBuildHeight() - VOID_DEPTH_MARGIN
            && !p.isSpectator()) {
            rescueFromVoid(p);
        }

        if (now % 20L != 0L) return;

        DivinityData.applyHealth(p, f);

        Rules.RuleParams params = FeastConfig.toParams();
        float max = p.getMaxHealth();
        float cap = Rules.capacity(f, max, params, gear);
        float stored = DivinityData.shield(p);
        float cur = Math.min(stored, cap);
        if (Float.compare(cur, stored) != 0) {
            DivinityData.setShield(p, cur);
        }

        long regenDelay = Rules.regenDelayTicks(params, gear);
        long lastHit = DivinityData.lastHit(p);
        if (now < lastHit) {
            lastHit = now - regenDelay;
            DivinityData.setLastHit(p, lastHit);
        }

        byte evt = ClientDivinityState.EVENT_SILENT;
        if (cap > 0f && cur < cap && now - lastHit >= regenDelay) {
            float next = Math.min(cap, cur + Rules.regenAmount(cap, params, gear, InterdictionField.isBlockingWithInfinityShield(p)));
            DivinityData.setShield(p, next);
            if (next >= cap) {
                evt = ClientDivinityState.EVENT_SHIELD_FULL;
            }
        }

        if (Rules.has(f, Rules.DIVINE)) {
            applyDivineMobilityBuffs(p, f, gear);
            float heal = Rules.divineHealAmount(max, params);
            if (heal > 0f && p.getHealth() < max) {
                p.heal(heal);
            }
            if (FeastConfig.divineAutoRefreshAbsorption() && now - lastHit >= regenDelay) {
                applyVanillaAbsorption(p, true);
            }
            if (FeastConfig.enableCleanse()) {
                cleanseHarmfulEffects(p);
            }
        } else {
            DivinityData.applyDivineStepHeight(p, f, gear);
        }

        DivinityData.saveHealth(p);
        FeastNetwork.sync(p, evt);
    }

    public static void applyVanillaAbsorption(ServerPlayer p, boolean divine) {
        if (p == null || !FeastConfig.enableVanillaAbsorption()) return;
        int amp = divine ? FeastConfig.absorptionAmplifierDivine() : FeastConfig.absorptionAmplifierBase();
        int dur = FeastConfig.absorptionDurationTicks();
        if (amp < 0 || dur <= 0) return;

        MobEffectInstance existing = p.getEffect(MobEffects.ABSORPTION);
        if (existing != null && existing.getAmplifier() > amp) {
            return;
        }
        float targetAbs = (amp + 1) * 4.0f;
        if (existing != null
            && existing.getAmplifier() == amp
            && existing.getDuration() >= dur / 2
            && p.getAbsorptionAmount() >= targetAbs - 0.01f) {
            return;
        }
        float prevAbs = Math.max(0f, p.getAbsorptionAmount());
        if (existing != null) {
            p.removeEffect(MobEffects.ABSORPTION);
        }
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, dur, amp, false, false, true));
        p.setAbsorptionAmount(Math.max(prevAbs, targetAbs));
    }

    public static void applyDivineMobilityBuffs(ServerPlayer p, int f, Rules.GearBonus gear) {
        if (p == null) return;
        DivinityData.syncDivineFlight(p, f);
        DivinityData.applyDivineStepHeight(p, f, gear);
        if (!Rules.has(f, Rules.DIVINE)) return;

        if (FeastConfig.enableDivineNightVision()) {
            refreshBuff(p, MobEffects.NIGHT_VISION, 400, 0);
        }
        int speedAmp = FeastConfig.divineSpeedAmplifier();
        if (speedAmp >= 0) {
            refreshBuff(p, MobEffects.MOVEMENT_SPEED, 400, speedAmp);
        }
        int jumpAmp = FeastConfig.divineJumpAmplifier();
        if (jumpAmp >= 0) {
            refreshBuff(p, MobEffects.JUMP, 400, jumpAmp);
        }
    }

    private static void refreshBuff(ServerPlayer p, net.minecraft.world.effect.MobEffect effect, int duration, int amplifier) {
        MobEffectInstance existing = p.getEffect(effect);
        if (existing != null && (existing.getAmplifier() > amplifier
            || (existing.getAmplifier() == amplifier && existing.getDuration() >= 260))) {
            return;
        }
        p.addEffect(new MobEffectInstance(effect, duration, amplifier, true, false, true));
    }

    public static void cleanseHarmfulEffects(ServerPlayer p) {
        for (MobEffectInstance effect : List.copyOf(p.getActiveEffects())) {
            if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL) {
                ResourceLocation key = ForgeRegistries.MOB_EFFECTS.getKey(effect.getEffect());
                if (key == null || !FeastConfig.isCleanseBlacklisted(key.toString())) {
                    p.removeEffect(effect.getEffect());
                }
            }
        }
    }

    public static void rescueFromVoid(ServerPlayer p) {
        long now = p.getLevel().getGameTime();
        if (!DivinityData.canVoidRescue(p.getUUID(), now, VOID_RESCUE_DEBOUNCE_TICKS)) return;
        DivinityData.markVoidRescue(p.getUUID(), now);

        MinecraftServer server = p.getLevel().getServer();
        ServerLevel targetLevel = server.getLevel(p.getRespawnDimension());
        BlockPos respawnPos = p.getRespawnPosition();
        Optional<Vec3> safePos = Optional.empty();
        if (targetLevel != null && respawnPos != null) {
            safePos = Player.findRespawnPositionAndUseSpawnBlock(
                targetLevel, respawnPos, p.getRespawnAngle(), p.isRespawnForced(), true
            );
        }

        Vec3 dest;
        if (safePos.isPresent() && targetLevel != null) {
            dest = safePos.get();
        } else {
            targetLevel = server.overworld();
            BlockPos spawn = targetLevel.getSharedSpawnPos();
            targetLevel.getChunk(spawn);
            BlockPos pos = targetLevel.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn);
            if (pos.getY() <= targetLevel.getMinBuildHeight()) {
                pos = spawn.atY(Math.max(targetLevel.getMinBuildHeight() + 64, spawn.getY()));
            }
            dest = avoidLava(targetLevel, pos);
        }

        p.stopRiding();
        p.teleportTo(targetLevel, dest.x, dest.y, dest.z, p.getYRot(), p.getXRot());
        p.setDeltaMovement(Vec3.ZERO);
        p.fallDistance = 0f;

        int slowFallTicks = FeastConfig.voidRescueSlowFallingTicks();
        if (slowFallTicks > 0) {
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slowFallTicks, 0));
        }

        p.displayClientMessage(Component.translatable("feast.void_rescue"), true);
        targetLevel.playSound(null, dest.x, dest.y, dest.z, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.0f);
        targetLevel.sendParticles(ParticleTypes.END_ROD, dest.x, dest.y + 1.0, dest.z, 20, 0.4, 0.8, 0.4, 0.08);
        FeastNetwork.sync(p, ClientDivinityState.EVENT_VOID_RESCUE);
    }

    private static Vec3 avoidLava(ServerLevel level, BlockPos base) {
        if (!isLavaHazard(level, base)) {
            return new Vec3(base.getX() + 0.5, base.getY() + 1.0, base.getZ() + 0.5);
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos col = base.offset(dx, 0, dz);
                level.getChunk(col);
                BlockPos candidate = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, col);
                if (candidate.getY() > level.getMinBuildHeight() && !isLavaHazard(level, candidate)) {
                    return new Vec3(candidate.getX() + 0.5, candidate.getY() + 1.0, candidate.getZ() + 0.5);
                }
            }
        }
        return new Vec3(base.getX() + 0.5, base.getY() + 2.0, base.getZ() + 0.5);
    }

    private static boolean isLavaHazard(ServerLevel level, BlockPos pos) {
        return isLavaAt(level, pos) || isLavaAt(level, pos.below());
    }

    private static boolean isLavaAt(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(Blocks.LAVA) || level.getFluidState(pos).is(FluidTags.LAVA);
    }
}

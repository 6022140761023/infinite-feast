package local.feast;

import com.mojang.logging.LogUtils;
import java.lang.ref.WeakReference;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;
import net.minecraftforge.registries.ForgeRegistries;
import org.slf4j.Logger;

public final class CapPierce {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String HEALTH_DATA_SRG = "f_20961_";
    private static final int MAX_PENDING = 2048;

    private static final ThreadLocal<Boolean> IN_CAP_PIERCE = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final Map<UUID, PendingHit> PENDING = new ConcurrentHashMap<>();

    private static volatile boolean healthAccessorResolved;
    private static volatile EntityDataAccessor<Float> healthAccessor;

    private CapPierce() {}

    private static final class PendingHit {
        final ServerLevel level;
        final float hpBefore;
        final float absBefore;

        WeakReference<ServerPlayer> attackerRef;
        UUID attackerId;
        DamageSource source;
        float confirmedTotal;

        WeakReference<ServerPlayer> meleeAttackerRef;
        UUID meleeAttackerId;
        DamageSource meleeSource;
        float pendingMeleeExpected;

        PendingHit(ServerLevel level, float hpBefore, float absBefore) {
            this.level = level;
            this.hpBefore = hpBefore;
            this.absBefore = absBefore;
        }

        float totalIntended() {
            return confirmedTotal + pendingMeleeExpected;
        }

        ServerPlayer resolveAttacker(MinecraftServer server) {
            if (attackerId != null) {
                ServerPlayer p = server != null ? server.getPlayerList().getPlayer(attackerId) : null;
                if (p == null && attackerRef != null) p = attackerRef.get();
                if (p != null) return p;
            }
            if (meleeAttackerId != null) {
                ServerPlayer p = server != null ? server.getPlayerList().getPlayer(meleeAttackerId) : null;
                if (p == null && meleeAttackerRef != null) p = meleeAttackerRef.get();
                return p;
            }
            return null;
        }

        DamageSource resolveSource() {
            return source != null ? source : meleeSource;
        }
    }

    public static boolean isReentering() {
        return Boolean.TRUE.equals(IN_CAP_PIERCE.get());
    }

    public static boolean hasAccess(ServerPlayer player) {
        if (player == null) return false;
        if (FeastConfig.capPierceAllWeaponsWithOrigin() && Rules.has(DivinityData.flags(player), Rules.DIVINE)) {
            return true;
        }
        return InfinityGear.isInfinitySword(player.getMainHandItem())
            || InfinityGear.hasInfinityShield(player);
    }

    public static boolean isActive(ServerPlayer player) {
        return player != null
            && FeastConfig.enableCapPierce()
            && DivinityData.pierceEnabled(player)
            && hasAccess(player);
    }

    public static boolean isDeepOverride() {
        return "DEEP_OVERRIDE".equalsIgnoreCase(FeastConfig.capPierceMode());
    }

    public static boolean isEligibleTarget(ServerPlayer attacker, Entity entity) {
        if (attacker == null || !(entity instanceof LivingEntity target)) return false;
        if (target == attacker || !target.isAlive()) return false;
        if (target instanceof Player || target instanceof AbstractVillager || target instanceof Allay) return false;
        if (target instanceof IronGolem golem && golem.isPlayerCreated()) return false;
        if (target instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null) return false;
        if (target.isAlliedTo(attacker)) return false;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(target.getType());
        if (id != null) {
            String ns = id.getNamespace();
            if ("guardvillagers".equals(ns) || "touhou_little_maid".equals(ns)) {
                return false;
            }
            if (FeastConfig.isCapPierceBlacklisted(id.toString())) {
                return false;
            }
        }
        return true;
    }

    public static void applyPiercingDamage(ServerPlayer attacker, LivingEntity target, DamageSource source, float intendedDamage) {
        if (attacker == null || target == null || source == null) return;
        if (!Float.isFinite(intendedDamage) || intendedDamage <= 0f) return;
        if (isReentering()) return;

        IN_CAP_PIERCE.set(Boolean.TRUE);
        try {
            if (!isEligibleTarget(attacker, target)) {
                target.hurt(source, intendedDamage);
                return;
            }
            float hpBefore = target.getHealth();
            float absBefore = target.getAbsorptionAmount();
            target.invulnerableTime = 0;
            boolean accepted = target.hurt(source, intendedDamage);
            if (accepted) {
                reconcileShortfall(attacker, target, source, hpBefore, absBefore, intendedDamage);
            }
        } finally {
            IN_CAP_PIERCE.set(Boolean.FALSE);
        }
    }

    public static void onAttackEntity(ServerPlayer attacker, Entity target) {
        if (attacker == null || target == null || isReentering()) return;
        if (attacker.level() != target.level()) return;
        if (!isActive(attacker) || !isEligibleTarget(attacker, target)) return;
        if (PENDING.size() >= MAX_PENDING && !PENDING.containsKey(target.getUUID())) return;

        LivingEntity living = (LivingEntity) target;
        float scale = attacker.getAttackStrengthScale(0.5f);
        float base = (float) attacker.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float ench = EnchantmentHelper.getDamageBonus(attacker.getMainHandItem(), living.getMobType());
        float expected = base * (0.2f + scale * scale * 0.8f) + ench * scale;
        if (!Float.isFinite(expected) || expected <= 0f) return;

        DamageSource source = attacker.damageSources().playerAttack(attacker);
        float hpBefore = living.getHealth();
        float absBefore = living.getAbsorptionAmount();
        ServerLevel level = attacker.serverLevel();
        PENDING.compute(living.getUUID(), (id, prev) -> {
            PendingHit hit = (prev == null || prev.level != level)
                ? new PendingHit(level, hpBefore, absBefore)
                : prev;
            if (hit.pendingMeleeExpected > 0f && attacker.getUUID().equals(hit.meleeAttackerId)) {
                hit.pendingMeleeExpected = Math.max(hit.pendingMeleeExpected, expected);
            } else {
                // Flush any unpaired previous melee estimate before storing the new one.
                if (hit.pendingMeleeExpected > 0f) {
                    hit.confirmedTotal += hit.pendingMeleeExpected;
                }
                hit.pendingMeleeExpected = expected;
            }
            hit.meleeAttackerRef = new WeakReference<>(attacker);
            hit.meleeAttackerId = attacker.getUUID();
            hit.meleeSource = source;
            return hit;
        });
    }

    public static void onLivingAttack(LivingAttackEvent event) {
        if (event == null || event.isCanceled() || isReentering()) return;
        Entity sourceEntity = event.getSource().getEntity();
        if (!(sourceEntity instanceof ServerPlayer attacker)) return;
        float amount = event.getAmount();
        if (!Float.isFinite(amount) || amount <= 0f) return;
        LivingEntity target = event.getEntity();
        if (!isActive(attacker) || !isEligibleTarget(attacker, target)) return;
        if (!(target.level() instanceof ServerLevel level)) return;
        if (PENDING.size() >= MAX_PENDING && !PENDING.containsKey(target.getUUID())) return;

        DamageSource source = event.getSource();
        boolean isMeleeFromAttacker = source.getDirectEntity() == attacker;
        float hpBefore = target.getHealth();
        float absBefore = target.getAbsorptionAmount();
        PENDING.compute(target.getUUID(), (id, prev) -> {
            PendingHit hit = (prev == null || prev.level != level)
                ? new PendingHit(level, hpBefore, absBefore)
                : prev;
            if (isMeleeFromAttacker
                && hit.pendingMeleeExpected > 0f
                && attacker.getUUID().equals(hit.meleeAttackerId)) {
                hit.confirmedTotal += Math.max(hit.pendingMeleeExpected, amount);
                hit.pendingMeleeExpected = 0f;
                hit.meleeAttackerRef = null;
                hit.meleeAttackerId = null;
                hit.meleeSource = null;
            } else {
                hit.confirmedTotal += amount;
            }
            hit.attackerRef = new WeakReference<>(attacker);
            hit.attackerId = attacker.getUUID();
            hit.source = source;
            return hit;
        });
    }

    public static void flushPending(MinecraftServer server) {
        flushPendingInternal(server);
    }

    public static void flushPending() {
        flushPendingInternal(null);
    }

    private static void flushPendingInternal(MinecraftServer server) {
        if (PENDING.isEmpty() || isReentering()) return;
        List<Map.Entry<UUID, PendingHit>> snapshot = new ArrayList<>(PENDING.entrySet());
        for (Map.Entry<UUID, PendingHit> entry : snapshot) {
            PENDING.remove(entry.getKey(), entry.getValue());
        }

        IN_CAP_PIERCE.set(Boolean.TRUE);
        try {
            for (Map.Entry<UUID, PendingHit> entry : snapshot) {
                PendingHit hit = entry.getValue();
                if (hit == null || hit.level == null) continue;
                float intended = hit.totalIntended();
                DamageSource source = hit.resolveSource();
                if (intended <= 0f || source == null) continue;

                Entity rawTarget = hit.level.getEntity(entry.getKey());
                if (!(rawTarget instanceof LivingEntity target) || !target.isAlive()) continue;

                ServerPlayer attacker = hit.resolveAttacker(server);
                if (attacker == null || !attacker.isAlive() || attacker.isRemoved()) continue;
                if (!isActive(attacker) || !isEligibleTarget(attacker, target)) continue;

                reconcileShortfall(attacker, target, source, hit.hpBefore, hit.absBefore, intended);
            }
        } finally {
            IN_CAP_PIERCE.set(Boolean.FALSE);
        }
    }

    public static void clearPending() {
        PENDING.clear();
    }

    private static void reconcileShortfall(
        ServerPlayer attacker,
        LivingEntity target,
        DamageSource source,
        float hpBefore,
        float absBefore,
        float intendedDamage
    ) {
        if (!target.isAlive() || !Float.isFinite(intendedDamage) || intendedDamage <= 0f) return;
        float hpAfter = target.getHealth();
        float absAfter = target.getAbsorptionAmount();
        if (!Float.isFinite(hpBefore) || !Float.isFinite(hpAfter) || !Float.isFinite(absBefore) || !Float.isFinite(absAfter)) {
            return;
        }

        float effectiveBefore = hpBefore + Math.max(0f, absBefore);
        float effectiveAfter = hpAfter + Math.max(0f, absAfter);
        float actualDealt = Math.max(0f, effectiveBefore - effectiveAfter);
        float ratio = FeastConfig.capPierceRatio();
        if (!Float.isFinite(ratio) || ratio <= 0f) return;

        float shortfall = (intendedDamage - actualDealt) * ratio;
        if (shortfall <= 0f || shortfall < FeastConfig.capPierceMinShortfall()) return;

        float desiredHp = Mth.clamp(hpAfter - shortfall, 0.0F, target.getMaxHealth());
        if (desiredHp >= hpAfter - 1.0E-4f) return;

        target.setHealth(desiredHp);

        if (isDeepOverride() && target.getHealth() > desiredHp + 0.01f) {
            EntityDataAccessor<Float> accessor = resolveHealthAccessor();
            if (accessor != null) {
                target.getEntityData().set(accessor, desiredHp);
            }
        }

        if (target.getHealth() <= 0.0F && !target.isRemoved()) {
            target.setLastHurtByPlayer(attacker);
            target.die(source);
            target.level().broadcastEntityEvent(target, (byte) 3);
        }
    }

    @SuppressWarnings("unchecked")
    private static EntityDataAccessor<Float> resolveHealthAccessor() {
        if (healthAccessorResolved) return healthAccessor;
        synchronized (CapPierce.class) {
            if (healthAccessorResolved) return healthAccessor;
            EntityDataAccessor<Float> found = null;
            Field field = null;
            try {
                field = ObfuscationReflectionHelper.findField(LivingEntity.class, HEALTH_DATA_SRG);
            } catch (Throwable ignored) {
                try {
                    field = LivingEntity.class.getDeclaredField("DATA_HEALTH_ID");
                    field.setAccessible(true);
                } catch (Throwable ex) {
                    LOGGER.warn("Failed to resolve LivingEntity.DATA_HEALTH_ID for DEEP_OVERRIDE mode: {}", ex.toString());
                }
            }
            if (field != null) {
                try {
                    Object val = field.get(null);
                    if (val instanceof EntityDataAccessor<?> accessor) {
                        found = (EntityDataAccessor<Float>) accessor;
                    }
                } catch (Throwable ex) {
                    LOGGER.warn("Failed to read LivingEntity.DATA_HEALTH_ID value: {}", ex.toString());
                }
            }
            healthAccessor = found;
            healthAccessorResolved = true;
            return healthAccessor;
        }
    }
}

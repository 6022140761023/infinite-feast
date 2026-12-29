package local.feast;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public final class InterdictionField {
    private static final ThreadLocal<Boolean> IN_SHOCKWAVE = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private InterdictionField() {}

    public static boolean isBlockingWithInfinityShield(LivingEntity entity) {
        return entity != null && entity.isBlocking() && InfinityGear.isInfinityShield(entity.getUseItem());
    }

    public static boolean hasCarrier(ServerPlayer player) {
        return player != null && (
            InfinityGear.hasInfinityShield(player)
                || InfinityGear.bonus(player).hasChestplate()
                || Rules.has(DivinityData.flags(player), Rules.DIVINE)
                || FeastConfig.repelWorksWithoutCarrier()
        );
    }

    public static boolean isActive(ServerPlayer player) {
        return player != null
            && FeastConfig.enableInterdictionField()
            && DivinityData.repelEnabled(player)
            && hasCarrier(player);
    }

    public static void tickPlayer(ServerPlayer player, long now) {
        if (!isActive(player)) return;
        double radius = isBlockingWithInfinityShield(player)
            ? FeastConfig.interdictionBlockingRadius()
            : FeastConfig.interdictionRadius();
        applyRepelField(
            player,
            radius,
            FeastConfig.interdictionForce(),
            FeastConfig.interdictionMaxPushSpeed(),
            FeastConfig.reflectHostileProjectiles()
        );
    }

    public static void applyRepelField(ServerPlayer player, double radius, double strength, double maxSpeed, boolean reflect) {
        if (player == null || radius <= 0.0 || maxSpeed <= 0.0) return;

        ServerLevel level = player.serverLevel();
        double radiusSq = radius * radius;
        Vec3 playerCenter = player.getBoundingBox().getCenter();
        AABB box = player.getBoundingBox().inflate(radius);
        double minForce = Math.min(0.08, maxSpeed);
        double maxSpeedSq = maxSpeed * maxSpeed;

        for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, box)) {
            if (mob == player
                || !mob.isAlive()
                || mob instanceof Player
                || mob instanceof AbstractVillager
                || (mob instanceof OwnableEntity o && o.getOwnerUUID() != null)
                || mob.isAlliedTo(player)) {
                continue;
            }
            ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(mob.getType());
            if (isProtectedNamespace(id)) {
                continue;
            }
            if (!InfinityGear.isHostileEntityFor(player, mob) && !AntiScareServer.isHorrorEntity(id)) {
                continue;
            }
            Vec3 delta = mob.getBoundingBox().getCenter().subtract(playerCenter);
            double lenSq = delta.lengthSqr();
            if (lenSq > radiusSq) {
                continue;
            }
            double len = Math.sqrt(lenSq);
            Vec3 dir = len < 1.0E-4 ? new Vec3(1.0, 0.0, 0.0) : delta.scale(1.0 / len);
            double dist = len + 0.1;
            double force = Mth.clamp(strength / (dist * dist), minForce, maxSpeed);

            Vec3 vel = mob.getDeltaMovement();
            double dy = Mth.clamp(dir.y * force * 0.35, -0.1, 0.18);
            double vx = vel.x + dir.x * force;
            double vz = vel.z + dir.z * force;

            double hLen = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
            if (hLen > 1.0E-4) {
                double hdx = dir.x / hLen;
                double hdz = dir.z / hLen;
                double outward = vx * hdx + vz * hdz;
                double minOutward = hLen * force;
                if (outward < minOutward) {
                    double boost = minOutward - outward;
                    vx += hdx * boost;
                    vz += hdz * boost;
                }
            }

            double horizSq = vx * vx + vz * vz;
            if (horizSq > maxSpeedSq && horizSq > 1.0E-8) {
                double scale = maxSpeed / Math.sqrt(horizSq);
                vx *= scale;
                vz *= scale;
            }

            double vy = Mth.clamp(vel.y + dy, -1.0, 0.35);
            mob.setDeltaMovement(vx, vy, vz);
            mob.hurtMarked = true;
        }

        for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box, p -> InfinityGear.isHostileProjectile(p, false))) {
            if (proj.getBoundingBox().getCenter().distanceToSqr(playerCenter) <= radiusSq) {
                deflectOrClearProjectile(player, proj, reflect);
            }
        }
    }

    public static void deflectOrClearProjectile(ServerPlayer player, Projectile proj, boolean reflect) {
        if (player == null || proj == null || !proj.isAlive()) return;
        Vec3 projCenter = proj.getBoundingBox().getCenter();
        if (!reflect || proj instanceof net.minecraft.world.entity.projectile.ShulkerBullet) {
            proj.discard();
            player.serverLevel().sendParticles(ParticleTypes.END_ROD, projCenter.x, projCenter.y, projCenter.z, 2, 0.05, 0.05, 0.05, 0.01);
            return;
        }
        Entity origOwner = proj.getOwner();
        Vec3 outward = projCenter.subtract(player.getBoundingBox().getCenter());
        Vec3 delta = outward;
        if (origOwner instanceof LivingEntity le && le.isAlive() && InfinityGear.isHostileEntityFor(player, le)) {
            Vec3 toOwner = le.getBoundingBox().getCenter().subtract(projCenter);
            if (outward.lengthSqr() < 1.0E-6 || toOwner.dot(outward) >= 0.0) {
                delta = toOwner;
            }
        }
        double lenSq = delta.lengthSqr();
        Vec3 dir;
        if (lenSq < 1.0E-6) {
            Vec3 look = player.getLookAngle();
            dir = look.lengthSqr() < 1.0E-6 ? new Vec3(1.0, 0.0, 0.0) : look.normalize();
        } else {
            dir = delta.scale(1.0 / Math.sqrt(lenSq));
        }

        double curSpeed = proj.getDeltaMovement().length();
        double speed = Double.isFinite(curSpeed) ? Math.max(1.2, curSpeed * 1.15) : 1.2;
        proj.setDeltaMovement(dir.scale(speed));
        if (proj instanceof AbstractHurtingProjectile hurting) {
            hurting.xPower = dir.x * 0.1;
            hurting.yPower = dir.y * 0.1;
            hurting.zPower = dir.z * 0.1;
        }
        proj.setOwner(player);
        proj.hasImpulse = true;
        proj.hurtMarked = true;
        player.serverLevel().sendParticles(ParticleTypes.END_ROD, projCenter.x, projCenter.y, projCenter.z, 2, 0.05, 0.05, 0.05, 0.01);
    }

    public static void triggerShieldShockwave(ServerPlayer player, DamageSource source, long now) {
        if (player == null || !player.isAlive()) return;
        if (Boolean.TRUE.equals(IN_SHOCKWAVE.get())) return;

        int cd = FeastConfig.shieldShockwaveCooldownTicks();
        long ready = DivinityData.shieldShockwaveReady(player.getUUID());
        if (ready - now > cd) {
            ready = now;
        }
        if (now < ready) {
            return;
        }
        DivinityData.setShieldShockwaveReady(player.getUUID(), now + cd);

        IN_SHOCKWAVE.set(Boolean.TRUE);
        try {
            ServerLevel level = player.serverLevel();
            double radius = FeastConfig.shieldShockwaveRadius();
            double radiusSq = radius * radius;
            float dmg = FeastConfig.shieldShockwaveDamage();
            boolean reflect = FeastConfig.reflectHostileProjectiles();
            Vec3 center = player.getBoundingBox().getCenter();
            AABB box = player.getBoundingBox().inflate(radius);
            int hitCount = 0;

            for (LivingEntity mob : level.getEntitiesOfClass(
                LivingEntity.class,
                box,
                m -> m != player
                    && m.isAlive()
                    && !(m instanceof AbstractVillager)
                    && !isProtectedNamespace(ForgeRegistries.ENTITY_TYPES.getKey(m.getType()))
                    && InfinityGear.isHostileEntityFor(player, m)
            )) {
                if (mob.getBoundingBox().getCenter().distanceToSqr(center) > radiusSq) {
                    continue;
                }
                if (dmg > 0f) {
                    DamageSource src = player.damageSources().thorns(player);
                    if (CapPierce.isActive(player)) {
                        CapPierce.applyPiercingDamage(player, mob, src, dmg);
                    } else {
                        mob.invulnerableTime = 0;
                        mob.hurt(src, dmg);
                    }
                }
                double kx = player.getX() - mob.getX();
                double kz = player.getZ() - mob.getZ();
                if (kx * kx + kz * kz < 1.0E-6) {
                    kx = 1.0;
                    kz = 0.0;
                }
                mob.knockback(1.6, kx, kz);
                mob.hurtMarked = true;
                hitCount++;
            }

            for (Projectile proj : level.getEntitiesOfClass(Projectile.class, box, p -> InfinityGear.isHostileProjectile(p, true))) {
                if (proj.getBoundingBox().getCenter().distanceToSqr(center) <= radiusSq) {
                    deflectOrClearProjectile(player, proj, reflect);
                }
            }

            if (source != null
                && source.getDirectEntity() instanceof Projectile directProj
                && directProj.isAlive()
                && InfinityGear.isHostileProjectile(directProj, true)) {
                deflectOrClearProjectile(player, directProj, reflect);
            }

            int flags = DivinityData.flags(player);
            if (hitCount > 0 && Rules.has(flags, Rules.SHIELD)) {
                float ratio = FeastConfig.shieldBlockLeechRatio();
                if (ratio > 0f) {
                    Rules.GearBonus gear = InfinityGear.bonus(player);
                    float cap = Rules.capacity(flags, player.getMaxHealth(), FeastConfig.toParams(), gear);
                    if (cap > 0f) {
                        float before = Math.min(DivinityData.shield(player), cap);
                        float after = Math.min(cap, before + cap * ratio);
                        if (after > before) {
                            DivinityData.setShield(player, after);
                        }
                    }
                }
            }

            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.0f);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 0.9f, 1.1f);
            double ringRadius = Math.min(3.0, radius * 0.45);
            double py = player.getY() + 1.0;
            for (int i = 0; i < 24; i++) {
                double angle = (Math.PI * 2.0 * i) / 24.0;
                double px = player.getX() + Math.cos(angle) * ringRadius;
                double pz = player.getZ() + Math.sin(angle) * ringRadius;
                level.sendParticles(ParticleTypes.END_ROD, px, py, pz, 1, 0.0, 0.05, 0.0, 0.06);
            }
            level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), py, player.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
            FeastNetwork.sync(player, ClientDivinityState.EVENT_SHIELD_BLOCK_WAVE);
        } finally {
            IN_SHOCKWAVE.set(Boolean.FALSE);
        }
    }

    private static boolean isProtectedNamespace(ResourceLocation id) {
        if (id == null) return false;
        String ns = id.getNamespace();
        return "guardvillagers".equals(ns) || "touhou_little_maid".equals(ns);
    }
}

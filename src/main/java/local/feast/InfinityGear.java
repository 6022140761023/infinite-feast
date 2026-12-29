package local.feast;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.AbstractHurtingProjectile;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.registries.ForgeRegistries;

public final class InfinityGear {
    public static final ResourceLocation SWORD_ID = ResourceLocation.fromNamespaceAndPath("avaritia", "infinity_sword");
    public static final ResourceLocation HELMET_ID = ResourceLocation.fromNamespaceAndPath("avaritia", "infinity_helmet");
    public static final ResourceLocation CHESTPLATE_ID = ResourceLocation.fromNamespaceAndPath("avaritia", "infinity_chestplate");
    public static final ResourceLocation LEGGINGS_ID = ResourceLocation.fromNamespaceAndPath("avaritia", "infinity_leggings");
    public static final ResourceLocation BOOTS_ID = ResourceLocation.fromNamespaceAndPath("avaritia", "infinity_boots");

    private static final UUID LEGGINGS_SPEED_ID = UUID.fromString("9b2d6f14-3e8a-4c11-8f52-1c4d7a0e2b11");
    private static final UUID BOOTS_KB_RES_ID = UUID.fromString("9b2d6f14-3e8a-4c11-8f52-1c4d7a0e2b12");
    private static final UUID BOOTS_STEP_HEIGHT_ID = UUID.fromString("9b2d6f14-3e8a-4c11-8f52-1c4d7a0e2b13");

    private static final double BEAM_CORRIDOR_RADIUS = 2.5;
    private static final double BEAM_SAMPLE_STEP = 1.5;

    private static final ThreadLocal<Boolean> IN_SWORD_EFFECT = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final Set<UUID> ACTIVE_GEAR_PLAYERS = ConcurrentHashMap.newKeySet();
    private static final ThreadLocal<Boolean> IN_REFLECT_EFFECT = ThreadLocal.withInitial(() -> Boolean.FALSE);

    private InfinityGear() {}

    private static ResourceLocation keyOf(ItemStack stack) {
        if (stack == null || stack.isEmpty()) return null;
        return ForgeRegistries.ITEMS.getKey(stack.getItem());
    }

    public static boolean isBuiltInSword(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof InfinitySwordItem;
    }

    public static boolean isBuiltInArmor(ItemStack stack, ArmorItem.Type type) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof InfinityArmorItem armor && armor.getType() == type;
    }

    public static boolean isInfinitySword(ItemStack stack) {
        return isBuiltInSword(stack) || SWORD_ID.equals(keyOf(stack));
    }

    public static boolean isSwordActive(ItemStack stack) {
        return isBuiltInSword(stack) || (FeastConfig.enableInfinityGearUpgrade() && SWORD_ID.equals(keyOf(stack)));
    }

    public static boolean isInfinityShield(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof InfinityShieldItem;
    }

    public static boolean hasInfinityShield(LivingEntity entity) {
        return entity != null && (isInfinityShield(entity.getMainHandItem()) || isInfinityShield(entity.getOffhandItem()));
    }

    public static boolean isInfinityHelmet(ItemStack stack) {
        return isBuiltInArmor(stack, ArmorItem.Type.HELMET) || HELMET_ID.equals(keyOf(stack));
    }

    public static boolean isInfinityChestplate(ItemStack stack) {
        return isBuiltInArmor(stack, ArmorItem.Type.CHESTPLATE) || CHESTPLATE_ID.equals(keyOf(stack));
    }

    public static boolean isInfinityLeggings(ItemStack stack) {
        return isBuiltInArmor(stack, ArmorItem.Type.LEGGINGS) || LEGGINGS_ID.equals(keyOf(stack));
    }

    public static boolean isInfinityBoots(ItemStack stack) {
        return isBuiltInArmor(stack, ArmorItem.Type.BOOTS) || BOOTS_ID.equals(keyOf(stack));
    }

    public static boolean isInfinityItem(ItemStack stack) {
        return isInfinitySword(stack)
            || isInfinityHelmet(stack)
            || isInfinityChestplate(stack)
            || isInfinityLeggings(stack)
            || isInfinityBoots(stack);
    }

    public static int countEquippedPieces(Player player) {
        if (player == null) return 0;
        int count = 0;
        if (isInfinityHelmet(player.getItemBySlot(EquipmentSlot.HEAD))) count++;
        if (isInfinityChestplate(player.getItemBySlot(EquipmentSlot.CHEST))) count++;
        if (isInfinityLeggings(player.getItemBySlot(EquipmentSlot.LEGS))) count++;
        if (isInfinityBoots(player.getItemBySlot(EquipmentSlot.FEET))) count++;
        return count;
    }

    public static Rules.GearBonus bonus(LivingEntity entity) {
        if (entity == null) return Rules.GearBonus.NONE;
        boolean hasShield = hasInfinityShield(entity);
        boolean upgradeExt = FeastConfig.enableInfinityGearUpgrade();
        ItemStack head = entity.getItemBySlot(EquipmentSlot.HEAD);
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        ItemStack legs = entity.getItemBySlot(EquipmentSlot.LEGS);
        ItemStack feet = entity.getItemBySlot(EquipmentSlot.FEET);
        boolean helmet = isBuiltInArmor(head, ArmorItem.Type.HELMET) || (upgradeExt && HELMET_ID.equals(keyOf(head)));
        boolean chestplate = isBuiltInArmor(chest, ArmorItem.Type.CHESTPLATE) || (upgradeExt && CHESTPLATE_ID.equals(keyOf(chest)));
        boolean leggings = isBuiltInArmor(legs, ArmorItem.Type.LEGGINGS) || (upgradeExt && LEGGINGS_ID.equals(keyOf(legs)));
        boolean boots = isBuiltInArmor(feet, ArmorItem.Type.BOOTS) || (upgradeExt && BOOTS_ID.equals(keyOf(feet)));
        return Rules.GearBonus.compute(helmet, chestplate, leggings, boots, hasShield, true);
    }

    public static boolean isEnvironmentalDamage(DamageSource source) {
        if (source == null) return false;
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            return false;
        }
        return source.is(DamageTypes.IN_FIRE)
            || source.is(DamageTypes.ON_FIRE)
            || source.is(DamageTypes.LAVA)
            || source.is(DamageTypes.HOT_FLOOR)
            || (source.is(DamageTypeTags.IS_FIRE) && source.getEntity() == null)
            || source.is(DamageTypes.IN_WALL)
            || source.is(DamageTypes.CRAMMING)
            || source.is(DamageTypes.DROWN)
            || source.is(DamageTypeTags.IS_DROWNING)
            || source.is(DamageTypes.STARVE)
            || source.is(DamageTypes.FREEZE)
            || source.is(DamageTypeTags.IS_FREEZING)
            || source.is(DamageTypes.LIGHTNING_BOLT)
            || source.is(DamageTypeTags.IS_LIGHTNING)
            || source.is(DamageTypes.THORNS)
            || source.is(DamageTypes.FALL)
            || source.is(DamageTypeTags.IS_FALL)
            || source.is(DamageTypes.FLY_INTO_WALL)
            || source.is(DamageTypes.CACTUS)
            || source.is(DamageTypes.SWEET_BERRY_BUSH)
            || source.is(DamageTypes.STALAGMITE)
            || source.is(DamageTypes.FALLING_STALACTITE)
            || source.is(DamageTypes.FALLING_ANVIL)
            || source.is(DamageTypes.FALLING_BLOCK)
            || source.is(DamageTypes.DRY_OUT);
    }

    public static void applyArmorAttributes(ServerPlayer player, Rules.GearBonus gear) {
        if (player == null) return;
        boolean anyActive = gear != null && (gear.hasLeggings() || gear.hasBoots());
        if (!anyActive && !ACTIVE_GEAR_PLAYERS.contains(player.getUUID())) {
            return;
        }
        syncModifier(
            player,
            Attributes.MOVEMENT_SPEED,
            LEGGINGS_SPEED_ID,
            "Infinity leggings speed",
            FeastConfig.leggingsSpeedBonus(),
            AttributeModifier.Operation.MULTIPLY_TOTAL,
            gear != null && gear.hasLeggings()
        );
        syncModifier(
            player,
            Attributes.KNOCKBACK_RESISTANCE,
            BOOTS_KB_RES_ID,
            "Infinity boots knockback",
            1.0,
            AttributeModifier.Operation.ADDITION,
            gear != null && gear.hasBoots()
        );
        if (ForgeMod.STEP_HEIGHT_ADDITION.isPresent()) {
            syncModifier(
                player,
                ForgeMod.STEP_HEIGHT_ADDITION.get(),
                BOOTS_STEP_HEIGHT_ID,
                "Infinity boots step height",
                FeastConfig.bootsStepHeightBonus(),
                AttributeModifier.Operation.ADDITION,
                gear != null && gear.hasBoots()
            );
        }
        if (anyActive) {
            ACTIVE_GEAR_PLAYERS.add(player.getUUID());
        } else {
            ACTIVE_GEAR_PLAYERS.remove(player.getUUID());
        }
    }

    public static void evict(UUID id) {
        if (id != null) {
            ACTIVE_GEAR_PLAYERS.remove(id);
        }
    }

    public static void clearArmorAttributes(ServerPlayer player) {
        if (player == null) return;
        ACTIVE_GEAR_PLAYERS.remove(player.getUUID());
        removeModifier(player, Attributes.MOVEMENT_SPEED, LEGGINGS_SPEED_ID);
        removeModifier(player, Attributes.KNOCKBACK_RESISTANCE, BOOTS_KB_RES_ID);
        if (ForgeMod.STEP_HEIGHT_ADDITION.isPresent()) {
            removeModifier(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), BOOTS_STEP_HEIGHT_ID);
        }
    }

    public static void tickArmor(ServerPlayer player, Rules.GearBonus gear, long now) {
        if (player == null || !player.isAlive()) return;
        applyArmorAttributes(player, gear);
        if (gear == null || gear.armorPieces() == 0) {
            return;
        }
        if (gear.hasBoots() && player.fallDistance > 0f) {
            player.fallDistance = 0f;
        }
        if (gear.hasChestplate() && Math.floorMod(now, 4L) == 0L) {
            double range = FeastConfig.chestplateProjectileClearRange();
            if (range > 0.0) {
                double rangeSq = range * range;
                Vec3 center = player.getBoundingBox().getCenter();
                AABB box = player.getBoundingBox().inflate(range);
                for (Projectile proj : player.serverLevel().getEntitiesOfClass(Projectile.class, box, p -> isHostileProjectile(p, false))) {
                    if (proj.getBoundingBox().getCenter().distanceToSqr(center) <= rangeSq) {
                        proj.discard();
                    }
                }
            }
        }
        if (Math.floorMod(now, 20L) != 0L) {
            return;
        }
        if (gear.hasHelmet()) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, false, false, false));
            if (player.getAirSupply() < player.getMaxAirSupply()) {
                player.setAirSupply(player.getMaxAirSupply());
            }
            FoodData food = player.getFoodData();
            if (food.getFoodLevel() < 20) {
                food.setFoodLevel(20);
            }
            if (food.getSaturationLevel() < 20f) {
                food.setSaturation(20f);
            }
            player.removeEffect(MobEffects.BLINDNESS);
            player.removeEffect(MobEffects.DARKNESS);
        }
        if (gear.hasLeggings()) {
            player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
            if (player.fallDistance > 0f && player.serverLevel().getBlockState(player.blockPosition()).is(Blocks.COBWEB)) {
                player.fallDistance = 0f;
            }
        }
        if (gear.fullSet()) {
            int jumpAmp = FeastConfig.divineJumpAmplifier();
            if (jumpAmp >= 0) {
                MobEffectInstance existing = player.getEffect(MobEffects.JUMP);
                if (existing == null || existing.getAmplifier() < jumpAmp
                    || (existing.getAmplifier() == jumpAmp && existing.getDuration() < 260)) {
                    player.addEffect(new MobEffectInstance(MobEffects.JUMP, 400, jumpAmp, true, false, true));
                }
            }
        }
    }

    public static void onSwordAttack(ServerPlayer player, Entity target) {
        if (player == null || target == null || player == target || !player.isAlive()) return;
        if (!isSwordActive(player.getMainHandItem())) return;
        if (Boolean.TRUE.equals(IN_SWORD_EFFECT.get())) return;

        IN_SWORD_EFFECT.set(Boolean.TRUE);
        try {
            int flags = DivinityData.flags(player);
            boolean divine = Rules.has(flags, Rules.DIVINE);
            boolean primaryHostile = isHostileEntityFor(player, target);
            double radius = divine ? FeastConfig.swordSweepRadiusDivine() : FeastConfig.swordSweepRadiusBase();
            double radiusSq = radius * radius;
            float sweepDamage = FeastConfig.swordSweepDamage();

            ServerLevel level = player.serverLevel();
            Vec3 center = target.getBoundingBox().getCenter();
            AABB box = target.getBoundingBox().inflate(radius);
            Set<UUID> hit = new HashSet<>();
            int sweptCount = 0;

            for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, box, m -> m != target && m != player && isJudgmentTarget(player, m))) {
                if (mob.getBoundingBox().getCenter().distanceToSqr(center) <= radiusSq && hit.add(mob.getUUID())) {
                    if (sweepDamage > 0f) {
                        DamageSource src = player.damageSources().playerAttack(player);
                        if (CapPierce.isActive(player)) {
                            CapPierce.applyPiercingDamage(player, mob, src, sweepDamage);
                        } else {
                            mob.invulnerableTime = 0;
                            mob.hurt(src, sweepDamage);
                        }
                    }
                    sweptCount++;
                }
            }

            if (primaryHostile) {
                float leech = divine ? FeastConfig.swordShieldLeechDivine() : FeastConfig.swordShieldLeechBase();
                leechShield(player, flags, leech);
            }

            if (primaryHostile || sweptCount > 0) {
                double spread = Math.min(2.5, radius * 0.3);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, center.x, center.y, center.z, 1, 0.0, 0.0, 0.0, 0.0);
                level.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 12, spread, 0.5, spread, 0.05);
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.9f);
            }
        } finally {
            IN_SWORD_EFFECT.set(Boolean.FALSE);
        }
    }

    public static boolean onSwordRightClick(ServerPlayer player, InteractionHand hand, ItemStack stack) {
        if (player == null || stack == null || !player.isAlive()) return false;
        if (!isSwordActive(stack)) return false;

        ServerLevel level = player.serverLevel();
        long now = level.getGameTime();
        boolean aoeMode = FeastConfig.swordAoeMode();
        int cooldownTicks = aoeMode ? FeastConfig.swordAoeCooldownTicks() : FeastConfig.swordBeamCooldownTicks();
        long ready = DivinityData.swordAbilityReady(player);
        if (ready - now > cooldownTicks) {
            ready = now;
            DivinityData.setSwordAbilityReady(player, now);
        }
        if (now < ready) {
            String seconds = String.format(Locale.ROOT, "%.1f", Math.max(1L, ready - now) / 20.0);
            player.displayClientMessage(Component.translatable("feast.sword.cooldown", seconds), true);
            return false;
        }
        if (Boolean.TRUE.equals(IN_SWORD_EFFECT.get())) return false;

        IN_SWORD_EFFECT.set(Boolean.TRUE);
        try {
            DivinityData.setSwordAbilityReady(player, now + cooldownTicks);
            if (cooldownTicks > 0) {
                player.getCooldowns().addCooldown(stack.getItem(), cooldownTicks);
            }

            int flags = DivinityData.flags(player);
            boolean divine = Rules.has(flags, Rules.DIVINE);
            float beamDamage = FeastConfig.swordBeamDamage();
            int clearedProjectiles = 0;
            int hitCount = 0;

            if (aoeMode) {
                double radius = divine ? FeastConfig.swordAoeDivineRadius() : FeastConfig.swordAoeRadius();
                double radiusSq = radius * radius;
                Vec3 center = player.getBoundingBox().getCenter();
                AABB queryBox = player.getBoundingBox().inflate(radius);

                for (Projectile proj : level.getEntitiesOfClass(Projectile.class, queryBox, p -> isHostileProjectile(p, true))) {
                    if (proj.getBoundingBox().getCenter().distanceToSqr(center) <= radiusSq) {
                        proj.discard();
                        clearedProjectiles++;
                    }
                }

                Set<UUID> hit = new HashSet<>();
                int particleBudget = 24;
                for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, queryBox, m -> m != player && isJudgmentTarget(player, m))) {
                    if (mob.getBoundingBox().getCenter().distanceToSqr(center) <= radiusSq && hit.add(mob.getUUID())) {
                        if (beamDamage > 0f) {
                            float dmg = Math.max(beamDamage, mob.getMaxHealth() + 1000f);
                            DamageSource src = player.damageSources().playerAttack(player);
                            if (CapPierce.isActive(player)) {
                                CapPierce.applyPiercingDamage(player, mob, src, dmg);
                            } else {
                                mob.invulnerableTime = 0;
                                mob.hurt(src, dmg);
                            }
                        }
                        if (particleBudget-- > 0) {
                            Vec3 pos = mob.getBoundingBox().getCenter();
                            level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 3, 0.25, 0.4, 0.25, 0.05);
                            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 4, 0.25, 0.4, 0.25, 0.08);
                        }
                        hitCount++;
                    }
                }

                double innerR = 3.5;
                double outerR = Math.min(10.0, radius * 0.35);
                double py = player.getY() + 0.9;
                for (int i = 0; i < 32; i++) {
                    double angle = (Math.PI * 2.0 * i) / 32.0;
                    double cos = Math.cos(angle);
                    double sin = Math.sin(angle);
                    level.sendParticles(ParticleTypes.END_ROD, player.getX() + cos * innerR, py, player.getZ() + sin * innerR, 1, 0.0, 0.05, 0.0, 0.02);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX() + cos * outerR, py, player.getZ() + sin * outerR, 1, 0.0, 0.05, 0.0, 0.04);
                }
            } else {
                double range = FeastConfig.swordBeamRange();
                double splashRadius = FeastConfig.swordBeamRadius();
                double corridorSq = BEAM_CORRIDOR_RADIUS * BEAM_CORRIDOR_RADIUS;
                double splashSq = splashRadius * splashRadius;

                Vec3 eyePos = player.getEyePosition();
                Vec3 rawLook = player.getLookAngle();
                Vec3 look = rawLook.lengthSqr() < 1.0E-6 ? new Vec3(0.0, 0.0, 1.0) : rawLook.normalize();
                Vec3 desiredEnd = eyePos.add(look.scale(range));
                BlockHitResult blockHit = level.clip(new ClipContext(
                    eyePos, desiredEnd, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player
                ));
                Vec3 impact = blockHit.getType() == HitResult.Type.MISS ? desiredEnd : blockHit.getLocation();
                double actualLength = eyePos.distanceTo(impact);

                for (double d = BEAM_SAMPLE_STEP; d <= actualLength; d += BEAM_SAMPLE_STEP) {
                    Vec3 pt = eyePos.add(look.scale(d));
                    level.sendParticles(ParticleTypes.END_ROD, pt.x, pt.y, pt.z, 2, 0.08, 0.08, 0.08, 0.01);
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, pt.x, pt.y, pt.z, 2, 0.12, 0.12, 0.12, 0.02);
                }
                level.sendParticles(ParticleTypes.END_ROD, impact.x, impact.y, impact.z, 20, splashRadius * 0.25, 0.5, splashRadius * 0.25, 0.08);
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, impact.x, impact.y, impact.z, 24, splashRadius * 0.3, 0.6, splashRadius * 0.3, 0.1);

                AABB queryBox = new AABB(eyePos, impact).inflate(Math.max(BEAM_CORRIDOR_RADIUS, splashRadius));
                for (Projectile proj : level.getEntitiesOfClass(Projectile.class, queryBox, p -> isHostileProjectile(p, true))) {
                    if (inBeamArea(proj, eyePos, impact, corridorSq, splashSq)) {
                        proj.discard();
                        clearedProjectiles++;
                    }
                }

                Set<UUID> hit = new HashSet<>();
                for (LivingEntity mob : level.getEntitiesOfClass(LivingEntity.class, queryBox, m -> m != player && isJudgmentTarget(player, m))) {
                    if (inBeamArea(mob, eyePos, impact, corridorSq, splashSq) && hit.add(mob.getUUID())) {
                        if (beamDamage > 0f) {
                            DamageSource src = player.damageSources().playerAttack(player);
                            if (CapPierce.isActive(player)) {
                                CapPierce.applyPiercingDamage(player, mob, src, beamDamage);
                            } else {
                                mob.invulnerableTime = 0;
                                mob.hurt(src, beamDamage);
                            }
                        }
                        hitCount++;
                    }
                }
            }

            if (hitCount > 0) {
                float leech = divine ? FeastConfig.swordShieldLeechDivine() : FeastConfig.swordShieldLeechBase();
                leechShield(player, flags, leech);
            }

            player.swing(hand, true);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.9f, 1.25f);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 1.5f);
            player.displayClientMessage(Component.translatable("feast.sword.judgment", hitCount, clearedProjectiles), true);
            return true;
        } finally {
            IN_SWORD_EFFECT.set(Boolean.FALSE);
        }
    }

    public static void onChestplateHurt(ServerPlayer player, Rules.GearBonus gear, DamageSource source) {
        if (player == null || gear == null || source == null) return;
        if (!gear.hasChestplate()) return;

        if (source.getDirectEntity() instanceof Projectile proj && isHostileProjectile(proj, true)) {
            proj.discard();
        }

        if (Boolean.TRUE.equals(IN_REFLECT_EFFECT.get())) return;
        Entity attacker = source.getEntity();
        double range = FeastConfig.chestplateReflectRange();
        if (attacker instanceof LivingEntity le && le != player && isAliveHostileFor(player, le) && le.distanceToSqr(player) <= range * range) {
            IN_REFLECT_EFFECT.set(Boolean.TRUE);
            try {
                float reflectDamage = FeastConfig.chestplateReflectDamage();
                if (reflectDamage > 0f) {
                    DamageSource src = player.damageSources().thorns(player);
                    if (CapPierce.isActive(player)) {
                        CapPierce.applyPiercingDamage(player, le, src, reflectDamage);
                    } else {
                        le.invulnerableTime = 0;
                        le.hurt(src, reflectDamage);
                    }
                }
                if (DivinityData.repelEnabled(player)) {
                    double dx = player.getX() - le.getX();
                    double dz = player.getZ() - le.getZ();
                    if (dx * dx + dz * dz < 1.0E-6) {
                        dx = 1.0;
                        dz = 0.0;
                    }
                    le.knockback(0.8, dx, dz);
                }
                Vec3 pos = le.getBoundingBox().getCenter();
                player.serverLevel().sendParticles(ParticleTypes.ELECTRIC_SPARK, pos.x, pos.y, pos.z, 10, 0.3, 0.4, 0.3, 0.05);
            } finally {
                IN_REFLECT_EFFECT.set(Boolean.FALSE);
            }
        }
    }

    public static boolean isJudgmentTarget(LivingEntity self, Entity entity) {
        if (!(entity instanceof LivingEntity le) || !le.isAlive() || entity == self) return false;
        if (entity instanceof Player
            || entity instanceof AbstractVillager
            || entity instanceof Allay
            || (entity instanceof IronGolem golem && golem.isPlayerCreated())
            || (entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null)
            || (self != null && entity.isAlliedTo(self))) {
            return false;
        }
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        if (id != null) {
            String ns = id.getNamespace();
            if ("guardvillagers".equals(ns) || "touhou_little_maid".equals(ns) || Feast.ID.equals(ns)) {
                return false;
            }
        }
        return isHostileEntityFor(self, le) || AntiScareServer.isHorrorEntity(id);
    }

    public static boolean isHostileEntityFor(LivingEntity self, Entity entity) {
        return entity instanceof Enemy
            && !(entity instanceof Player)
            && !(entity instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null)
            && (self == null || !entity.isAlliedTo(self));
    }

    private static boolean isAliveHostileFor(LivingEntity self, Entity entity) {
        return entity instanceof LivingEntity le
            && le.isAlive()
            && isHostileEntityFor(self, le);
    }

    public static boolean isHostileProjectile(Projectile proj, boolean allowStationary) {
        if (proj == null || !proj.isAlive()) return false;
        Entity owner = proj.getOwner();
        if (owner instanceof Player) return false;
        if (owner instanceof OwnableEntity ownable && ownable.getOwnerUUID() != null) return false;
        if (owner instanceof Enemy) return true;
        if (owner != null) return false;
        if (proj instanceof ThrownTrident) return false;
        if (proj instanceof AbstractHurtingProjectile || proj instanceof ShulkerBullet || proj instanceof LlamaSpit) {
            return true;
        }
        return proj instanceof AbstractArrow && (allowStationary || proj.getDeltaMovement().lengthSqr() > 1.0E-4);
    }

    private static void leechShield(ServerPlayer player, int flags, float fraction) {
        if (fraction <= 0f || !Rules.has(flags, Rules.SHIELD)) return;
        Rules.GearBonus gear = bonus(player);
        float cap = Rules.capacity(flags, player.getMaxHealth(), FeastConfig.toParams(), gear);
        if (cap <= 0f) return;
        float before = Math.min(DivinityData.shield(player), cap);
        if (before >= cap) return;
        float after = Math.min(cap, before + cap * fraction);
        if (after > before) {
            DivinityData.setShield(player, after);
            byte eventType = after >= cap ? ClientDivinityState.EVENT_SHIELD_FULL : ClientDivinityState.EVENT_SILENT;
            FeastNetwork.sync(player, eventType);
        }
    }

    private static boolean inBeamArea(Entity entity, Vec3 start, Vec3 end, double corridorSq, double radiusSq) {
        AABB box = entity.getBoundingBox();
        if (distanceSqToSegment(box.getCenter(), start, end) <= corridorSq) {
            return true;
        }
        double cx = Math.max(box.minX, Math.min(end.x, box.maxX));
        double cy = Math.max(box.minY, Math.min(end.y, box.maxY));
        double cz = Math.max(box.minZ, Math.min(end.z, box.maxZ));
        return end.distanceToSqr(cx, cy, cz) <= radiusSq;
    }

    private static double distanceSqToSegment(Vec3 p, Vec3 a, Vec3 b) {
        Vec3 ab = b.subtract(a);
        double lenSq = ab.lengthSqr();
        if (lenSq < 1.0E-8) return p.distanceToSqr(a);
        double t = p.subtract(a).dot(ab) / lenSq;
        t = Math.max(0.0, Math.min(1.0, t));
        Vec3 closest = a.add(ab.scale(t));
        return p.distanceToSqr(closest);
    }

    private static void syncModifier(
        ServerPlayer player,
        Attribute attribute,
        UUID id,
        String name,
        double amount,
        AttributeModifier.Operation op,
        boolean active
    ) {
        AttributeInstance attr = player.getAttribute(attribute);
        if (attr == null) return;
        boolean removedPermanent = attr.removePermanentModifier(id);
        AttributeModifier existing = attr.getModifier(id);
        if (!active || !Double.isFinite(amount) || amount == 0.0) {
            if (existing != null) {
                attr.removeModifier(id);
            }
            return;
        }
        if (!removedPermanent && existing != null && existing.getOperation() == op && Double.compare(existing.getAmount(), amount) == 0) {
            return;
        }
        if (existing != null) {
            attr.removeModifier(id);
        }
        attr.addTransientModifier(new AttributeModifier(id, name, amount, op));
    }

    private static void removeModifier(ServerPlayer player, Attribute attribute, UUID id) {
        AttributeInstance attr = player.getAttribute(attribute);
        if (attr == null) return;
        attr.removePermanentModifier(id);
        if (attr.getModifier(id) != null) {
            attr.removeModifier(id);
        }
    }
}

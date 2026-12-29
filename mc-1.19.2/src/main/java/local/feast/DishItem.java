package local.feast;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

public class DishItem extends Item {
    public final int power;

    public DishItem(int power) {
        super(new Item.Properties()
            .tab(Feast.MAIN_TAB)
            .stacksTo(16)
            .rarity(Rarity.EPIC)
            .food(new FoodProperties.Builder().nutrition(16).saturationMod(1).alwaysEat().build()));
        this.power = power;
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return power == Rules.ALL;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return power == Rules.LIMIT || power == Rules.RETURN || power == Rules.CLARITY ? UseAnim.DRINK : UseAnim.EAT;
    }

    public static boolean isHpStackDish(int power) {
        return power == Rules.LIFE || power == Rules.ALL;
    }

    private boolean canStackHp(Player player) {
        if (!FeastConfig.enableStackableHp() || !isHpStackDish(power)) return false;
        float step = power == Rules.ALL ? FeastConfig.originFeastStackHp() : FeastConfig.worldFruitStackHp();
        if (step <= 0f) return false;
        if (player instanceof ServerPlayer sp) {
            return DivinityData.extraHp(sp) < FeastConfig.maxStackedHpBonus() - 1.0E-4f;
        }
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean unlocked = level.isClientSide
            ? ClientDivinityState.isUnlocked(power)
            : (player instanceof ServerPlayer sp && Rules.isUnlocked(DivinityData.flags(sp), power));
        if (unlocked && !canStackHp(player) && (!FeastConfig.allowShiftReconsume() || !player.isShiftKeyDown())) {
            if (player instanceof ServerPlayer sp) {
                sp.displayClientMessage(
                    Component.translatable(
                        FeastConfig.allowShiftReconsume()
                            ? "feast.prevent_reconsume_sneak"
                            : "feast.prevent_reconsume_disabled"
                    ),
                    true
                );
            }
            return InteractionResultHolder.fail(stack);
        }
        return super.use(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer p) {
            int old = DivinityData.flags(p);
            boolean already = Rules.isUnlocked(old, power);
            if (already && !canStackHp(p) && !(FeastConfig.allowShiftReconsume() && p.isShiftKeyDown())) {
                p.displayClientMessage(Component.translatable("feast.known", getDescription()), true);
                return stack;
            }
        }
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (entity instanceof ServerPlayer p) {
            int old = DivinityData.flags(p);
            boolean already = Rules.isUnlocked(old, power);
            int f = old | power;
            if (!already) {
                if (power == Rules.ALL && Rules.has(old, Rules.LIFE) && !Rules.has(old, Rules.DIVINE) && FeastConfig.enableStackableHp()) {
                    DivinityData.addExtraHp(p, FeastConfig.toParams().lifeBonusBase());
                }
                DivinityData.setFlags(p, f);
                DivinityData.applyHealth(p, f);
                if ((power & Rules.LIFE) != 0) {
                    p.setHealth(p.getMaxHealth());
                }
                if ((power & Rules.SHIELD) != 0) {
                    DivinityData.setShield(
                        p,
                        Rules.capacity(f, p.getMaxHealth(), FeastConfig.toParams(), InfinityGear.bonus(p))
                    );
                }
                if ((power & (Rules.LIFE | Rules.SHIELD | Rules.DIVINE)) != 0) {
                    FeastEvents.applyVanillaAbsorption(p, Rules.has(f, Rules.DIVINE));
                }
                if (Rules.has(f, Rules.DIVINE)) {
                    FeastEvents.applyDivineMobilityBuffs(p, f, InfinityGear.bonus(p));
                }
                if (Rules.hasClarity(power)) {
                    DivinityData.setAntiScareEnabled(p, true);
                    if (AntiScareServer.isActive(p)) {
                        SanityCompat.restoreFullSanity(p);
                    }
                }
                DivinityData.saveHealth(p);
                SoundEvent sound = power == Rules.ALL
                    ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE
                    : SoundEvents.PLAYER_LEVELUP;
                p.getLevel().playSound(
                    null,
                    p.getX(),
                    p.getY(),
                    p.getZ(),
                    sound,
                    SoundSource.PLAYERS,
                    power == Rules.ALL ? 0.9f : 1.0f,
                    1.0f
                );
                p.getLevel().sendParticles(
                    ParticleTypes.END_ROD,
                    p.getX(),
                    p.getY() + p.getBbHeight() * 0.5,
                    p.getZ(),
                    20,
                    0.5,
                    0.6,
                    0.5,
                    0.08
                );
                p.displayClientMessage(Component.translatable("feast.new", getDescription()), true);
                FeastNetwork.sync(p, ClientDivinityState.EVENT_UNLOCK);
            } else if (FeastConfig.enableStackableHp() && isHpStackDish(power) && canStackHp(p)) {
                float step = power == Rules.ALL ? FeastConfig.originFeastStackHp() : FeastConfig.worldFruitStackHp();
                float gained = DivinityData.addExtraHp(p, step);
                DivinityData.applyHealth(p, f);
                p.setHealth(p.getMaxHealth());
                if (Rules.has(f, Rules.SHIELD)) {
                    DivinityData.setShield(
                        p,
                        Rules.capacity(f, p.getMaxHealth(), FeastConfig.toParams(), InfinityGear.bonus(p))
                    );
                }
                FeastEvents.applyVanillaAbsorption(p, Rules.has(f, Rules.DIVINE));
                if (Rules.has(f, Rules.DIVINE)) {
                    FeastEvents.applyDivineMobilityBuffs(p, f, InfinityGear.bonus(p));
                }
                DivinityData.saveHealth(p);
                p.getLevel().playSound(
                    null,
                    p.getX(),
                    p.getY(),
                    p.getZ(),
                    SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS,
                    0.85f,
                    1.2f
                );
                p.getLevel().sendParticles(
                    ParticleTypes.END_ROD,
                    p.getX(),
                    p.getY() + p.getBbHeight() * 0.5,
                    p.getZ(),
                    14,
                    0.4,
                    0.5,
                    0.4,
                    0.06
                );
                p.displayClientMessage(
                    Component.translatable("feast.hp_stack", Math.round(gained), Math.round(p.getMaxHealth())),
                    true
                );
                FeastNetwork.sync(p, ClientDivinityState.EVENT_SHIELD_FULL);
            } else if (FeastConfig.allowShiftReconsume() && p.isShiftKeyDown()) {
                DivinityData.applyHealth(p, f);
                p.setHealth(p.getMaxHealth());
                if (Rules.has(f, Rules.SHIELD)) {
                    DivinityData.setShield(
                        p,
                        Rules.capacity(f, p.getMaxHealth(), FeastConfig.toParams(), InfinityGear.bonus(p))
                    );
                }
                if (Rules.has(f, Rules.LIFE) || Rules.has(f, Rules.SHIELD) || Rules.has(f, Rules.DIVINE)) {
                    FeastEvents.applyVanillaAbsorption(p, Rules.has(f, Rules.DIVINE));
                }
                if (Rules.has(f, Rules.DIVINE)) {
                    FeastEvents.applyDivineMobilityBuffs(p, f, InfinityGear.bonus(p));
                }
                if (Rules.hasClarity(f) && AntiScareServer.isActive(p)) {
                    SanityCompat.restoreFullSanity(p);
                }
                DivinityData.saveHealth(p);
                p.getLevel().playSound(
                    null,
                    p.getX(),
                    p.getY(),
                    p.getZ(),
                    SoundEvents.EXPERIENCE_ORB_PICKUP,
                    SoundSource.PLAYERS,
                    0.8f,
                    1.15f
                );
                p.getLevel().sendParticles(
                    ParticleTypes.END_ROD,
                    p.getX(),
                    p.getY() + p.getBbHeight() * 0.5,
                    p.getZ(),
                    8,
                    0.35,
                    0.45,
                    0.35,
                    0.04
                );
                p.displayClientMessage(Component.translatable("feast.reconsume_heal", getDescription()), true);
                FeastNetwork.sync(p, ClientDivinityState.EVENT_SHIELD_FULL);
            } else {
                p.displayClientMessage(Component.translatable("feast.known", getDescription()), true);
            }
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        int count = power == Rules.ALL ? 5 : ((power == Rules.CLARITY || power == Rules.LIFE) ? 2 : 1);
        for (int i = 0; i < count; i++) {
            lines.add(Component.translatable(getDescriptionId() + ".tip" + i).withStyle(ChatFormatting.AQUA));
        }
        if (level != null && level.isClientSide) {
            boolean unlocked = ClientDivinityState.isUnlocked(power);
            lines.add(
                Component.translatable(unlocked ? "feast.tooltip.unlocked" : "feast.tooltip.locked")
                    .withStyle(unlocked ? ChatFormatting.GREEN : ChatFormatting.GRAY)
            );
        }
        lines.add(Component.translatable("feast.once").withStyle(ChatFormatting.GRAY));
    }
}

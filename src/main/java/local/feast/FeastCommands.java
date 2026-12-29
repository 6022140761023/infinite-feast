package local.feast;

import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.List;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = Feast.ID)
public final class FeastCommands {
    private static final List<String> DISH_NAMES = List.of(
        "world_fruit",
        "star_cake",
        "horizon_coffee",
        "yesterday_wine",
        "clarity_tea",
        "origin_feast"
    );

    private FeastCommands() {}

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(
            Commands.literal("divinity")
                .executes(ctx -> showStatus(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                .then(Commands.literal("reset")
                    .requires(src -> src.hasPermission(2))
                    .executes(ctx -> resetPlayer(ctx.getSource(), ctx.getSource().getPlayerOrException(), false))
                    .then(Commands.argument("target", EntityArgument.player())
                        .executes(ctx -> resetPlayer(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"), true))))
                .then(Commands.literal("grant")
                    .requires(src -> src.hasPermission(2))
                    .then(Commands.argument("target", EntityArgument.player())
                        .then(Commands.argument("dish", StringArgumentType.word())
                            .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(DISH_NAMES, builder))
                            .executes(ctx -> grantDish(
                                ctx.getSource(),
                                EntityArgument.getPlayer(ctx, "target"),
                                StringArgumentType.getString(ctx, "dish")
                            )))))
                .then(Commands.literal("antiscare")
                    .executes(ctx -> queryAntiScare(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                    .then(Commands.literal("on")
                        .executes(ctx -> setAntiScare(ctx.getSource(), ctx.getSource().getPlayerOrException(), true)))
                    .then(Commands.literal("off")
                        .executes(ctx -> setAntiScare(ctx.getSource(), ctx.getSource().getPlayerOrException(), false))))
                .then(Commands.literal("repel")
                    .executes(ctx -> queryRepel(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                    .then(Commands.literal("on")
                        .executes(ctx -> setRepel(ctx.getSource(), ctx.getSource().getPlayerOrException(), true)))
                    .then(Commands.literal("off")
                        .executes(ctx -> setRepel(ctx.getSource(), ctx.getSource().getPlayerOrException(), false)))
                    .then(Commands.literal("toggle")
                        .executes(ctx -> toggleRepel(ctx.getSource(), ctx.getSource().getPlayerOrException()))))
                .then(Commands.literal("pierce")
                    .executes(ctx -> queryPierce(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                    .then(Commands.literal("on")
                        .executes(ctx -> setPierce(ctx.getSource(), ctx.getSource().getPlayerOrException(), true)))
                    .then(Commands.literal("off")
                        .executes(ctx -> setPierce(ctx.getSource(), ctx.getSource().getPlayerOrException(), false)))
                    .then(Commands.literal("toggle")
                        .executes(ctx -> togglePierce(ctx.getSource(), ctx.getSource().getPlayerOrException())))
                    .then(Commands.literal("mode")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.argument("mode", StringArgumentType.word())
                            .suggests((ctx, builder) -> SharedSuggestionProvider.suggest(List.of("cap_bypass", "deep_override"), builder))
                            .executes(ctx -> setPierceMode(ctx.getSource(), StringArgumentType.getString(ctx, "mode"))))))
                .then(Commands.literal("fly")
                    .executes(ctx -> queryFly(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                    .then(Commands.literal("on")
                        .executes(ctx -> setFly(ctx.getSource(), ctx.getSource().getPlayerOrException(), true)))
                    .then(Commands.literal("off")
                        .executes(ctx -> setFly(ctx.getSource(), ctx.getSource().getPlayerOrException(), false)))
                    .then(Commands.literal("toggle")
                        .executes(ctx -> toggleFly(ctx.getSource(), ctx.getSource().getPlayerOrException()))))
                .then(Commands.argument("target", EntityArgument.player())
                    .requires(src -> src.hasPermission(2))
                    .executes(ctx -> showStatus(ctx.getSource(), EntityArgument.getPlayer(ctx, "target"))))
        );
    }

    private static int showStatus(CommandSourceStack source, ServerPlayer target) {
        int f = DivinityData.flags(target);
        long now = target.serverLevel().getGameTime();
        Rules.RuleParams params = FeastConfig.toParams();
        Rules.GearBonus gear = InfinityGear.bonus(target);
        float max = target.getMaxHealth();
        float cap = Rules.capacity(f, max, params, gear);
        float curShield = cap > 0f ? Math.min(DivinityData.shield(target), cap) : 0f;
        String cd = Rules.has(f, Rules.RETURN)
            ? Long.toString(Math.max(0L, (DivinityData.ready(target) - now + 19L) / 20L))
            : "—";

        if (source.getEntity() != target) {
            source.sendSuccess(() -> target.getDisplayName(), false);
        }
        source.sendSuccess(() -> Component.translatable(
            "feast.status",
            Rules.unlockedBaseCount(f),
            Rules.has(f, Rules.DIVINE) ? "✓" : "—",
            Math.round(max),
            Math.round(curShield),
            Math.round(cap),
            cd,
            gear.armorPieces()
        ), false);
        for (RegistryObject<Item> entry : Feast.ITEMS.getEntries()) {
            if (entry.get() instanceof DishItem dish) {
                boolean unlocked = Rules.isUnlocked(f, dish.power);
                source.sendSuccess(
                    () -> Component.literal(unlocked ? "✓ " : "· ").append(dish.getDescription()),
                    false
                );
            }
        }
        return 1;
    }

    private static int resetPlayer(CommandSourceStack source, ServerPlayer target, boolean explicitTarget) {
        DivinityData.reset(target);
        if (explicitTarget) {
            source.sendSuccess(() -> Component.translatable("feast.reset.other", target.getDisplayName()), true);
            if (source.getEntity() != target) {
                target.sendSystemMessage(Component.translatable("feast.reset.done"));
            }
        } else {
            source.sendSuccess(() -> Component.translatable("feast.reset.done"), true);
        }
        return 1;
    }

    private static int grantDish(CommandSourceStack source, ServerPlayer target, String dishName) {
        RegistryObject<Item> dishObj = findDish(dishName);
        if (dishObj == null || !(dishObj.get() instanceof DishItem dish)) {
            source.sendFailure(Component.translatable("feast.grant.invalid", dishName));
            return 0;
        }
        int old = DivinityData.flags(target);
        int f = old | dish.power;
        if (dish.power == Rules.ALL && Rules.has(old, Rules.LIFE) && !Rules.has(old, Rules.DIVINE) && FeastConfig.enableStackableHp()) {
            DivinityData.addExtraHp(target, FeastConfig.toParams().lifeBonusBase());
        }
        DivinityData.setFlags(target, f);
        if (!Rules.isUnlocked(old, dish.power) && Rules.hasClarity(dish.power)) {
            DivinityData.setAntiScareEnabled(target, true);
            if (AntiScareServer.isActive(target)) {
                SanityCompat.restoreFullSanity(target);
            }
        }
        DivinityData.applyHealth(target, f);
        target.setHealth(target.getMaxHealth());
        if (Rules.has(f, Rules.SHIELD)) {
            float cap = Rules.capacity(f, target.getMaxHealth(), FeastConfig.toParams(), InfinityGear.bonus(target));
            DivinityData.setShield(target, cap);
        }
        if ((dish.power & (Rules.LIFE | Rules.SHIELD | Rules.DIVINE)) != 0) {
            FeastEvents.applyVanillaAbsorption(target, Rules.has(f, Rules.DIVINE));
        }
        if (Rules.has(f, Rules.DIVINE)) {
            FeastEvents.applyDivineMobilityBuffs(target, f, InfinityGear.bonus(target));
        }
        DivinityData.saveHealth(target);
        FeastNetwork.sync(target, ClientDivinityState.EVENT_UNLOCK);
        source.sendSuccess(
            () -> Component.translatable("feast.grant.done", target.getDisplayName(), dish.getDescription()),
            true
        );
        return 1;
    }

    private static int queryAntiScare(CommandSourceStack source, ServerPlayer player) {
        if (!AntiScareServer.canToggle(player)) {
            source.sendSuccess(() -> Component.translatable("feast.antiscare.locked"), false);
            return 0;
        }
        boolean on = DivinityData.antiScareEnabled(player);
        source.sendSuccess(() -> Component.translatable(on ? "feast.antiscare.on" : "feast.antiscare.off"), false);
        return 1;
    }

    private static int setAntiScare(CommandSourceStack source, ServerPlayer player, boolean on) {
        if (!AntiScareServer.canToggle(player)) {
            source.sendFailure(Component.translatable("feast.antiscare.locked"));
            return 0;
        }
        DivinityData.setAntiScareEnabled(player, on);
        if (on && AntiScareServer.isActive(player)) {
            SanityCompat.restoreFullSanity(player);
        }
        FeastNetwork.sync(player, ClientDivinityState.EVENT_ANTISCARE_TOGGLE);
        source.sendSuccess(() -> Component.translatable(on ? "feast.antiscare.on" : "feast.antiscare.off"), false);
        return 1;
    }

    private static int queryRepel(CommandSourceStack source, ServerPlayer player) {
        if (!InterdictionField.hasCarrier(player)) {
            source.sendSuccess(() -> Component.translatable("feast.repel.locked"), false);
            return 0;
        }
        boolean on = DivinityData.repelEnabled(player);
        source.sendSuccess(() -> Component.translatable(on ? "feast.repel.on" : "feast.repel.off"), false);
        return 1;
    }

    private static int setRepel(CommandSourceStack source, ServerPlayer player, boolean on) {
        if (!InterdictionField.hasCarrier(player)) {
            source.sendFailure(Component.translatable("feast.repel.locked"));
            return 0;
        }
        DivinityData.setRepelEnabled(player, on);
        FeastNetwork.sync(player, ClientDivinityState.EVENT_REPEL_TOGGLE);
        source.sendSuccess(() -> Component.translatable(on ? "feast.repel.on" : "feast.repel.off"), false);
        return 1;
    }

    private static int toggleRepel(CommandSourceStack source, ServerPlayer player) {
        return setRepel(source, player, !DivinityData.repelEnabled(player));
    }

    private static int queryPierce(CommandSourceStack source, ServerPlayer player) {
        if (!FeastConfig.enableCapPierce() || !CapPierce.hasAccess(player)) {
            source.sendSuccess(() -> Component.translatable("feast.pierce.locked"), false);
            return 0;
        }
        boolean on = DivinityData.pierceEnabled(player);
        String mode = FeastConfig.capPierceMode();
        source.sendSuccess(() -> Component.translatable("feast.pierce.status", Component.translatable(on ? "feast.pierce.on" : "feast.pierce.off"), mode), false);
        return 1;
    }

    private static int setPierce(CommandSourceStack source, ServerPlayer player, boolean on) {
        if (!FeastConfig.enableCapPierce() || !CapPierce.hasAccess(player)) {
            source.sendFailure(Component.translatable("feast.pierce.locked"));
            return 0;
        }
        DivinityData.setPierceEnabled(player, on);
        FeastNetwork.sync(player, ClientDivinityState.EVENT_PIERCE_TOGGLE);
        source.sendSuccess(() -> Component.translatable(on ? "feast.pierce.on" : "feast.pierce.off"), false);
        return 1;
    }

    private static int togglePierce(CommandSourceStack source, ServerPlayer player) {
        return setPierce(source, player, !DivinityData.pierceEnabled(player));
    }

    private static int setPierceMode(CommandSourceStack source, String rawMode) {
        if (!FeastConfig.setCapPierceMode(rawMode)) {
            source.sendFailure(Component.translatable("feast.pierce.mode.invalid", rawMode));
            return 0;
        }
        String mode = FeastConfig.capPierceMode();
        source.sendSuccess(() -> Component.translatable("feast.pierce.mode.set", mode), true);
        return 1;
    }

    private static boolean hasFlyAccess(ServerPlayer player) {
        return FeastConfig.enableDivineFlight()
            && (Rules.has(DivinityData.flags(player), Rules.DIVINE) || InfinityGear.bonus(player).fullSet());
    }

    private static int queryFly(CommandSourceStack source, ServerPlayer player) {
        if (!hasFlyAccess(player)) {
            source.sendSuccess(() -> Component.translatable("feast.fly.locked"), false);
            return 0;
        }
        boolean on = DivinityData.flightEnabled(player);
        source.sendSuccess(() -> Component.translatable(on ? "feast.fly.on" : "feast.fly.off"), false);
        return 1;
    }

    private static int setFly(CommandSourceStack source, ServerPlayer player, boolean on) {
        if (!hasFlyAccess(player)) {
            source.sendFailure(Component.translatable("feast.fly.locked"));
            return 0;
        }
        DivinityData.setFlightEnabled(player, on);
        DivinityData.syncDivineFlight(player, DivinityData.flags(player));
        source.sendSuccess(() -> Component.translatable(on ? "feast.fly.on" : "feast.fly.off"), false);
        return 1;
    }

    private static int toggleFly(CommandSourceStack source, ServerPlayer player) {
        return setFly(source, player, !DivinityData.flightEnabled(player));
    }

    @javax.annotation.Nullable
    private static RegistryObject<Item> findDish(String name) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "world_fruit" -> Feast.WORLD_FRUIT;
            case "star_cake" -> Feast.STAR_CAKE;
            case "horizon_coffee" -> Feast.HORIZON_COFFEE;
            case "yesterday_wine" -> Feast.YESTERDAY_WINE;
            case "clarity_tea" -> Feast.CLARITY_TEA;
            case "origin_feast" -> Feast.ORIGIN_FEAST;
            default -> null;
        };
    }
}

package local.feast;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;

public final class FeastClient {
    private static final int PANEL_W = 138;
    private static final int PAD_X = 6;
    private static final int PAD_Y = 5;
    private static final int BAR_H = 4;
    private static final int SHIELD_ROW_H = 14;
    private static final int TEXT_ROW_H = 9;
    private static final int ROW_GAP = 3;

    private static final int BG_COLOR = 0xB80F172A;
    private static final int BORDER_NORMAL = 0xC038BDF8;
    private static final int BORDER_DIVINE = 0xE0F5C542;
    private static final int BORDER_FLASH = 0xF0FFFFFF;
    private static final int BORDER_BROKEN = 0xF0EF4444;
    private static final int BORDER_BROKEN_DIM = 0xD0991B1B;

    private static final int BAR_TRACK = 0xFF1E293B;
    private static final int BAR_NORMAL_TOP = 0xFF38BDF8;
    private static final int BAR_NORMAL_BOTTOM = 0xFF0284C7;
    private static final int BAR_NORMAL_HIGHLIGHT = 0xFFBAE6FD;
    private static final int BAR_DIVINE_TOP = 0xFF818CF8;
    private static final int BAR_DIVINE_BOTTOM = 0xFF60A5FA;
    private static final int BAR_DIVINE_HIGHLIGHT = 0xFFFBBF24;

    private static final String[] EXTERNAL_HEALTH_BAR_MODS = {
        "colorfulhearts", "overflowingbars", "mantle", "classicbar", "rpg_hud", "betterhealthbar"
    };
    private static Boolean externalHealthBarDetected;

    private static boolean hasExternalHealthBarMod() {
        if (externalHealthBarDetected != null) return externalHealthBarDetected;
        boolean found = false;
        ModList modList = ModList.get();
        if (modList != null) {
            for (String modId : EXTERNAL_HEALTH_BAR_MODS) {
                if (modList.isLoaded(modId)) {
                    found = true;
                    break;
                }
            }
        }
        externalHealthBarDetected = found;
        return found;
    }

    private static void renderCompactHealthBar(PoseStack poseStack, Minecraft mc, ForgeGui gui, int screenWidth, int screenHeight) {
        var player = mc.player;
        if (player == null) return;
        float maxHp = Math.max(1f, player.getMaxHealth());
        float hp = Math.max(0f, Math.min(maxHp, player.getHealth()));
        float abs = Math.max(0f, player.getAbsorptionAmount());

        int w = 81;
        int h = 9;
        int x = screenWidth / 2 - 91;
        int y = screenHeight - gui.leftHeight;
        gui.leftHeight += 10;

        int borderColor;
        if (player.hurtTime > 0) {
            borderColor = BORDER_FLASH;
        } else if (Rules.has(ClientDivinityState.flags(), Rules.DIVINE)) {
            borderColor = BORDER_DIVINE;
        } else {
            borderColor = 0xD038BDF8;
        }

        GuiComponent.fill(poseStack, x, y, x + w, y + h, 0xCC0F172A);
        GuiComponent.fill(poseStack, x, y, x + w, y + 1, borderColor);
        GuiComponent.fill(poseStack, x, y + h - 1, x + w, y + h, borderColor);
        GuiComponent.fill(poseStack, x, y + 1, x + 1, y + h - 1, borderColor);
        GuiComponent.fill(poseStack, x + w - 1, y + 1, x + w, y + h - 1, borderColor);

        int innerX = x + 1;
        int innerY = y + 1;
        int innerW = w - 2;
        int innerH = h - 2;
        int fillW = Math.round(innerW * Math.max(0f, Math.min(1f, hp / maxHp)));
        if (fillW > 0) {
            int top = 0xFFEF4444;
            int bottom = 0xFFB91C1C;
            if (player.hasEffect(MobEffects.WITHER)) {
                top = 0xFF7E22CE;
                bottom = 0xFF4C1D95;
            } else if (player.hasEffect(MobEffects.POISON)) {
                top = 0xFF84CC16;
                bottom = 0xFF4D7C0F;
            } else if (player.isFullyFrozen()) {
                top = 0xFF38BDF8;
                bottom = 0xFF0369A1;
            }
            fillBarGradient(poseStack, innerX, innerY, innerX + fillW, innerY + innerH, top, bottom);
        }
        if (abs > 0.01f) {
            int absW = Math.max(1, Math.round(innerW * Math.min(1f, abs / 20f)));
            GuiComponent.fill(poseStack, innerX, innerY + innerH - 2, innerX + absW, innerY + innerH, 0xFFFACC15);
        }

        Font font = mc.font;
        String label = Rules.formatHealthLabel(hp, maxHp, abs);
        int tw = font.width(label);
        float scale = Math.min(0.75f, (innerW - 4f) / Math.max(1f, tw));
        float drawW = tw * scale;
        float drawX = x + (w - drawW) * 0.5f;
        float drawY = y + (h - font.lineHeight * scale) * 0.5f + 0.5f;
        poseStack.pushPose();
        poseStack.translate(drawX, drawY, 0f);
        poseStack.scale(scale, scale, 1f);
        font.drawShadow(poseStack, label, 0, 0, 0xFFFFFFFF);
        poseStack.popPose();
    }

    public static final KeyMapping TOGGLE_REPEL_KEY = new KeyMapping(
        "key.infinitefeast.toggle_repel",
        GLFW.GLFW_KEY_G,
        "key.categories.infinitefeast"
    );

    public static final KeyMapping TOGGLE_PIERCE_KEY = new KeyMapping(
        "key.infinitefeast.toggle_pierce",
        GLFW.GLFW_KEY_H,
        "key.categories.infinitefeast"
    );

    private FeastClient() {}

    private static void toggleRepel(Minecraft mc) {
        if (mc == null || mc.player == null) return;
        if (!ClientDivinityState.hasRepelAccess()) {
            mc.player.displayClientMessage(Component.translatable("feast.repel.locked"), true);
            return;
        }
        boolean next = !ClientDivinityState.repelEnabled();
        ClientDivinityState.setRepelEnabled(next);
        FeastNetwork.sendRepelToggle(next);
        mc.player.displayClientMessage(Component.translatable(next ? "feast.repel.on" : "feast.repel.off"), true);
        if (FeastConfig.playFeedbackSounds()) {
            mc.player.playSound(SoundEvents.LEVER_CLICK, 0.4f, next ? 1.25f : 0.85f);
        }
    }

    private static void togglePierce(Minecraft mc) {
        if (mc == null || mc.player == null) return;
        if (!ClientDivinityState.hasPierceAccess()) {
            mc.player.displayClientMessage(Component.translatable("feast.pierce.locked"), true);
            return;
        }
        boolean next = !ClientDivinityState.pierceEnabled();
        ClientDivinityState.setPierceEnabled(next);
        FeastNetwork.sendPierceToggle(next);
        mc.player.displayClientMessage(Component.translatable(next ? "feast.pierce.on" : "feast.pierce.off"), true);
        if (FeastConfig.playFeedbackSounds()) {
            mc.player.playSound(SoundEvents.LEVER_CLICK, 0.4f, next ? 1.4f : 0.75f);
        }
    }

    public static void onSyncEvent(FeastNetwork.SyncDivinityPacket msg) {
        if (msg == null) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        byte event = msg.eventType();
        if (FeastConfig.playFeedbackSounds()) {
            switch (event) {
                case ClientDivinityState.EVENT_SHIELD_HIT ->
                    mc.player.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.45f, 1.35f);
                case ClientDivinityState.EVENT_SHIELD_BREAK ->
                    mc.player.playSound(SoundEvents.SHIELD_BREAK, 0.9f, 0.85f);
                case ClientDivinityState.EVENT_SHIELD_FULL ->
                    mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.55f, 1.4f);
                case ClientDivinityState.EVENT_REVIVE ->
                    mc.player.playSound(SoundEvents.TOTEM_USE, 0.9f, 1.0f);
                case ClientDivinityState.EVENT_ANTISCARE_TOGGLE -> {}
                case ClientDivinityState.EVENT_REPEL_TOGGLE -> {}
                case ClientDivinityState.EVENT_PIERCE_TOGGLE -> {}
                case ClientDivinityState.EVENT_SHIELD_BLOCK_WAVE ->
                    mc.player.playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.7f, 1.35f);
                default -> {}
            }
        }

        if (event == ClientDivinityState.EVENT_REVIVE && FeastConfig.showReviveItemActivation()) {
            ItemStack icon = new ItemStack(msg.divineRevive() ? Feast.ORIGIN_FEAST.get() : Feast.YESTERDAY_WINE.get());
            mc.gameRenderer.displayItemActivation(icon);
        }
    }

    private static void renderHud(ForgeGui gui, PoseStack gfx, float partialTick, int screenWidth, int screenHeight) {
        if (!FeastConfig.showHud()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.player.isSpectator()) return;

        int flags = ClientDivinityState.flags();
        float cap = ClientDivinityState.capacity();
        float shield = ClientDivinityState.shield();
        int reviveCd = ClientDivinityState.reviveCdTicks();
        int grace = ClientDivinityState.graceTicks();
        int flash = ClientDivinityState.shieldFlashTicks();
        int brokenFlash = ClientDivinityState.shieldBrokenFlashTicks();

        boolean hasShield = Rules.has(flags, Rules.SHIELD) && cap > 0f;
        boolean hasReturn = Rules.has(flags, Rules.RETURN);
        int gear = ClientDivinityState.gearPieces();
        boolean hasGear = gear > 0;
        boolean hasClarity = ClientDivinityState.hasClarityAccess();
        boolean hasRepel = ClientDivinityState.hasRepelAccess();
        boolean hasPierce = ClientDivinityState.hasPierceAccess();
        if (!hasShield && !hasReturn && !hasGear && !hasClarity && !hasRepel && !hasPierce) return;

        boolean shieldFull = !hasShield || shield >= cap - 0.01f;
        if (FeastConfig.hideHudWhenIdle() && shieldFull && reviveCd == 0 && grace == 0 && flash == 0 && brokenFlash == 0) {
            return;
        }

        boolean divine = Rules.has(flags, Rules.DIVINE);
        int rows = 0;
        int contentH = 0;
        if (hasShield) {
            contentH += SHIELD_ROW_H;
            rows++;
        }
        if (hasReturn) {
            if (rows > 0) contentH += ROW_GAP;
            contentH += TEXT_ROW_H;
            rows++;
        }
        if (hasGear) {
            if (rows > 0) contentH += ROW_GAP;
            contentH += TEXT_ROW_H;
            rows++;
        }
        if (hasClarity) {
            if (rows > 0) contentH += ROW_GAP;
            contentH += TEXT_ROW_H;
            rows++;
        }
        if (hasRepel) {
            if (rows > 0) contentH += ROW_GAP;
            contentH += TEXT_ROW_H;
            rows++;
        }
        if (hasPierce) {
            if (rows > 0) contentH += ROW_GAP;
            contentH += TEXT_ROW_H;
        }

        int h = PAD_Y * 2 + contentH;
        int x = 10 + FeastConfig.hudOffsetX();
        boolean overlapsHotbar = (x + PANEL_W) > (screenWidth / 2 - 122);
        int baseBottom = overlapsHotbar ? 28 : 10;
        int y = screenHeight - baseBottom - h + FeastConfig.hudOffsetY();

        int borderColor;
        if (brokenFlash > 0) {
            borderColor = (brokenFlash / 3) % 2 == 0 ? BORDER_BROKEN : BORDER_BROKEN_DIM;
        } else if (flash > 0) {
            borderColor = BORDER_FLASH;
        } else if (divine) {
            borderColor = BORDER_DIVINE;
        } else {
            borderColor = BORDER_NORMAL;
        }

        GuiComponent.fill(gfx, x + 1, y + 1, x + PANEL_W - 1, y + h - 1, BG_COLOR);
        if (brokenFlash > 0) {
            GuiComponent.fill(gfx, x + 1, y + 1, x + PANEL_W - 1, y + h - 1, 0x26EF4444);
        } else if (flash > 0) {
            GuiComponent.fill(gfx, x + 1, y + 1, x + PANEL_W - 1, y + h - 1, 0x22FFFFFF);
        }
        GuiComponent.fill(gfx, x, y, x + PANEL_W, y + 1, borderColor);
        GuiComponent.fill(gfx, x, y + h - 1, x + PANEL_W, y + h, borderColor);
        GuiComponent.fill(gfx, x, y + 1, x + 1, y + h - 1, borderColor);
        GuiComponent.fill(gfx, x + PANEL_W - 1, y + 1, x + PANEL_W, y + h - 1, borderColor);

        Font font = mc.font;
        int innerX = x + PAD_X;
        int innerW = PANEL_W - PAD_X * 2;
        int curY = y + PAD_Y;
        boolean drawnAny = false;

        if (hasShield) {
            float displayShield = Math.max(0f, Math.min(shield, cap));
            Component shieldText = Component.translatable(
                "feast.hud.shield",
                Math.round(displayShield),
                Math.round(cap)
            );
            int labelColor = brokenFlash > 0 ? 0xFFFCA5A5 : (divine ? 0xFFFDE68A : 0xFFE0F2FE);
            drawFitString(gfx, font, shieldText, innerX, curY, innerW, labelColor);

            int barY = curY + 10;
            GuiComponent.fill(gfx, innerX, barY, innerX + innerW, barY + BAR_H, BAR_TRACK);
            float ratio = Math.max(0f, Math.min(1f, displayShield / cap));
            int fillW = Math.round(innerW * ratio);
            if (fillW > 0) {
                int top = divine ? BAR_DIVINE_TOP : BAR_NORMAL_TOP;
                int bottom = divine ? BAR_DIVINE_BOTTOM : BAR_NORMAL_BOTTOM;
                int highlight = divine ? BAR_DIVINE_HIGHLIGHT : BAR_NORMAL_HIGHLIGHT;
                fillBarGradient(gfx, innerX, barY, innerX + fillW, barY + BAR_H, top, bottom);
                int accentW = Math.min(divine ? 4 : 2, fillW);
                GuiComponent.fill(gfx, innerX, barY, innerX + accentW, barY + BAR_H, highlight);
                if (flash > 0) {
                    GuiComponent.fill(gfx, innerX, barY, innerX + fillW, barY + BAR_H, 0x66FFFFFF);
                }
            }
            curY += SHIELD_ROW_H;
            drawnAny = true;
        }

        if (hasReturn) {
            if (drawnAny) curY += ROW_GAP;
            Component statusText;
            int statusColor;
            if (grace > 0) {
                statusText = Component.translatable("feast.hud.grace", String.format(Locale.ROOT, "%.1f", Math.max(0.1f, grace / 20.0f)));
                statusColor = 0xFFF5C542;
            } else if (reviveCd > 0) {
                statusText = Component.translatable("feast.hud.cd", (reviveCd + 19) / 20);
                statusColor = 0xFFFBBF24;
            } else {
                statusText = Component.translatable("feast.hud.ready");
                statusColor = 0xFF34D399;
            }
            GuiComponent.fill(gfx, innerX, curY + 2, innerX + 4, curY + 6, statusColor);
            drawFitString(gfx, font, statusText, innerX + 7, curY, innerW - 7, statusColor);
            curY += TEXT_ROW_H;
            drawnAny = true;
        }

        if (hasGear) {
            if (drawnAny) curY += ROW_GAP;
            boolean full = gear >= 4;
            int gearColor = full ? 0xFFFDE047 : 0xFFC4B5FD;
            Component gearText = Component.translatable("feast.hud.resonance", gear);
            int pipsW = 4 * 3 + 3 * 2;
            drawFitString(gfx, font, gearText, innerX, curY, innerW - pipsW - 4, gearColor);
            int pipX = innerX + innerW - pipsW;
            int activePip = full ? 0xFFFBBF24 : 0xFFA78BFA;
            for (int i = 0; i < 4; i++) {
                int px = pipX + i * 5;
                GuiComponent.fill(gfx, px, curY + 2, px + 3, curY + 6, i < gear ? activePip : 0xFF334155);
            }
            curY += TEXT_ROW_H;
            drawnAny = true;
        }

        if (hasClarity) {
            if (drawnAny) curY += ROW_GAP;
            boolean active = ClientDivinityState.isAntiScareActive();
            int clarityColor = active ? 0xFF34D399 : 0xFF94A3B8;
            Component clarityText = Component.translatable(active ? "feast.hud.antiscare.on" : "feast.hud.antiscare.off");
            GuiComponent.fill(gfx, innerX, curY + 2, innerX + 4, curY + 6, clarityColor);
            drawFitString(gfx, font, clarityText, innerX + 7, curY, innerW - 7, clarityColor);
            curY += TEXT_ROW_H;
            drawnAny = true;
        }

        if (hasRepel) {
            if (drawnAny) curY += ROW_GAP;
            boolean active = ClientDivinityState.isRepelActive();
            int repelColor = active ? 0xFF38BDF8 : 0xFF94A3B8;
            Component repelText = Component.translatable(active ? "feast.hud.repel.on" : "feast.hud.repel.off");
            GuiComponent.fill(gfx, innerX, curY + 2, innerX + 4, curY + 6, repelColor);
            drawFitString(gfx, font, repelText, innerX + 7, curY, innerW - 7, repelColor);
            curY += TEXT_ROW_H;
            drawnAny = true;
        }

        if (hasPierce) {
            if (drawnAny) curY += ROW_GAP;
            boolean active = ClientDivinityState.isPierceActive();
            int pierceColor = active ? 0xFFFB7185 : 0xFF94A3B8;
            Component pierceText = Component.translatable(active ? "feast.hud.pierce.on" : "feast.hud.pierce.off");
            GuiComponent.fill(gfx, innerX, curY + 2, innerX + 4, curY + 6, pierceColor);
            drawFitString(gfx, font, pierceText, innerX + 7, curY, innerW - 7, pierceColor);
        }
    }

    private static void fillBarGradient(PoseStack poseStack, int x1, int y1, int x2, int y2, int top, int bottom) {
        int mid = y1 + (y2 - y1) / 2;
        GuiComponent.fill(poseStack, x1, y1, x2, mid, top);
        GuiComponent.fill(poseStack, x1, mid, x2, y2, bottom);
    }

    private static void drawFitString(PoseStack poseStack, Font font, Component text, int x, int y, int maxW, int color) {
        int width = font.width(text);
        if (width <= maxW || width <= 0 || maxW <= 0) {
            font.drawShadow(poseStack, text, x, y, color);
            return;
        }
        float scale = (float) maxW / (float) width;
        poseStack.pushPose();
        poseStack.translate(x, y, 0);
        poseStack.scale(scale, scale, 1f);
        font.drawShadow(poseStack, text, 0, 0, color);
        poseStack.popPose();
    }

    @Mod.EventBusSubscriber(modid = Feast.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBusEvents {
        private ModBusEvents() {}

        @SubscribeEvent
        public static void onRegisterOverlays(RegisterGuiOverlaysEvent e) {
            e.registerAboveAll("divinity_hud", FeastClient::renderHud);
        }

        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent e) {
            e.register(TOGGLE_REPEL_KEY);
            e.register(TOGGLE_PIERCE_KEY);
        }

        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent e) {
            e.enqueueWork(() -> ItemProperties.register(
                Feast.INFINITY_SHIELD.get(),
                Feast.rl("minecraft", "blocking"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1.0F : 0.0F
            ));
        }
    }

    @Mod.EventBusSubscriber(modid = Feast.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ForgeBusEvents {
        private ForgeBusEvents() {}

        @SubscribeEvent(priority = EventPriority.HIGH)
        public static void onRenderHealthOverlay(RenderGuiOverlayEvent.Pre e) {
            if (!FeastConfig.compactHealthBar() || hasExternalHealthBarMod()) return;
            if (e.getOverlay() == null || !VanillaGuiOverlay.PLAYER_HEALTH.id().equals(e.getOverlay().id())) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.options.hideGui || mc.player == null || mc.gameMode == null || !mc.gameMode.canHurtPlayer()) return;
            if (mc.player.getMaxHealth() <= FeastConfig.compactHealthThreshold()) return;
            if (!(mc.gui instanceof ForgeGui forgeGui)) return;
            e.setCanceled(true);
            renderCompactHealthBar(e.getPoseStack(), mc, forgeGui, e.getWindow().getGuiScaledWidth(), e.getWindow().getGuiScaledHeight());
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                while (TOGGLE_REPEL_KEY.consumeClick()) {
                    toggleRepel(mc);
                }
                while (TOGGLE_PIERCE_KEY.consumeClick()) {
                    togglePierce(mc);
                }
                if (!mc.isPaused()) {
                    ClientDivinityState.tickDown();
                }
            }
        }

        @SubscribeEvent
        public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut e) {
            ClientDivinityState.clear();
        }

        @SubscribeEvent
        public static void onItemTooltip(ItemTooltipEvent e) {
            ItemStack stack = e.getItemStack();
            if (stack.isEmpty()) return;
            boolean builtInSword = InfinityGear.isBuiltInSword(stack);
            boolean builtInArmor = stack.getItem() instanceof InfinityArmorItem;
            if (!builtInSword && !builtInArmor && !FeastConfig.enableInfinityGearUpgrade()) {
                return;
            }
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
            if (id == null) return;

            boolean isSword = builtInSword || id.equals(InfinityGear.SWORD_ID);
            String armorKey = null;
            if (!isSword) {
                if (InfinityGear.isInfinityHelmet(stack)) {
                    armorKey = "feast.gear.helmet";
                } else if (InfinityGear.isInfinityChestplate(stack)) {
                    armorKey = "feast.gear.chestplate";
                } else if (InfinityGear.isInfinityLeggings(stack)) {
                    armorKey = "feast.gear.leggings";
                } else if (InfinityGear.isInfinityBoots(stack)) {
                    armorKey = "feast.gear.boots";
                } else {
                    return;
                }
            }

            List<Component> tooltip = e.getToolTip();
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("feast.gear.header").withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            if (isSword) {
                tooltip.add(Component.translatable("feast.gear.sword.0").withStyle(ChatFormatting.AQUA));
                tooltip.add(Component.translatable("feast.gear.sword.1").withStyle(ChatFormatting.AQUA));
                tooltip.add(Component.translatable("feast.gear.sword.2").withStyle(ChatFormatting.LIGHT_PURPLE));
            } else {
                tooltip.add(Component.translatable(armorKey).withStyle(ChatFormatting.AQUA));
                int equipped = e.getEntity() != null
                    ? InfinityGear.countEquippedPieces(e.getEntity())
                    : ClientDivinityState.gearPieces();
                boolean full = equipped >= 4;
                tooltip.add(Component.translatable("feast.gear.set", equipped).withStyle(full ? ChatFormatting.GOLD : ChatFormatting.YELLOW));
                if (full) {
                    tooltip.add(Component.translatable("feast.gear.full").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                }
            }
        }
    }
}

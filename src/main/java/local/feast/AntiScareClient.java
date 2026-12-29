package local.feast;

import com.mojang.logging.LogUtils;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import javax.annotation.Nullable;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.client.resources.sounds.Sound;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.resources.sounds.TickableSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.client.sounds.WeighedSoundEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterClientCommandsEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.client.event.sound.PlaySoundEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.EventBus;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;

public final class AntiScareClient {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm:ss", Locale.ROOT);
    private static final int MAX_AUDIT_ENTRIES = 64;
    private static final int AUDIT_DISPLAY_COUNT = 20;
    private static final long GATE_LOG_INTERVAL_TICKS = 20L;
    private static final long SOUND_OBSERVE_INTERVAL_TICKS = 100L;
    private static final float LOUD_SOUND_OBSERVE_THRESHOLD = 1.5f;
    private static final double MAX_FOV_DELTA_PER_FRAME = 25.0;
    private static final float MIN_ROLL_ZERO_THRESHOLD = 0.5f;

    public static final KeyMapping TOGGLE_KEY = new KeyMapping(
        "key.infinitefeast.toggle_antiscare",
        GLFW.GLFW_KEY_K,
        "key.categories.infinitefeast"
    );

    private static final Object AUDIT_LOCK = new Object();
    private static final Deque<String> AUDIT_LOG = new ArrayDeque<>(MAX_AUDIT_ENTRIES);
    private static final AtomicInteger GATED_COUNT = new AtomicInteger();
    private static final AtomicInteger BLOCKED_TOTAL = new AtomicInteger();
    private static final Map<String, Long> LAST_GATE_LOG_TICK = new ConcurrentHashMap<>();
    private static final Map<String, Long> LAST_OBSERVED_SOUND_TICK = new ConcurrentHashMap<>();

    private static volatile long clientTick;
    private static final TitleShield TITLES = new TitleShield();
    private static boolean gateError;
    private static long lastTitleLog = -20L;
    private static double lastFov = -1.0;

    private AntiScareClient() {}

    public static int gatedCount() {
        return GATED_COUNT.get();
    }

    public static int blockedTotal() {
        return BLOCKED_TOTAL.get();
    }

    public static void toggleAntiScare(Minecraft mc) {
        if (mc == null) return;
        if (!ClientDivinityState.hasClarityAccess()) {
            sendActionBar(mc, Component.translatable("feast.antiscare.locked"));
            return;
        }
        boolean next = !ClientDivinityState.antiScareEnabled();
        ClientDivinityState.setAntiScareEnabled(next);
        FeastNetwork.sendAntiScareToggle(next);
        sendActionBar(mc, Component.translatable(next ? "feast.antiscare.on" : "feast.antiscare.off"));
    }

    private static boolean setAntiScare(CommandSourceStack source, boolean enabled) {
        Minecraft mc = Minecraft.getInstance();
        if (!ClientDivinityState.hasClarityAccess()) {
            Component locked = Component.translatable("feast.antiscare.locked");
            source.sendFailure(locked);
            sendActionBar(mc, locked);
            return false;
        }
        ClientDivinityState.setAntiScareEnabled(enabled);
        FeastNetwork.sendAntiScareToggle(enabled);
        Component msg = Component.translatable(enabled ? "feast.antiscare.on" : "feast.antiscare.off");
        source.sendSuccess(() -> msg, false);
        sendActionBar(mc, msg);
        return true;
    }

    private static void sendActionBar(Minecraft mc, Component message) {
        if (mc != null && mc.player != null) {
            mc.player.displayClientMessage(message, true);
        }
    }

    private static void record(String tag, String target, String note) {
        String entry = String.format(
            Locale.ROOT,
            "[%s] [%s] %s - %s",
            LocalTime.now().format(TIME_FMT),
            tag,
            target,
            note
        );
        synchronized (AUDIT_LOCK) {
            while (AUDIT_LOG.size() >= MAX_AUDIT_ENTRIES) {
                AUDIT_LOG.pollFirst();
            }
            AUDIT_LOG.addLast(entry);
        }
    }

    private static void recordGateBlocked(String prefix) {
        long now = clientTick;
        Long prev = LAST_GATE_LOG_TICK.get(prefix);
        if (prev != null && now - prev < GATE_LOG_INTERVAL_TICKS) {
            return;
        }
        LAST_GATE_LOG_TICK.put(prefix, now);
        record("GATE_BLOCKED", prefix, "已拦截渲染监听");
    }

    private static void recordObservedSound(String id, SoundSource source, float volume) {
        long now = clientTick;
        Long prev = LAST_OBSERVED_SOUND_TICK.get(id);
        if (prev != null && now - prev < SOUND_OBSERVE_INTERVAL_TICKS) {
            return;
        }
        if (LAST_OBSERVED_SOUND_TICK.size() > 256) {
            LAST_OBSERVED_SOUND_TICK.clear();
        }
        LAST_OBSERVED_SOUND_TICK.put(id, now);
        record(
            "SOUND_OBSERVE",
            id + " [" + source.getName() + "] vol=" + String.format(Locale.ROOT, "%.2f", volume),
            "未拦截高音量观察"
        );
    }

    private static List<String> recentAuditEntries() {
        synchronized (AUDIT_LOCK) {
            if (AUDIT_LOG.isEmpty()) {
                return List.of();
            }
            List<String> all = new ArrayList<>(AUDIT_LOG);
            int from = Math.max(0, all.size() - AUDIT_DISPLAY_COUNT);
            return all.subList(from, all.size());
        }
    }

    private static void clearAudit() {
        synchronized (AUDIT_LOCK) {
            AUDIT_LOG.clear();
        }
        BLOCKED_TOTAL.set(0);
        LAST_GATE_LOG_TICK.clear();
        LAST_OBSERVED_SOUND_TICK.clear();
    }

    @Nullable
    private static String matchRenderPrefix(String desc) {
        return ScareRules.matchRenderListener(
            desc,
            FeastConfig.blockedRenderListenerPrefixes(),
            FeastConfig.enableClientGenericAntiScareHeuristics()
        );
    }

    private static float safeVolume(SoundInstance sound) {
        try {
            return sound.getVolume();
        } catch (Throwable ignored) {
            return Float.NaN;
        }
    }

    private static boolean isClampableSource(@Nullable SoundSource source) {
        return source == SoundSource.HOSTILE
            || source == SoundSource.AMBIENT
            || source == SoundSource.MASTER
            || source == SoundSource.NEUTRAL
            || source == SoundSource.RECORDS
            || source == SoundSource.MUSIC
            || source == SoundSource.VOICE
            || source == SoundSource.BLOCKS;
    }

    private static SoundInstance wrapClamped(SoundInstance sound, float maxVolume) {
        if (sound instanceof TickableSoundInstance tickable) {
            return new ClampedTickableSoundInstance(tickable, maxVolume);
        }
        return new ClampedSoundInstance(sound, maxVolume);
    }

    private static void installRenderListenerGates() {
        if (!(MinecraftForge.EVENT_BUS instanceof EventBus eb)) {
            gateError = true;
            record("GATE_ERROR", "EventBus", "当前事件总线不支持监听器拦截");
            return;
        }
        try {
            int busId = RenderGate.busId(eb);

            Class<?>[] targets = new Class<?>[] {
                RenderGuiEvent.Pre.class,
                RenderGuiEvent.Post.class,
                ScreenEvent.Render.Pre.class,
                ScreenEvent.Render.Post.class,
                ViewportEvent.ComputeCameraAngles.class,
                ViewportEvent.ComputeFov.class
            };

            for (Class<?> eventClass : targets) {
                gateEventListeners(busId, eventClass);
            }
        } catch (Throwable t) {
            gateError = true;
            LOGGER.warn("[InfiniteFeast] Failed to install render listener gates", t);
            record("GATE_ERROR", t.getClass().getSimpleName(), "反射挂载失败，已安全跳过");
        }
    }

    private static void gateEventListeners(int busId, Class<?> eventClass) {
        try {
            boolean isViewport = ViewportEvent.class.isAssignableFrom(eventClass);
            RenderGate.install(busId, eventClass, AntiScareClient::matchRenderPrefix,
                prefix -> ClientDivinityState.isAntiScareActive()
                    && (isViewport ? FeastConfig.enableCameraStabilizer() : FeastConfig.enableOverlayShield()),
                prefix -> {
                    GATED_COUNT.incrementAndGet();
                    record("GATE_INSTALLED", prefix, "已挂载门控");
                }, prefix -> {
                    BLOCKED_TOTAL.incrementAndGet();
                    recordGateBlocked(prefix);
                });
        } catch (Throwable t) {
            gateError = true;
            record("GATE_ERROR", eventClass.getSimpleName(), t.getClass().getSimpleName());
            LOGGER.warn("[InfiniteFeast] Failed to gate listeners for {}", eventClass.getName(), t);
        }
    }

    private static int showStatus(CommandSourceStack source) {
        boolean active = ClientDivinityState.isAntiScareActive();
        boolean switchOn = ClientDivinityState.antiScareEnabled();
        boolean access = ClientDivinityState.hasClarityAccess();
        boolean master = ClientDivinityState.serverMaster();
        String msg = String.format(
            Locale.ROOT,
            "AntiScare: %s | 开关=%s | 资格=%s | 总配置=%s | 通用启发式=%s | 恐怖全静音=%s | 音效=%s(≤%.2f) | 遮罩=%s | 镜头=%s | 滤镜=%s | 门控=%d | 累计拦截=%d",
            active ? "ON" : "OFF",
            switchOn ? "开" : "关",
            access ? "已解锁" : "未解锁",
            master ? "开" : "关",
            FeastConfig.enableClientGenericAntiScareHeuristics() ? "开" : "关",
            FeastConfig.muteAllHorrorModAudio() ? "开" : "关",
            FeastConfig.enableSoundShield() ? "开" : "关",
            FeastConfig.maxHostileSoundVolume(),
            FeastConfig.enableOverlayShield() ? "开" : "关",
            FeastConfig.enableCameraStabilizer() ? "开" : "关",
            FeastConfig.enablePostShaderShutdown() ? "开" : "关",
            gatedCount(),
            blockedTotal()
        );
        source.sendSuccess(() -> Component.literal(msg + " | 标题=" + (TITLES.disabled() ? "读取失败" : "待命")
            + " | 渲染监听=" + (gateError ? "异常" : gatedCount() == 0 ? "无匹配" : "已挂载")), false);
        return 1;
    }

    private static int showAudit(CommandSourceStack source) {
        List<String> entries = recentAuditEntries();
        if (entries.isEmpty()) {
            source.sendSuccess(() -> Component.literal("[AntiScare] 暂无审计日志"), false);
            return 1;
        }
        source.sendSuccess(
            () -> Component.literal("[AntiScare] 最近 " + entries.size() + " 条审计日志 (累计拦截=" + blockedTotal() + "):"),
            false
        );
        for (String entry : entries) {
            source.sendSuccess(() -> Component.literal(entry), false);
        }
        return entries.size();
    }

    private static class ClampedSoundInstance implements SoundInstance {
        private final SoundInstance delegate;
        private final float maxVolume;
        private boolean evaluated;

        ClampedSoundInstance(SoundInstance delegate, float maxVolume) {
            this.delegate = delegate;
            this.maxVolume = Math.max(0f, maxVolume);
        }

        @Override
        public ResourceLocation getLocation() {
            return delegate.getLocation();
        }

        @Nullable
        @Override
        public WeighedSoundEvents resolve(SoundManager soundManager) {
            return delegate.resolve(soundManager);
        }

        @Override
        public Sound getSound() {
            return delegate.getSound();
        }

        @Override
        public SoundSource getSource() {
            return delegate.getSource();
        }

        @Override
        public boolean isLooping() {
            return delegate.isLooping();
        }

        @Override
        public boolean isRelative() {
            return delegate.isRelative();
        }

        @Override
        public int getDelay() {
            return delegate.getDelay();
        }

        @Override
        public float getVolume() {
            float raw = safeVolume(delegate);
            if (!Float.isFinite(raw)) {
                return maxVolume;
            }
            if (!evaluated && raw > maxVolume) {
                evaluated = true;
                ResourceLocation loc = delegate.getLocation();
                String id = loc != null ? loc.toString().toLowerCase(Locale.ROOT) : "unknown";
                BLOCKED_TOTAL.incrementAndGet();
                record("SOUND_CLAMPED", id + String.format(Locale.ROOT, " (%.2f→%.2f)", raw, maxVolume), "已压限");
            }
            return Math.min(raw, maxVolume);
        }

        @Override
        public float getPitch() {
            return delegate.getPitch();
        }

        @Override
        public double getX() {
            return delegate.getX();
        }

        @Override
        public double getY() {
            return delegate.getY();
        }

        @Override
        public double getZ() {
            return delegate.getZ();
        }

        @Override
        public Attenuation getAttenuation() {
            return delegate.getAttenuation();
        }

        @Override
        public boolean canStartSilent() {
            return delegate.canStartSilent();
        }

        @Override
        public boolean canPlaySound() {
            return delegate.canPlaySound();
        }
    }

    private static final class ClampedTickableSoundInstance extends ClampedSoundInstance implements TickableSoundInstance {
        private final TickableSoundInstance tickableDelegate;

        ClampedTickableSoundInstance(TickableSoundInstance delegate, float maxVolume) {
            super(delegate, maxVolume);
            this.tickableDelegate = delegate;
        }

        @Override
        public boolean isStopped() {
            return tickableDelegate.isStopped();
        }

        @Override
        public void tick() {
            tickableDelegate.tick();
        }
    }

    @Mod.EventBusSubscriber(modid = Feast.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModBusEvents {
        private ModBusEvents() {}

        @SubscribeEvent
        public static void onRegisterKeyMappings(RegisterKeyMappingsEvent e) {
            e.register(TOGGLE_KEY);
        }

        @SubscribeEvent
        public static void onLoadComplete(FMLLoadCompleteEvent e) {
            e.enqueueWork(AntiScareClient::installRenderListenerGates);
        }
    }

    @Mod.EventBusSubscriber(modid = Feast.ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
    public static final class ForgeBusEvents {
        private ForgeBusEvents() {}

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onPlaySound(PlaySoundEvent e) {
            if (!ClientDivinityState.isAntiScareActive() || !FeastConfig.enableSoundShield()) {
                return;
            }
            SoundInstance sound = e.getSound();
            if (sound == null) return;
            ResourceLocation location = sound.getLocation();
            if (location == null) return;

            String id = location.toString().toLowerCase(Locale.ROOT);
            if (ScareRules.shouldMuteSound(id, FeastConfig.blockedSoundPatterns(), FeastConfig.extraScareSoundIds(), FeastConfig.enableClientGenericAntiScareHeuristics(), FeastConfig.muteAllHorrorModAudio())) {
                e.setSound(null);
                BLOCKED_TOTAL.incrementAndGet();
                record("SOUND_MUTED", id, "已静音");
                return;
            }

            SoundSource source = sound.getSource();
            float vol = safeVolume(sound);
            float maxVol = FeastConfig.maxHostileSoundVolume();
            if (isClampableSource(source)) {
                if (!Float.isFinite(vol)) {
                    // Sound is not yet resolved during PlaySoundEvent; clamp lazily after resolve().
                    // Skip non-tickable looping sounds so external stop(original) references keep working.
                    if (!sound.isLooping() || sound instanceof TickableSoundInstance) {
                        e.setSound(wrapClamped(sound, maxVol));
                    }
                    return;
                }
                if (vol > maxVol) {
                    e.setSound(wrapClamped(sound, maxVol));
                    // Count only once, when the wrapper actually clamps the resolved sound.
                    return;
                }
            }

            if (Float.isFinite(vol) && source != null && !SoundSource.PLAYERS.equals(source) && vol >= LOUD_SOUND_OBSERVE_THRESHOLD) {
                recordObservedSound(id, source, vol);
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onScreenOpening(ScreenEvent.Opening e) {
            if (!ClientDivinityState.isAntiScareActive() || !FeastConfig.enableOverlayShield()) {
                return;
            }
            Screen next = e.getNewScreen();
            if (next == null) {
                return;
            }
            if (ScareRules.isBlockedScareScreen(next.getClass().getName(), FeastConfig.blockedScreenPatterns(), FeastConfig.enableClientGenericAntiScareHeuristics())) {
                e.setCanceled(true);
                if (next instanceof AbstractContainerScreen<?> cs) {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.getConnection() != null) {
                        mc.getConnection().send(new ServerboundContainerClosePacket(cs.getMenu().containerId));
                    }
                }
                BLOCKED_TOTAL.incrementAndGet();
                record("SCREEN_BLOCKED", next.getClass().getSimpleName(), "已拦截跳脸界面");
            }
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public static void onRenderGuiOverlayPre(RenderGuiOverlayEvent.Pre e) {
            if (!ClientDivinityState.isAntiScareActive() || !FeastConfig.enableOverlayShield()) {
                return;
            }
            if (e.getOverlay() == null || e.getOverlay().id() == null) {
                return;
            }
            String id = e.getOverlay().id().toString().toLowerCase(Locale.ROOT);
            if (VanillaGuiOverlay.TITLE_TEXT.id().equals(e.getOverlay().id())) {
                try {
                    if (TITLES.blocked(Minecraft.getInstance().gui)) {
                        e.setCanceled(true);
                        if (clientTick - lastTitleLog >= 20) {
                            lastTitleLog = clientTick;
                            BLOCKED_TOTAL.incrementAndGet();
                            record("TITLE_BLOCKED", id, "已拦截特殊字体标题");
                        }
                        return;
                    }
                } catch (ReflectiveOperationException | RuntimeException ex) {
                    LOGGER.warn("[InfiniteFeast] Title inspection disabled", ex);
                    record("TITLE_ERROR", id, "无法读取标题，已停止检查");
                }
            }
            if (ScareRules.isBlockedGuiOverlay(id, FeastConfig.blockedGuiOverlayPatterns(), FeastConfig.enableClientGenericAntiScareHeuristics())) {
                e.setCanceled(true);
                BLOCKED_TOTAL.incrementAndGet();
                record("OVERLAY_BLOCKED", id, "已拦截");
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onComputeCameraAngles(ViewportEvent.ComputeCameraAngles e) {
            if (!ClientDivinityState.isAntiScareActive() || !FeastConfig.enableCameraStabilizer()) {
                return;
            }
            if (Math.abs(e.getRoll()) > MIN_ROLL_ZERO_THRESHOLD) {
                e.setRoll(0f);
            }
        }

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public static void onComputeFov(ViewportEvent.ComputeFov e) {
            double curFov = e.getFOV();
            if (!Double.isFinite(curFov)) {
                return;
            }
            if (!ClientDivinityState.isAntiScareActive() || !FeastConfig.enableCameraStabilizer()) {
                lastFov = curFov;
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) {
                lastFov = -1.0;
                return;
            }
            if (!mc.player.isScoping() && lastFov > 0.0 && Math.abs(curFov - lastFov) > MAX_FOV_DELTA_PER_FRAME) {
                double clamped = lastFov + Math.copySign(MAX_FOV_DELTA_PER_FRAME, curFov - lastFov);
                e.setFOV(clamped);
                curFov = clamped;
            }
            lastFov = curFov;
        }

        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent e) {
            if (e.phase != TickEvent.Phase.END) {
                return;
            }
            clientTick++;
            Minecraft mc = Minecraft.getInstance();
            while (TOGGLE_KEY.consumeClick()) {
                toggleAntiScare(mc);
            }

            if (ClientDivinityState.isAntiScareActive()
                && FeastConfig.enablePostShaderShutdown()
                && mc.player != null
                && !mc.player.isSpectator()) {
                PostChain currentEffect = mc.gameRenderer.currentEffect();
                if (currentEffect != null) {
                    String effectName = String.valueOf(currentEffect.getName());
                    if (!ScareRules.blockShader(effectName, FeastConfig.blockedPostShaders(),
                        FeastConfig.allowedPostShaders())) return;
                    mc.gameRenderer.shutdownEffect();
                    BLOCKED_TOTAL.incrementAndGet();
                    record("SHADER_OFF", effectName, "已关闭畸变滤镜");
                }
            }


        }

        @SubscribeEvent
        public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn e) {
            // Recheck late registrations. Existing wrappers are skipped.
            installRenderListenerGates();
        }

        @SubscribeEvent
        public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut e) {
            lastFov = -1.0;
        }

        @SubscribeEvent
        public static void onRegisterClientCommands(RegisterClientCommandsEvent e) {
            e.getDispatcher().register(
                Commands.literal("antiscare")
                    .executes(ctx -> showStatus(ctx.getSource()))
                    .then(Commands.literal("toggle")
                        .executes(ctx -> {
                            toggleAntiScare(Minecraft.getInstance());
                            return ClientDivinityState.hasClarityAccess() ? 1 : 0;
                        }))
                    .then(Commands.literal("on")
                        .executes(ctx -> setAntiScare(ctx.getSource(), true) ? 1 : 0))
                    .then(Commands.literal("off")
                        .executes(ctx -> setAntiScare(ctx.getSource(), false) ? 1 : 0))
                    .then(Commands.literal("status")
                        .executes(ctx -> showStatus(ctx.getSource())))
                    .then(Commands.literal("audit")
                        .executes(ctx -> showAudit(ctx.getSource())))
                    .then(Commands.literal("clear")
                        .executes(ctx -> {
                            clearAudit();
                            ctx.getSource().sendSuccess(() -> Component.literal("[AntiScare] 已清空审计日志与计数"), false);
                            return 1;
                        }))
            );
        }
    }
}

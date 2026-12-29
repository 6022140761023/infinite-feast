package local.feast;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.ForgeMod;

public final class DivinityData {
    public static final UUID HP_MODIFIER_ID = UUID.fromString("789c4f15-8ccb-4a3b-85f5-97da96f88106");
    public static final UUID DIVINE_STEP_HEIGHT_ID = UUID.fromString("789c4f15-8ccb-4a3b-85f5-97da96f88107");
    private static final int WINDOW_SIZE = 20;

    private static final ConcurrentHashMap<UUID, SlidingWindow> WINDOWS = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<UUID, Long> LAST_VOID_RESCUE = new ConcurrentHashMap<>();
    private static final ConcurrentHashMap<UUID, Long> SHIELD_SHOCKWAVE_READY = new ConcurrentHashMap<>();
    private static final Set<UUID> DIVINE_FLIGHT_OWNERS = ConcurrentHashMap.newKeySet();

    private DivinityData() {}

    private static final class SlidingWindow {
        final long[] ticks = new long[WINDOW_SIZE];
        final float[] losses = new float[WINDOW_SIZE];

        SlidingWindow() {
            for (int i = 0; i < WINDOW_SIZE; i++) {
                ticks[i] = Long.MIN_VALUE;
            }
        }

        synchronized float spent(long now) {
            float sum = 0f;
            for (int i = 0; i < WINDOW_SIZE; i++) {
                long age = now - ticks[i];
                if (ticks[i] != Long.MIN_VALUE && age >= 0 && age < WINDOW_SIZE) {
                    sum += losses[i];
                }
            }
            return sum;
        }

        synchronized void record(long now, float loss) {
            if (loss <= 0f || !Float.isFinite(loss)) return;
            int idx = Math.floorMod(now, WINDOW_SIZE);
            float prev = ticks[idx] == now ? losses[idx] : 0f;
            ticks[idx] = now;
            losses[idx] = prev + loss;
        }

        synchronized void loadFrom(CompoundTag d) {
            if (d.contains("winTicks", Tag.TAG_LONG_ARRAY) && d.contains("winLossBits", Tag.TAG_INT_ARRAY)) {
                long[] t = d.getLongArray("winTicks");
                int[] bits = d.getIntArray("winLossBits");
                int len = Math.min(WINDOW_SIZE, Math.min(t.length, bits.length));
                for (int i = 0; i < len; i++) {
                    float val = Float.intBitsToFloat(bits[i]);
                    if (Float.isFinite(val) && val > 0f) {
                        ticks[i] = t[i];
                        losses[i] = val;
                    }
                }
                return;
            }
            // Migrate v0.1.0 per-slot NBT keys cleanly.
            for (int i = 0; i < WINDOW_SIZE; i++) {
                String ak = "at" + i;
                String lk = "loss" + i;
                if (d.contains(ak, Tag.TAG_LONG)) {
                    float val = d.getFloat(lk);
                    if (Float.isFinite(val) && val > 0f) {
                        ticks[i] = d.getLong(ak);
                        losses[i] = val;
                    }
                }
            }
        }

        synchronized void saveTo(CompoundTag d) {
            long[] t = new long[WINDOW_SIZE];
            int[] bits = new int[WINDOW_SIZE];
            for (int i = 0; i < WINDOW_SIZE; i++) {
                t[i] = ticks[i];
                bits[i] = Float.floatToRawIntBits(losses[i]);
            }
            d.putLongArray("winTicks", t);
            d.putIntArray("winLossBits", bits);
            for (int i = 0; i < WINDOW_SIZE; i++) {
                d.remove("at" + i);
                d.remove("loss" + i);
            }
        }
    }

    private static CompoundTag child(CompoundTag parent, String key) {
        if (!parent.contains(key, Tag.TAG_COMPOUND)) {
            parent.put(key, new CompoundTag());
        }
        return parent.getCompound(key);
    }

    public static CompoundTag state(Player player) {
        return child(child(player.getPersistentData(), Player.PERSISTED_NBT_TAG), Feast.ID);
    }

    public static int flags(ServerPlayer player) {
        var root = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        int f = root.getCompound(Feast.ID).getInt("powers");
        if (Rules.has(f, Rules.DIVINE) && !Rules.has(f, Rules.CLARITY)) {
            f |= Rules.CLARITY;
        }
        return f;
    }

    public static boolean antiScareEnabled(ServerPlayer player) {
        var root = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        var d = root.getCompound(Feast.ID);
        return !d.contains("antiScareOn", Tag.TAG_BYTE) || d.getBoolean("antiScareOn");
    }

    public static void setAntiScareEnabled(ServerPlayer player, boolean enabled) {
        state(player).putBoolean("antiScareOn", enabled);
    }

    public static void upgradeLegacyFlags(ServerPlayer player) {
        var root = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!root.contains(Feast.ID, Tag.TAG_COMPOUND)) return;
        var d = root.getCompound(Feast.ID);
        int raw = d.getInt("powers");
        if (Rules.has(raw, Rules.DIVINE) && !Rules.has(raw, Rules.CLARITY)) {
            d.putInt("powers", raw | Rules.CLARITY);
        }
    }

    public static void setFlags(ServerPlayer player, int value) {
        state(player).putInt("powers", value);
    }

    public static float shield(ServerPlayer player) {
        float raw = state(player).getFloat("shield");
        return Float.isFinite(raw) && raw > 0f ? raw : 0f;
    }

    public static void setShield(ServerPlayer player, float value) {
        float safe = Float.isFinite(value) && value > 0f ? value : 0f;
        state(player).putFloat("shield", safe);
    }

    public static long ready(ServerPlayer player) {
        return state(player).getLong("ready");
    }

    public static void setReady(ServerPlayer player, long tick) {
        state(player).putLong("ready", tick);
    }

    public static long grace(ServerPlayer player) {
        return state(player).getLong("grace");
    }

    public static void setGrace(ServerPlayer player, long tick) {
        state(player).putLong("grace", tick);
    }

    public static long lastHit(ServerPlayer player) {
        return state(player).getLong("lastHit");
    }

    public static void setLastHit(ServerPlayer player, long tick) {
        state(player).putLong("lastHit", tick);
    }

    private static SlidingWindow window(ServerPlayer player) {
        return WINDOWS.computeIfAbsent(player.getUUID(), id -> {
            SlidingWindow w = new SlidingWindow();
            w.loadFrom(state(player));
            return w;
        });
    }

    public static float spent(ServerPlayer player, long tick) {
        return window(player).spent(tick);
    }

    public static void record(ServerPlayer player, long tick, float loss) {
        SlidingWindow w = window(player);
        w.record(tick, loss);
    }

    public static void saveWindow(ServerPlayer player) {
        SlidingWindow w = WINDOWS.get(player.getUUID());
        if (w != null) {
            w.saveTo(state(player));
        }
    }

    public static void clearWindow(ServerPlayer player) {
        SlidingWindow w = new SlidingWindow();
        WINDOWS.put(player.getUUID(), w);
        w.saveTo(state(player));
    }

    public static void saveHealth(ServerPlayer player) {
        if (player.isAlive() && flags(player) != 0) {
            state(player).putFloat("savedHp", player.getHealth());
        }
    }

    public static void restoreSavedHealth(ServerPlayer player) {
        CompoundTag d = state(player);
        if (!d.contains("savedHp", Tag.TAG_FLOAT)) return;
        float saved = d.getFloat("savedHp");
        if (Float.isFinite(saved) && saved > player.getHealth() && player.isAlive()) {
            player.setHealth(Math.min(player.getMaxHealth(), saved));
        }
    }

    public static float extraHp(ServerPlayer player) {
        var root = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        float raw = root.getCompound(Feast.ID).getFloat("extraHp");
        return Float.isFinite(raw) && raw > 0f ? raw : 0f;
    }

    public static void setExtraHp(ServerPlayer player, float value) {
        float cap = FeastConfig.maxStackedHpBonus();
        float safe = Float.isFinite(value) && value > 0f ? Math.min(cap, value) : 0f;
        state(player).putFloat("extraHp", safe);
    }

    public static float addExtraHp(ServerPlayer player, float delta) {
        if (!Float.isFinite(delta) || delta <= 0f) return 0f;
        float cur = extraHp(player);
        float cap = FeastConfig.maxStackedHpBonus();
        float next = Math.min(cap, cur + delta);
        if (next > cur) {
            state(player).putFloat("extraHp", next);
            return next - cur;
        }
        return 0f;
    }

    public static boolean flightEnabled(ServerPlayer player) {
        var root = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        var d = root.getCompound(Feast.ID);
        return !d.contains("flightOn", Tag.TAG_BYTE) || d.getBoolean("flightOn");
    }

    public static void setFlightEnabled(ServerPlayer player, boolean enabled) {
        state(player).putBoolean("flightOn", enabled);
    }

    public static void applyHealth(ServerPlayer player, int f) {
        var attr = player.getAttribute(Attributes.MAX_HEALTH);
        if (attr == null) return;
        boolean removedPermanent = attr.removePermanentModifier(HP_MODIFIER_ID);
        var existing = attr.getModifier(HP_MODIFIER_ID);
        double target = Rules.hpBonus(f, extraHp(player), FeastConfig.toParams());
        if (target <= 0.0) {
            if (existing != null) {
                attr.removeModifier(HP_MODIFIER_ID);
            }
            return;
        }
        if (!removedPermanent && existing != null && Double.compare(existing.getAmount(), target) == 0) {
            return;
        }
        if (existing != null) {
            attr.removeModifier(HP_MODIFIER_ID);
        }
        attr.addTransientModifier(new AttributeModifier(HP_MODIFIER_ID, "Infinite feast", target, AttributeModifier.Operation.ADDITION));
    }

    public static void syncDivineFlight(ServerPlayer player, int f) {
        if (player == null) return;
        boolean hasFlightSource = Rules.has(f, Rules.DIVINE) || InfinityGear.bonus(player).fullSet();
        boolean wantFlight = hasFlightSource && FeastConfig.enableDivineFlight() && flightEnabled(player);
        if (wantFlight) {
            DIVINE_FLIGHT_OWNERS.add(player.getUUID());
            if (!player.getAbilities().mayfly) {
                player.getAbilities().mayfly = true;
                if (player.connection != null) {
                    player.onUpdateAbilities();
                }
            }
        } else if (DIVINE_FLIGHT_OWNERS.remove(player.getUUID())) {
            if (!player.isCreative() && !player.isSpectator()) {
                if (player.getAbilities().mayfly || player.getAbilities().flying) {
                    player.getAbilities().mayfly = false;
                    player.getAbilities().flying = false;
                    if (player.connection != null) {
                        player.onUpdateAbilities();
                    }
                }
            }
        }
    }

    public static void applyDivineStepHeight(ServerPlayer player, int f, Rules.GearBonus gear) {
        if (player == null || !ForgeMod.STEP_HEIGHT_ADDITION.isPresent()) return;
        var attr = player.getAttribute(ForgeMod.STEP_HEIGHT_ADDITION.get());
        if (attr == null) return;
        boolean removedPermanent = attr.removePermanentModifier(DIVINE_STEP_HEIGHT_ID);
        var existing = attr.getModifier(DIVINE_STEP_HEIGHT_ID);
        boolean active = Rules.has(f, Rules.DIVINE) && (gear == null || !gear.hasBoots());
        double target = active ? FeastConfig.divineStepHeightBonus() : 0.0;
        if (!active || !Double.isFinite(target) || target <= 0.0) {
            if (existing != null) {
                attr.removeModifier(DIVINE_STEP_HEIGHT_ID);
            }
            return;
        }
        if (!removedPermanent && existing != null && Double.compare(existing.getAmount(), target) == 0) {
            return;
        }
        if (existing != null) {
            attr.removeModifier(DIVINE_STEP_HEIGHT_ID);
        }
        attr.addTransientModifier(new AttributeModifier(DIVINE_STEP_HEIGHT_ID, "Infinite feast step height", target, AttributeModifier.Operation.ADDITION));
    }

    public static boolean canVoidRescue(UUID id, long tick, long debounceTicks) {
        Long last = LAST_VOID_RESCUE.get(id);
        return last == null || tick < last || tick - last >= debounceTicks;
    }

    public static void markVoidRescue(UUID id, long tick) {
        LAST_VOID_RESCUE.put(id, tick);
    }

    public static long swordAbilityReady(ServerPlayer player) {
        return state(player).getLong("swordReady");
    }

    public static void setSwordAbilityReady(ServerPlayer player, long tick) {
        state(player).putLong("swordReady", tick);
    }

    public static boolean repelEnabled(ServerPlayer player) {
        var root = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        var d = root.getCompound(Feast.ID);
        return !d.contains("repelOn", Tag.TAG_BYTE) || d.getBoolean("repelOn");
    }

    public static void setRepelEnabled(ServerPlayer player, boolean enabled) {
        state(player).putBoolean("repelOn", enabled);
    }

    public static boolean pierceEnabled(ServerPlayer player) {
        var root = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        var d = root.getCompound(Feast.ID);
        return !d.contains("pierceOn", Tag.TAG_BYTE) || d.getBoolean("pierceOn");
    }

    public static void setPierceEnabled(ServerPlayer player, boolean enabled) {
        state(player).putBoolean("pierceOn", enabled);
    }

    public static long shieldShockwaveReady(UUID id) {
        return SHIELD_SHOCKWAVE_READY.getOrDefault(id, 0L);
    }

    public static void setShieldShockwaveReady(UUID id, long tick) {
        SHIELD_SHOCKWAVE_READY.put(id, tick);
    }

    public static void evict(UUID id) {
        WINDOWS.remove(id);
        LAST_VOID_RESCUE.remove(id);
        SHIELD_SHOCKWAVE_READY.remove(id);
        DIVINE_FLIGHT_OWNERS.remove(id);
        FeastNetwork.forget(id);
    }

    public static void reset(ServerPlayer player) {
        boolean ownedFlight = DIVINE_FLIGHT_OWNERS.remove(player.getUUID());
        evict(player.getUUID());
        var persisted = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        persisted.remove(Feast.ID);
        applyHealth(player, 0);
        applyDivineStepHeight(player, 0, Rules.GearBonus.NONE);
        if (ownedFlight && !player.isCreative() && !player.isSpectator()) {
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            if (player.connection != null) {
                player.onUpdateAbilities();
            }
        }
        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
        FeastNetwork.sync(player, ClientDivinityState.EVENT_SILENT);
    }
}

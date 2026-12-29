package local.feast;

import com.mojang.logging.LogUtils;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

public final class SanityCompat {
    private static final Logger LOGGER = LogUtils.getLogger();
    public static final String SANITY_MOD_ID = "sanitydim";
    /**
     * Sanity: Descent Into Madness stores insanity in [0.0f, 1.0f]:
     * 0.0f = 100% sane, 1.0f = 0% sane (completely insane).
     */
    public static final float FULL_SANITY_VALUE = 0.0F;
    private static final float RESTORE_EPSILON = 0.001F;

    private static volatile boolean initialized;
    private static volatile Capability<Object> sanityCap;
    private static volatile Method getSanityMethod;
    private static volatile Method setSanityMethod;
    private static volatile boolean available;

    private SanityCompat() {}

    static boolean shouldRestoreInsanity(float currentInsanity) {
        return !Float.isFinite(currentInsanity) || currentInsanity > RESTORE_EPSILON;
    }

    public static boolean isLoaded() {
        try {
            ModList modList = ModList.get();
            return modList != null && modList.isLoaded(SANITY_MOD_ID);
        } catch (Throwable ignored) {
            return false;
        }
    }

    @SuppressWarnings("unchecked")
    private static boolean ensureInitialized() {
        if (initialized) return available;
        synchronized (SanityCompat.class) {
            if (initialized) return available;
            if (!isLoaded()) {
                available = false;
                initialized = true;
                return false;
            }
            try {
                Class<?> providerClass = Class.forName("croissantnova.sanitydim.capability.SanityProvider");
                Field capField = providerClass.getField("CAP");
                Object rawCap = capField.get(null);
                Class<?> sanityClass = Class.forName("croissantnova.sanitydim.capability.ISanity");
                Method getM = sanityClass.getMethod("getSanity");
                Method setM = sanityClass.getMethod("setSanity", float.class);
                if (rawCap instanceof Capability<?> cap) {
                    sanityCap = (Capability<Object>) cap;
                    getSanityMethod = getM;
                    setSanityMethod = setM;
                    available = true;
                    LOGGER.info("Connected optional Sanity: Descent Into Madness (sanitydim) integration.");
                } else {
                    LOGGER.warn("sanitydim SanityProvider.CAP is not a Forge Capability instance.");
                    available = false;
                }
            } catch (Throwable ex) {
                LOGGER.warn("Failed to initialize optional sanitydim compatibility: {}", ex.toString());
                available = false;
            }
            initialized = true;
            return available;
        }
    }

    public static boolean restoreFullSanity(ServerPlayer player) {
        if (player == null || !FeastConfig.restoreSanityInClarity()) return false;
        if (!ensureInitialized()) return false;
        Capability<Object> cap = sanityCap;
        Method getM = getSanityMethod;
        Method setM = setSanityMethod;
        if (cap == null || getM == null || setM == null) return false;

        AtomicBoolean restored = new AtomicBoolean(false);
        try {
            player.getCapability(cap).ifPresent(sanity -> {
                try {
                    Object raw = getM.invoke(sanity);
                    float current = raw instanceof Number n ? n.floatValue() : Float.NaN;
                    if (shouldRestoreInsanity(current)) {
                        setM.invoke(sanity, FULL_SANITY_VALUE);
                        restored.set(true);
                    }
                } catch (Throwable ex) {
                    LOGGER.debug("Failed to restore sanity for {}: {}", player.getGameProfile().getName(), ex.toString());
                }
            });
        } catch (Throwable ex) {
            LOGGER.debug("Failed to query sanity capability for {}: {}", player.getGameProfile().getName(), ex.toString());
        }
        return restored.get();
    }
}

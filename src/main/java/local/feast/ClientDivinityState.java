package local.feast;

public final class ClientDivinityState {
    public static final byte EVENT_SILENT = 0;
    public static final byte EVENT_UNLOCK = 1;
    public static final byte EVENT_SHIELD_HIT = 2;
    public static final byte EVENT_SHIELD_BREAK = 3;
    public static final byte EVENT_SHIELD_FULL = 4;
    public static final byte EVENT_REVIVE = 5;
    public static final byte EVENT_VOID_RESCUE = 6;
    public static final byte EVENT_ANTISCARE_TOGGLE = 7;
    public static final byte EVENT_REPEL_TOGGLE = 8;
    public static final byte EVENT_SHIELD_BLOCK_WAVE = 9;
    public static final byte EVENT_PIERCE_TOGGLE = 10;

    private static volatile int flags;
    private static volatile float shield;
    private static volatile float capacity;
    private static volatile int reviveCdTicks;
    private static volatile int graceTicks;
    private static volatile int gearPieces;
    private static volatile int shieldFlashTicks;
    private static volatile int shieldBrokenFlashTicks;
    private static volatile boolean antiScareEnabled = true;
    private static volatile boolean repelEnabled = true;
    private static volatile boolean hasRepelCarrier = false;
    private static volatile boolean repelMaster = false;
    private static volatile boolean repelFreeAccess = false;
    private static volatile boolean pierceEnabled = true;
    private static volatile boolean hasPierceSource = false;
    private static volatile boolean pierceMaster = false;
    private static volatile boolean synced;
    private static volatile boolean master;
    private static volatile boolean freeAccess;

    private ClientDivinityState() {}

    public static void update(
        int newFlags,
        float newShield,
        float newCapacity,
        int newReviveCdTicks,
        int newGraceTicks,
        int newGearPieces,
        byte eventType,
        boolean newAntiScareEnabled,
        boolean serverMaster,
        boolean serverFreeAccess,
        boolean newRepelEnabled,
        boolean newHasRepelCarrier,
        boolean serverRepelMaster,
        boolean serverRepelFreeAccess,
        boolean newPierceEnabled,
        boolean newHasPierceSource,
        boolean serverPierceMaster
    ) {
        flags = newFlags;
        shield = Float.isFinite(newShield) && newShield > 0f ? newShield : 0f;
        capacity = Float.isFinite(newCapacity) && newCapacity > 0f ? newCapacity : 0f;
        reviveCdTicks = Math.max(0, newReviveCdTicks);
        graceTicks = Math.max(0, newGraceTicks);
        gearPieces = Math.max(0, Math.min(4, newGearPieces));
        antiScareEnabled = newAntiScareEnabled;
        master = serverMaster;
        freeAccess = serverFreeAccess;
        repelEnabled = newRepelEnabled;
        hasRepelCarrier = newHasRepelCarrier;
        repelMaster = serverRepelMaster;
        repelFreeAccess = serverRepelFreeAccess;
        pierceEnabled = newPierceEnabled;
        hasPierceSource = newHasPierceSource;
        pierceMaster = serverPierceMaster;
        synced = true;
        if (eventType == EVENT_SHIELD_HIT) {
            shieldFlashTicks = 8;
        } else if (eventType == EVENT_SHIELD_BREAK) {
            shieldBrokenFlashTicks = 18;
        } else if (eventType == EVENT_REVIVE) {
            shieldFlashTicks = 14;
            shieldBrokenFlashTicks = 0;
        }
    }

    public static void tickDown() {
        if (reviveCdTicks > 0) reviveCdTicks--;
        if (graceTicks > 0) graceTicks--;
        if (shieldFlashTicks > 0) shieldFlashTicks--;
        if (shieldBrokenFlashTicks > 0) shieldBrokenFlashTicks--;
    }

    public static void clear() {
        flags = 0;
        shield = 0f;
        capacity = 0f;
        reviveCdTicks = 0;
        graceTicks = 0;
        gearPieces = 0;
        shieldFlashTicks = 0;
        shieldBrokenFlashTicks = 0;
        antiScareEnabled = true;
        repelEnabled = true;
        hasRepelCarrier = false;
        repelMaster = false;
        repelFreeAccess = false;
        pierceEnabled = true;
        hasPierceSource = false;
        pierceMaster = false;
        synced = false;
        master = false;
        freeAccess = false;
    }

    public static boolean repelEnabled() {
        return repelEnabled;
    }

    public static void setRepelEnabled(boolean enabled) {
        repelEnabled = enabled;
    }

    public static boolean hasRepelAccess() {
        return synced && repelMaster && (hasRepelCarrier || Rules.has(flags, Rules.DIVINE) || repelFreeAccess);
    }

    public static boolean isRepelActive() {
        return repelEnabled && hasRepelAccess();
    }

    public static boolean pierceEnabled() {
        return pierceEnabled;
    }

    public static void setPierceEnabled(boolean enabled) {
        pierceEnabled = enabled;
    }

    public static boolean hasPierceAccess() {
        return synced && pierceMaster && hasPierceSource;
    }

    public static boolean isPierceActive() {
        return pierceEnabled && hasPierceAccess();
    }

    public static boolean antiScareEnabled() {
        return antiScareEnabled;
    }

    public static void setAntiScareEnabled(boolean enabled) {
        antiScareEnabled = enabled;
    }

    public static boolean hasClarityAccess() {
        return synced && master && (Rules.hasClarity(flags) || freeAccess);
    }

    public static boolean isAntiScareActive() {
        return antiScareEnabled && hasClarityAccess();
    }

    public static boolean isUnlocked(int power) {
        return Rules.isUnlocked(flags, power);
    }

    public static boolean hasAnyPower() {
        return flags != 0;
    }

    public static int flags() {
        return flags;
    }

    public static float shield() {
        return shield;
    }

    public static float capacity() {
        return capacity;
    }

    public static int reviveCdTicks() {
        return reviveCdTicks;
    }

    public static int graceTicks() {
        return graceTicks;
    }

    public static int gearPieces() {
        return gearPieces;
    }

    public static int shieldFlashTicks() {
        return shieldFlashTicks;
    }

    public static int shieldBrokenFlashTicks() {
        return shieldBrokenFlashTicks;
    }

    public static boolean serverMaster() { return master; }

    public static boolean isSynced() {
        return synced;
    }
}

package local.feast;

public final class Rules {
    public static final int LIFE = 1;
    public static final int SHIELD = 2;
    public static final int LIMIT = 4;
    public static final int RETURN = 8;
    public static final int DIVINE = 16;
    public static final int CLARITY = 32;
    public static final int BASE_MASK = LIFE | SHIELD | LIMIT | RETURN | CLARITY;
    public static final int ALL = LIFE | SHIELD | LIMIT | RETURN | DIVINE | CLARITY;
    private static final int LEGACY_ALL = LIFE | SHIELD | LIMIT | RETURN | DIVINE;

    private Rules() {}

    public record RuleParams(
        float lifeBonusBase,
        float lifeBonusDivine,
        float shieldMultBase,
        float shieldMultDivine,
        float shieldRegenDelayTicks,
        float shieldRegenRate,
        float perHitCapBase,
        float perHitCapDivine,
        float windowCapBase,
        float windowCapDivine,
        float divineHealRate,
        long reviveCooldownBase,
        long reviveCooldownDivine,
        long reviveGraceBase,
        long reviveGraceDivine
    ) {
        public static final RuleParams DEFAULT = new RuleParams(
            40f, 180f,
            2f, 5f,
            100f, 0.10f,
            0.05f, 0.025f,
            0.15f, 0.08f,
            0.05f,
            3600L, 1200L,
            100L, 300L
        );
    }

    public record GearBonus(
        int armorPieces,
        boolean hasHelmet,
        boolean hasChestplate,
        boolean hasLeggings,
        boolean hasBoots,
        boolean hasShield,
        boolean fullSet,
        float shieldCapMultiplier,
        float shieldRegenMultiplier,
        float shieldRegenDelayMultiplier,
        float limitCapMultiplier,
        float reviveCooldownMultiplier
    ) {
        public static final GearBonus NONE = new GearBonus(0, false, false, false, false, false, false, 1f, 1f, 1f, 1f, 1f);
        private static final GearBonus[] SETS = new GearBonus[32];
        static {
            SETS[0] = NONE;
            for (int i = 1; i < SETS.length; i++) {
                SETS[i] = create((i & 1) != 0, (i & 2) != 0, (i & 4) != 0, (i & 8) != 0, (i & 16) != 0);
            }
        }

        public static GearBonus compute(boolean helmet, boolean chestplate, boolean leggings, boolean boots, boolean enabled) {
            return compute(helmet, chestplate, leggings, boots, false, enabled);
        }

        public static GearBonus compute(boolean helmet, boolean chestplate, boolean leggings, boolean boots, boolean shield, boolean enabled) {
            if (!enabled) return NONE;
            return SETS[(helmet ? 1 : 0) | (chestplate ? 2 : 0) | (leggings ? 4 : 0) | (boots ? 8 : 0) | (shield ? 16 : 0)];
        }

        private static GearBonus create(boolean helmet, boolean chestplate, boolean leggings, boolean boots, boolean shield) {
            int count = (helmet ? 1 : 0) + (chestplate ? 1 : 0) + (leggings ? 1 : 0) + (boots ? 1 : 0);
            boolean full = count == 4;
            float capMult = 1f
                + (helmet ? 0.20f : 0f)
                + (chestplate ? 0.40f : 0f)
                + (leggings ? 0.20f : 0f)
                + (boots ? 0.20f : 0f)
                + (shield ? 0.25f : 0f);
            float regenMult = chestplate ? 1.5f : 1f;
            float delayMult = full ? 0.5f : 1f;
            float limitMult = leggings ? 0.75f : 1f;
            float cdMult = full ? (2f / 3f) : 1f;
            return new GearBonus(count, helmet, chestplate, leggings, boots, shield, full, capMult, regenMult, delayMult, limitMult, cdMult);
        }
    }

    public record Result(float loss, float shield, float blocked) {}

    public static boolean has(int flags, int bit) {
        return (flags & bit) != 0;
    }

    public static boolean isUnlocked(int flags, int power) {
        if (power == 0) return false;
        if (power == ALL) {
            return (flags & ALL) == ALL || (has(flags, DIVINE) && (flags & LEGACY_ALL) == LEGACY_ALL);
        }
        if (power == CLARITY) {
            return hasClarity(flags);
        }
        return (flags & power) == power;
    }

    public static boolean hasClarity(int flags) {
        return has(flags, CLARITY) || has(flags, DIVINE);
    }

    public static int unlockedBaseCount(int flags) {
        int effective = has(flags, DIVINE) ? (flags | CLARITY) : flags;
        return Integer.bitCount(effective & BASE_MASK);
    }

    public static float hpBonus(int flags, RuleParams params) {
        if (!has(flags, LIFE)) return 0f;
        RuleParams p = safeParams(params);
        float raw = has(flags, DIVINE) ? p.lifeBonusDivine() : p.lifeBonusBase();
        return safeNonNeg(raw);
    }

    public static float hpBonus(int flags, float extraHp, RuleParams params) {
        return hpBonus(flags, params) + safeNonNeg(extraHp);
    }

    public static float hpBonus(int flags) {
        return hpBonus(flags, RuleParams.DEFAULT);
    }

    public static Result resolve(int flags, float max, float shield, float spent, float hit) {
        return resolve(flags, max, shield, spent, hit, RuleParams.DEFAULT, GearBonus.NONE);
    }

    public static Result resolve(int flags, float max, float shield, float spent, float hit, RuleParams params) {
        return resolve(flags, max, shield, spent, hit, params, GearBonus.NONE);
    }

    public static Result resolve(int flags, float max, float shield, float spent, float hit, RuleParams params, GearBonus gear) {
        RuleParams p = safeParams(params);
        GearBonus g = safeGear(gear);
        float safeMax = safeNonNeg(max);
        float curShield = safeNonNeg(shield);
        float curSpent = safeNonNeg(spent);
        float incoming = Float.isNaN(hit) ? 0f : Math.max(0f, hit);
        if (incoming <= 0f) {
            return new Result(0f, curShield, 0f);
        }
        if (has(flags, LIMIT)) {
            boolean god = has(flags, DIVINE);
            float limitMult = safeNonNeg(g.limitCapMultiplier());
            float perHit = safeMax * safeNonNeg(god ? p.perHitCapDivine() : p.perHitCapBase()) * limitMult;
            float windowCap = safeMax * safeNonNeg(god ? p.windowCapDivine() : p.windowCapBase()) * limitMult;
            float remaining = Math.max(0f, windowCap - curSpent);
            incoming = Math.min(incoming, Math.min(perHit, remaining));
        }
        float blocked = Math.min(curShield, incoming);
        float loss = Math.max(0f, incoming - blocked);
        float leftShield = Math.max(0f, curShield - blocked);
        return new Result(loss, leftShield, blocked);
    }

    public static boolean canReturn(int flags, long now, long next) {
        return has(flags, RETURN) && now >= next;
    }

    public static long cooldown(int flags) {
        return cooldown(flags, RuleParams.DEFAULT, GearBonus.NONE);
    }

    public static long cooldown(int flags, RuleParams params) {
        return cooldown(flags, params, GearBonus.NONE);
    }

    public static long cooldown(int flags, RuleParams params, GearBonus gear) {
        RuleParams p = safeParams(params);
        GearBonus g = safeGear(gear);
        long base = Math.max(0L, has(flags, DIVINE) ? p.reviveCooldownDivine() : p.reviveCooldownBase());
        return Math.max(0L, Math.round(base * safeNonNeg(g.reviveCooldownMultiplier())));
    }

    public static long grace(int flags) {
        return grace(flags, RuleParams.DEFAULT);
    }

    public static long grace(int flags, RuleParams params) {
        RuleParams p = safeParams(params);
        return Math.max(0L, has(flags, DIVINE) ? p.reviveGraceDivine() : p.reviveGraceBase());
    }

    public static float capacity(int flags, float max) {
        return capacity(flags, max, RuleParams.DEFAULT, GearBonus.NONE);
    }

    public static float capacity(int flags, float max, RuleParams params) {
        return capacity(flags, max, params, GearBonus.NONE);
    }

    public static float capacity(int flags, float max, RuleParams params, GearBonus gear) {
        if (!has(flags, SHIELD)) return 0f;
        RuleParams p = safeParams(params);
        GearBonus g = safeGear(gear);
        float mult = safeNonNeg(has(flags, DIVINE) ? p.shieldMultDivine() : p.shieldMultBase());
        return safeNonNeg(max) * mult * safeNonNeg(g.shieldCapMultiplier());
    }

    public static long regenDelayTicks(RuleParams params, GearBonus gear) {
        RuleParams p = safeParams(params);
        GearBonus g = safeGear(gear);
        return Math.max(0L, Math.round(safeNonNeg(p.shieldRegenDelayTicks()) * safeNonNeg(g.shieldRegenDelayMultiplier())));
    }

    public static float regenAmount(float cap, RuleParams params, GearBonus gear) {
        return regenAmount(cap, params, gear, false);
    }

    public static float regenAmount(float cap, RuleParams params, GearBonus gear, boolean blockingWithInfinityShield) {
        float safeCap = safeNonNeg(cap);
        if (safeCap <= 0f) return 0f;
        RuleParams p = safeParams(params);
        GearBonus g = safeGear(gear);
        float blockMult = blockingWithInfinityShield ? 2f : 1f;
        return safeCap * safeNonNeg(p.shieldRegenRate()) * safeNonNeg(g.shieldRegenMultiplier()) * blockMult;
    }

    public static float divineHealAmount(float max, RuleParams params) {
        RuleParams p = safeParams(params);
        return safeNonNeg(max) * safeNonNeg(p.divineHealRate());
    }

    public static String formatHealthLabel(float hp, float maxHp, float absorption) {
        float safeMax = safeNonNeg(maxHp);
        float safeHp = safeNonNeg(hp);
        if (safeHp > safeMax && safeMax > 0f) {
            safeHp = safeMax;
        }
        int maxInt = Math.round(safeMax);
        int hpInt = (safeHp > 0f && safeHp < 1f) ? 1 : Math.round(safeHp);
        float safeAbs = safeNonNeg(absorption);
        if (safeAbs >= 0.5f) {
            return hpInt + "/" + maxInt + " (+" + Math.round(safeAbs) + ")";
        }
        return hpInt + "/" + maxInt;
    }

    private static RuleParams safeParams(RuleParams params) {
        return params != null ? params : RuleParams.DEFAULT;
    }

    private static GearBonus safeGear(GearBonus gear) {
        return gear != null ? gear : GearBonus.NONE;
    }

    private static float safeNonNeg(float value) {
        return Float.isFinite(value) && value > 0f ? value : 0f;
    }
}

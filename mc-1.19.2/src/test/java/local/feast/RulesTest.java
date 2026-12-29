package local.feast;

import static local.feast.Rules.*;

public class RulesTest {
    private static int count;

    private static void verify(boolean ok, String label) {
        if (!ok) {
            throw new AssertionError("Case " + (count + 1) + " failed: " + label);
        }
        count++;
    }

    private static boolean near(float a, float b) {
        return Math.abs(a - b) < 1e-4f;
    }

    @SuppressWarnings("removal")
    private static net.minecraft.resources.ResourceLocation rl(String ns, String path) {
        return new net.minecraft.resources.ResourceLocation(ns, path);
    }

    public static void main(String[] args) {
        // Basic damage & cap resolution
        verify(near(resolve(0, 20, 0, 0, 100).loss(), 100), "unpowered full hit");
        verify(near(resolve(0, 20, 0, 0, 100).blocked(), 0), "unpowered blocked zero");
        verify(near(resolve(LIMIT, 1000, 0, 0, 1e8f).loss(), 50), "base per-hit cap 5%");
        verify(near(resolve(LIMIT, 1000, 0, 145, 1e8f).loss(), 5), "base rolling cap remainder");
        verify(near(resolve(LIMIT, 1000, 0, 150, 1e8f).loss(), 0), "base rolling cap exhausted");
        verify(near(resolve(ALL, 200, 0, 0, Float.POSITIVE_INFINITY).loss(), 5), "divine infinity hit cap");
        verify(near(resolve(ALL, 200, 0, 16, 500).loss(), 0), "divine rolling cap exhausted");
        verify(near(resolve(ALL, 200, 3, 0, 99).loss(), 2), "partial shield break");
        verify(near(resolve(ALL, 200, 3, 0, 99).blocked(), 3), "partial shield blocked");
        verify(near(resolve(ALL, 200, 3, 0, 99).shield(), 0), "partial shield emptied");
        verify(near(resolve(ALL, 200, 10, 0, 1000).shield(), 5), "shield absorbs capped hit");
        verify(near(resolve(ALL, 200, 10, 0, 1000).loss(), 0), "full shield absorb gives 0 loss");
        verify(near(resolve(ALL, 200, 10, 0, Float.NaN).shield(), 10), "NaN hit ignored");
        verify(near(resolve(ALL, 200, 10, 0, -50).shield(), 10), "negative hit ignored");
        verify(near(resolve(SHIELD, 100, 50, 0, 120).loss(), 70), "shield only no limit");
        verify(near(resolve(SHIELD, 100, Float.NaN, 0, 10).loss(), 10), "NaN shield treated as 0");
        verify(near(resolve(ALL, Float.NaN, 10, 0, 50).loss(), 0), "NaN max hp treated safely");

        // Unlock & HP bonus
        verify(isUnlocked(LIFE, LIFE), "life unlocked");
        verify(!isUnlocked(LIFE, ALL), "all not unlocked with only life");
        verify(!isUnlocked(ALL, 0), "zero bit never unlocked");
        verify(isUnlocked(CLARITY, CLARITY), "clarity unlocked");
        verify(hasClarity(CLARITY), "hasClarity direct");
        verify(hasClarity(DIVINE), "hasClarity via divine legacy save");
        verify(hasClarity(31), "hasClarity via legacy ALL=31");
        verify(!hasClarity(LIFE | SHIELD | LIMIT | RETURN), "no clarity without bit or divine");
        verify(isUnlocked(31, ALL), "legacy ALL=31 counts as unlocked ALL");
        verify(isUnlocked(31, CLARITY), "legacy ALL=31 counts as unlocked CLARITY");
        verify(unlockedBaseCount(0) == 0, "base count 0");
        verify(unlockedBaseCount(LIFE | SHIELD | CLARITY) == 3, "base count 3");
        verify(unlockedBaseCount(31) == 5, "legacy origin feast base count 5");
        verify(unlockedBaseCount(ALL) == 5, "all base count 5");
        verify(near(hpBonus(0), 0), "no hp bonus");
        verify(near(hpBonus(LIFE), 40), "base hp bonus");
        verify(near(hpBonus(ALL), 180), "divine hp bonus");
        verify(near(hpBonus(LIFE, 80f, RuleParams.DEFAULT), 120f), "stacked base hp bonus");
        verify(near(hpBonus(ALL, 220f, RuleParams.DEFAULT), 400f), "stacked divine hp bonus");
        verify(near(hpBonus(ALL, -50f, RuleParams.DEFAULT), 180f), "negative extraHp ignored");
        verify(near(hpBonus(ALL, Float.NaN, RuleParams.DEFAULT), 180f), "NaN extraHp ignored");

        // Shield capacity, cooldown, grace
        verify(near(capacity(0, 200), 0), "no shield capacity");
        verify(near(capacity(SHIELD, 60), 120), "base shield capacity");
        verify(near(capacity(ALL, 200), 1000), "divine shield capacity");
        verify(!canReturn(0, 5000, 0), "no return without power");
        verify(!canReturn(RETURN, 399, 400), "return blocked on cd");
        verify(canReturn(ALL, 400, 400), "return ready at boundary");
        verify(grace(ALL) == 300 && cooldown(ALL) == 1200, "divine grace & cd");
        verify(grace(RETURN) == 100 && cooldown(RETURN) == 3600, "base grace & cd");

        // Infinity Gear bonus & resonance
        GearBonus partial = GearBonus.compute(true, true, false, false, true);
        verify(partial.armorPieces() == 2 && !partial.fullSet(), "partial armor count");
        verify(near(partial.shieldCapMultiplier(), 1.6f), "helmet+chest shield cap mult");
        verify(near(partial.shieldRegenMultiplier(), 1.5f), "chest shield regen mult");
        verify(near(partial.limitCapMultiplier(), 1f), "no legs limit mult");
        verify(near(partial.reviveCooldownMultiplier(), 1f), "partial no cd reduction");

        GearBonus legsOnly = GearBonus.compute(false, false, true, false, true);
        verify(near(resolve(ALL, 200, 0, 0, 999, RuleParams.DEFAULT, legsOnly).loss(), 3.75f), "leggings per-hit cap x0.75");
        verify(near(resolve(ALL, 200, 0, 12f, 999, RuleParams.DEFAULT, legsOnly).loss(), 0f), "leggings rolling cap 12");

        GearBonus full = GearBonus.compute(true, true, true, true, true);
        verify(full.fullSet() && full.armorPieces() == 4, "full set detected");
        verify(near(capacity(ALL, 200, RuleParams.DEFAULT, full), 2000f), "full set doubles divine shield to 2000");
        verify(cooldown(ALL, RuleParams.DEFAULT, full) == 800L, "full set cuts divine cd to 40s");
        verify(regenDelayTicks(RuleParams.DEFAULT, full) == 50L, "full set halves regen delay");
        verify(near(regenAmount(2000f, RuleParams.DEFAULT, full), 300f), "full set chest regen x1.5");

        GearBonus disabled = GearBonus.compute(true, true, true, true, false);
        verify(!disabled.fullSet() && disabled.armorPieces() == 0 && near(disabled.shieldCapMultiplier(), 1f), "disabled gear bonus");

        // Custom RuleParams
        RuleParams custom = new RuleParams(60f, 300f, 3f, 8f, 40f, 0.2f, 0.1f, 0.05f, 0.25f, 0.1f, 0.1f, 2000L, 600L, 80L, 200L);
        verify(near(hpBonus(ALL, custom), 300f), "custom divine hp");
        verify(near(capacity(ALL, 100, custom, GearBonus.NONE), 800f), "custom shield mult");
        verify(near(divineHealAmount(100, custom), 10f), "custom divine heal");
        verify(grace(ALL, custom) == 200L && cooldown(ALL, custom) == 600L, "custom grace & cd");

        var blocked = ScareRules.SHADERS;
        var allowed = java.util.List.of("man:shaders/post/transparency.json");
        for (String id : java.util.List.of("exposure:shaders/post/bsod.json", "exposure:shaders/post/gray_tint.json",
                "minecraft:shaders/post/fancymenu_gui_smooth_rect.json", "citadel:shaders/post/rainbow_aura.json",
                "man:shaders/post/transparency.json", "human:shaders/post/normal.json")) {
            verify(!ScareRules.blockShader(id, blocked, allowed), "preserve "+id);
        }
        verify(ScareRules.blockShader("watching:shaders/post/static.json",blocked,allowed),"blocked namespace");
        verify(ScareRules.blockShader("custom:shaders/post/jumpscare.json",blocked,allowed),"blocked effect");
        verify(!ScareRules.blockShader("watching:shaders/post/static.json",blocked,java.util.List.of("watching:")),"allow override");
        verify(ScareRules.EXTRA_SOUNDS.size()==10 && !ScareRules.EXTRA_SOUNDS.contains("minecraft:entity.ghast.scream"),"targeted audio");
        var fonts = java.util.List.of("watching");
        var normal = net.minecraft.network.chat.Component.literal("Hello");
        var scare = net.minecraft.network.chat.Component.literal("").append("!").withStyle(style ->
            style.withFont(rl("watching","watching_ui")));
        verify(!ScareRules.blockedTitle(normal,fonts),"normal title");
        verify(!ScareRules.blockedTitle(null,fonts),"no subtitle");
        verify(ScareRules.blockedTitle(normal.copy().append(scare),fonts),"nested inherited font");
        verify(!ScareRules.blockedTitle(scare,java.util.List.of("watch")),"exact font namespace");
        ClientDivinityState.clear();
        verify(!ClientDivinityState.isAntiScareActive(),"unsynced");
        verify(!ClientDivinityState.isRepelActive(),"repel unsynced");
        verify(!ClientDivinityState.isPierceActive(),"pierce unsynced");
        ClientDivinityState.update(0,0,0,0,0,0,(byte)0,true,true,true,true,false,true,false,true,false,true);
        verify(ClientDivinityState.isAntiScareActive(),"server grants free access");
        verify(!ClientDivinityState.hasRepelAccess(),"repel requires carrier");
        verify(!ClientDivinityState.hasPierceAccess() && !ClientDivinityState.isPierceActive(),"pierce requires access");
        ClientDivinityState.update(ALL,0,0,0,0,0,(byte)0,true,false,true,true,true,true,false,true,true,true);
        verify(!ClientDivinityState.isAntiScareActive(),"server master disabled");
        verify(ClientDivinityState.isRepelActive(),"repel active with carrier");
        verify(ClientDivinityState.hasPierceAccess() && ClientDivinityState.isPierceActive(),"pierce active with access");
        ClientDivinityState.update(0,0,0,0,0,0,(byte)0,true,true,false,false,true,true,false,false,true,true);
        verify(!ClientDivinityState.hasClarityAccess(),"server requires tea");
        verify(ClientDivinityState.hasRepelAccess() && !ClientDivinityState.isRepelActive(),"repel personal switch");
        verify(ClientDivinityState.hasPierceAccess() && !ClientDivinityState.isPierceActive(),"pierce personal switch");
        ClientDivinityState.update(CLARITY,0,0,0,0,0,(byte)0,false,true,false,true,false,false,true,true,true,false);
        verify(ClientDivinityState.hasClarityAccess() && !ClientDivinityState.isAntiScareActive(),"personal switch");
        verify(!ClientDivinityState.isRepelActive(),"repel server master disabled");
        verify(!ClientDivinityState.hasPierceAccess() && !ClientDivinityState.isPierceActive(),"pierce server master disabled");
        ClientDivinityState.update(0,0,0,0,0,0,(byte)0,false,true,false,true,false,true,true,true,true,true);
        verify(ClientDivinityState.isRepelActive(),"repel server free access");
        verify(ClientDivinityState.isPierceActive(),"pierce active again");
        ClientDivinityState.clear();
        verify(!ClientDivinityState.hasClarityAccess(),"no policy leak across servers");
        verify(!ClientDivinityState.hasRepelAccess(),"no repel leak across servers");
        verify(!ClientDivinityState.hasPierceAccess() && !ClientDivinityState.isPierceActive(),"no pierce leak across servers");
        // SanityCompat polarity invariants (0.0f = 100% sane, 1.0f = 0% sane)
        verify(near(SanityCompat.FULL_SANITY_VALUE, 0.0f),"sanitydim full sanity internal value is 0.0f");
        verify(!SanityCompat.shouldRestoreInsanity(0.0f),"0.0f already fully sane");
        verify(!SanityCompat.shouldRestoreInsanity(0.0005f),"epsilon sane value skipped");
        verify(SanityCompat.shouldRestoreInsanity(0.5f),"0.5f insanity should restore");
        verify(SanityCompat.shouldRestoreInsanity(1.0f),"1.0f insanity should restore");
        verify(SanityCompat.shouldRestoreInsanity(Float.NaN),"NaN insanity should restore");
        for(int i=0;i<32;i++) {
            var set=GearBonus.compute((i&1)!=0,(i&2)!=0,(i&4)!=0,(i&8)!=0,(i&16)!=0,true);
            verify(set.armorPieces()==Integer.bitCount(i&15) && set.fullSet()==((i&15)==15)
                && set.hasHelmet()==((i&1)!=0) && set.hasChestplate()==((i&2)!=0)
                && set.hasLeggings()==((i&4)!=0) && set.hasBoots()==((i&8)!=0)
                && set.hasShield()==((i&16)!=0),"gear mask "+i);
        }
        // Infinity Shield capacity (+25%) & blocking regen (2x)
        GearBonus shieldOnly = GearBonus.compute(false,false,false,false,true,true);
        verify(shieldOnly.hasShield() && near(shieldOnly.shieldCapMultiplier(), 1.25f), "shield-only cap mult");
        verify(near(capacity(ALL, 200f, RuleParams.DEFAULT, shieldOnly), 1250f), "origin + shield = 1250");
        GearBonus fullWithShield = GearBonus.compute(true,true,true,true,true,true);
        verify(near(capacity(ALL, 200f, RuleParams.DEFAULT, fullWithShield), 2250f), "origin + 4/4 + shield = 2250");
        verify(near(regenAmount(2250f, RuleParams.DEFAULT, fullWithShield, false), 2250f * 0.15f), "unblocked chest regen");
        verify(near(regenAmount(2250f, RuleParams.DEFAULT, fullWithShield, true), 2250f * 0.30f), "blocking double regen");
        verify("240/240".equals(formatHealthLabel(240f, 240f, 0f)), "health label basic");
        verify("240/240 (+20)".equals(formatHealthLabel(240f, 240f, 20f)), "health label with absorption");
        verify("1/20".equals(formatHealthLabel(0.4f, 20f, 0f)), "living fractional hp shows 1");
        verify("0/20".equals(formatHealthLabel(0f, 20f, Float.NaN)), "zero hp and NaN absorption");
        verify("20/20".equals(formatHealthLabel(50f, 20f, -5f)), "clamped hp and negative absorption");
        System.out.println(count + " rule checks passed");
    }
}

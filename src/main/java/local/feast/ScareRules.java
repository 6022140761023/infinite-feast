package local.feast;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;

final class ScareRules {
    private ScareRules() {}

    // A separate key gives existing 0.3.x configs the new defaults without rewriting user lists.
    static final List<String> EXTRA_SOUNDS = List.of(
        "the_obsessed:angry_screech", "the_obsessed:close_screech", "the_obsessed:distant_screech",
        "graveyard:entity.lich.scare", "arphex:mothscare", "arphex:mothscream", "arphex:mothscream2",
        "alexsmobs:april_fools_scream", "fathomless:undaunted.screech", "fathomless:undaunted.new_screech"
    );
    static final List<String> SHADERS = List.of(
        "watching:", "the_obsessed:", "the_knocker:", "apollyon:", "anomaly:",
        "man:", "mnightmares:", "cave_dweller:", "horror_element_mod:",
        "/jumpscare", "/screamer", "/horror_distortion", "/horror_static"
    );

    static final List<String> BUILTIN_RENDER_LISTENER_PREFIXES = List.of(
        // Cave Horror Project 1
        "apollyon.client.screens.TheFallenScaresOverlay",
        "net.theobsessed.client.screens.ObsessedFlashOverlay",
        "net.theobsessed.procedures.RenderOverlayProcedure",
        "com.briknex.fathomless.client.screens.FlashOverlayOverlay",
        "mnightmares.client.MidnightNightmaresClient",
        // Man From The Fog / Void Dweller
        "net.mcreator.man.client.screens.",
        // Midnight Lurker (preserves ChasetimerfortestingOverlay)
        "net.mcreator.midnightlurker.client.screens.Jumpscare",
        "net.mcreator.midnightlurker.client.screens.JumpRedFlash",
        "net.mcreator.midnightlurker.client.screens.Insanityoverlay",
        "net.mcreator.midnightlurker.client.screens.DeathJumpscare",
        "net.mcreator.midnightlurker.client.screens.LurkStatic",
        "net.mcreator.midnightlurker.procedures.InsanityEffect",
        "net.mcreator.midnightlurker.procedures.InsanityOnEffect",
        // The Slumbering Omen (preserves Overheat*Overlay and SnowfallOverlay)
        "net.mcreator.theslumberingomen.client.screens.Jsc",
        "net.mcreator.theslumberingomen.client.screens.Pursuitjumpscare",
        "net.mcreator.theslumberingomen.client.screens.Death",
        "net.mcreator.theslumberingomen.client.screens.Dthscrn",
        "net.mcreator.theslumberingomen.client.screens.Darakkudeathscr",
        "net.mcreator.theslumberingomen.client.screens.Glykarisdeathscrn",
        "net.mcreator.theslumberingomen.client.screens.Glykarisbrokendeathscrn",
        "net.mcreator.theslumberingomen.client.screens.Goingcrazy",
        "net.mcreator.theslumberingomen.client.screens.Guiltyy",
        "net.mcreator.theslumberingomen.client.screens.Inthedark",
        "net.mcreator.theslumberingomen.client.screens.Frozed",
        "net.mcreator.theslumberingomen.client.screens.Mashdaraku",
        "net.mcreator.theslumberingomen.client.screens.Sfdfd",
        "net.mcreator.theslumberingomen.procedures.Shakey",
        // Man From The Shadow
        "net.mcreator.manfromtheshadow.client.screens.",
        // BOH
        "net.mcreator.boh.client.screens.",
        // ArPhEx / CreepingWoods / SkinBones / Slenderman
        "net.arphex.client.screens.JumpScareOverlay",
        "net.mcreator.creepingwoods.client.screens.StaticOverlayOverlay",
        "net.mcreator.skinandbonesremastered.client.screens.FreezeOverlayOverlay",
        "net.mcreator.slenderman.client.screens.StunnedOverlayOverlay",
        // Sons of Sins camera shake
        "InsanityThrillProcedure"
    );

    private static final List<String> GENERIC_RENDER_TOKENS = List.of(
        "jumpscare", "jscare", "screamer", "jumpredflash",
        "insanityoverlay", "deathoverlaydistort", "lurkstatic",
        "facehuggeroverlay", "staticslenderman"
    );

    static final List<String> DEFAULT_BLOCKED_SCREEN_PATTERNS = List.of(
        "jumpscare", "jscare", "screamer", "killscreen"
    );

    private static final List<String> BUILTIN_SCARE_SCREEN_PREFIXES = List.of(
        "net.mcreator.smile.client.gui.Jumpscare",
        "net.mcreator.theslumberingomen.client.gui.Jumpscare",
        "net.mcreator.boh.client.gui.Killscreen",
        "net.mcreator.boh.client.gui.WitnessUIScreen",
        "net.mcreator.boh.client.gui.ForgivenesScreenScreen"
    );

    private static final List<String> BUILTIN_SCARE_MENU_PREFIXES = List.of(
        "net.mcreator.smile.world.inventory.Jumpscare",
        "net.mcreator.theslumberingomen.world.inventory.Jumpscare",
        "net.mcreator.boh.world.inventory.Killscreen",
        "net.mcreator.boh.world.inventory.WitnessUI",
        "net.mcreator.boh.world.inventory.ForgivenesScreen"
    );

    private static final List<String> BUILTIN_GUI_OVERLAY_TOKENS = List.of(
        "eyesinthedarkness", "jumpscare", "jscare", "screamer", "nightmare", "sanity_overlay"
    );

    private static final List<String> OMEN_SCARE_EFFECT_PREFIXES = List.of(
        "jumpscare", "jsa", "jsb", "jscc", "jsd", "faceme", "staretrigger",
        "shake", "frozenscreen", "crazyiwascrazyonce", "heartattack", "deathtrigger",
        "displayglykarisdeath", "displaymash", "glykarisbrokendeathdisplay",
        "gultytrgr", "frameone", "frametwo", "absolutedread"
    );

    private static final List<String> GENERIC_SCARE_EFFECT_TOKENS = List.of(
        "jumpscare", "jscare", "screamer", "faceme", "staretrigger",
        "frozenscreen", "deathjumpscare", "insanity_faces", "insanityfaces"
    );

    private static final List<String> BUILTIN_SCARE_SOUND_PATTERNS = List.of(
        "arphex:horrorcrash", "arphex:mothscare", "arphex:mothscream",
        "boh:slender_jumpscare", "boh:springtrap_jumpscare", "boh:whiteface_scream",
        "boh:whiteface_laugh", "boh:ben_laughing",
        "creepingwoods:jumpscare", "creepingwoods:entity.hallucination.jumpscare",
        "creepingwoods:entity.slenderman.jumpscare", "creepingwoods:entity.slenderman.static",
        "fear_the_dark:armscream", "fear_the_dark:horror",
        "lightsout:entity.banshee.scream", "lightsout:entity.shrieker.scream",
        "lightsout:entity.screamer.",
        "slenderman:slenderscream",
        "man_from_the_shadow:jumpscare", "man_from_the_shadow:knocking_jumpscare",
        "man_from_the_shadow:knockjumpscare",
        "the_slumbering_omen:altscare", "the_slumbering_omen:darakuscream",
        "the_slumbering_omen:distortedstalkedscreech", "the_slumbering_omen:distortisscream",
        "the_slumbering_omen:glykarisscream", "the_slumbering_omen:nyctosisscream",
        "the_slumbering_omen:shriek", "the_slumbering_omen:spook",
        "the_slumbering_omen:starvedstalkerscream", "the_slumbering_omen:thelostscream",
        "the_slumbering_omen:thelostscreech", "the_slumbering_omen:tsoscream",
        "whispers_of_the_wendigo:scream31",
        "sons_of_sins:ether_scream",
        "midnightlurker:lurkerjumpscare", "midnightlurker:lurkerdeathjumpscare",
        "midnightlurker:lurkerinvisiblejumpscare", "midnightlurker:lurkerscream",
        "midnightlurker:lurkerdistantscream", "midnightlurker:phantom_head_scream",
        "midnightlurker:voidhands_shriek", "midnightlurker:static",
        "thestarvedstalker:jumpscare", "thestarvedstalker:scream",
        "whisperwoods:entity.hidebehind.scare",
        "sanitydim:insanity"
    );

    private static final List<String> GENERIC_SOUND_PATH_TOKENS = List.of(
        "jumpscare", "jscare", "screamer", "screech", "shriek", "jumpsc",
        "stinger", "_scare", "scare_", ".scare", "horrorcrash",
        "chasetheme", "chase_theme", "horror_song", "horror_piano",
        "spooky", "insanity", "cavenoise_", "screm",
        "js01", "js2", "js3", "js4", "js5"
    );

    private static final Set<String> SAFE_EXEMPT_NAMESPACES = Set.of(
        "minecraft", "guardvillagers", "touhou_little_maid", "infinitefeast"
    );

    static final Set<String> BUILTIN_HORROR_NAMESPACES = Set.of(
        "the_knocker", "man", "cave_dweller", "apollyon", "the_obsessed",
        "anomaly", "eyesinthedarkness", "fathomless", "watching",
        "horror_element_mod", "weeping_angels", "sanitydim", "enhancedvisuals",
        "arphex", "boh", "creepingwoods", "fear_the_dark", "john_mod_reborn",
        "lightsout", "skinandbonesremastered", "slenderman",
        "the_flesh_that_hates", "tenebrous_lands", "man_from_the_shadow",
        "the_spider_creeper", "doppelgangermod", "the_slumbering_omen",
        "graveyard", "true_herobrine", "whispering_spirits",
        "whispers_of_the_wendigo", "bread_dweller", "cartoon_dweller",
        "corpse_stalker", "cursed_sheep", "demonic_watcher", "fake_deer",
        "irritator", "mimic_dweller", "mokey", "sons_of_sins", "steve_dweller",
        "the_impersonator", "midnightlurker", "thestarvedstalker", "whisperwoods"
    );

    private static final List<String> GENERIC_HORROR_NS_TOKENS = List.of(
        "dweller", "horror", "stalker", "lurker", "knocker", "slender",
        "herobrine", "wendigo", "omen", "mimic", "impersonator",
        "doppelganger", "nightmare", "spook", "creep"
    );

    private static final Set<String> BUILTIN_JUMPSCARE_DUMMY_ENTITIES = Set.of(
        "the_knocker:knockerstalklooked",
        "arphex:rush_scare"
    );

    private static final List<String> GENERIC_DUMMY_PATH_TOKENS = List.of(
        "jumpscare", "rush_scare", "rushscare", "screamer_dummy", "knockerstalklooked"
    );

    static boolean matches(String id, List<? extends String> patterns) {
        if (id == null || id.isBlank()) return false;
        String lower = id.toLowerCase(Locale.ROOT);
        for (String raw : patterns) {
            if (raw == null || raw.isBlank()) continue;
            String pattern = raw.trim().toLowerCase(Locale.ROOT);
            if (pattern.endsWith(":") ? lower.startsWith(pattern) : lower.contains(pattern)) return true;
        }
        return false;
    }

    static boolean blockShader(String id, List<? extends String> blocked, List<? extends String> allowed) {
        return !matches(id, allowed) && matches(id, blocked);
    }

    static boolean blockedTitle(Component text, List<? extends String> namespaces) {
        if (text == null || namespaces.isEmpty()) return false;
        return text.<Boolean>visit((style, part) -> {
            if (!part.isEmpty()) {
                String ns = style.getFont().getNamespace();
                for (String entry : namespaces)
                    if (ns.equalsIgnoreCase(entry.trim())) return Optional.of(true);
            }
            return Optional.empty();
        }, Style.EMPTY).orElse(false);
    }

    private static String extractHandlerClass(String desc) {
        String s = desc.trim();
        if (s.startsWith("ASM:")) {
            s = s.substring(4).trim();
        }
        if (s.startsWith("class ")) {
            s = s.substring(6).trim();
        }
        if (s.startsWith("static ")) {
            s = s.substring(7).trim();
        }
        int sp = s.indexOf(' ');
        int paren = s.indexOf('(');
        int end = s.length();
        if (sp >= 0 && sp < end) end = sp;
        if (paren >= 0 && paren < end) end = paren;
        return s.substring(0, end).trim();
    }

    private static boolean isExemptClass(String className) {
        if (className == null || className.isBlank()) return true;
        return className.startsWith("local.feast.")
            || className.startsWith("net.minecraft.")
            || className.startsWith("net.minecraftforge.");
    }

    static String matchRenderListener(String desc, List<? extends String> configPrefixes, boolean genericEnabled) {
        if (desc == null || desc.isBlank()) return null;
        String handler = extractHandlerClass(desc);
        if (isExemptClass(handler)) return null;
        if (configPrefixes != null) {
            for (String prefix : configPrefixes) {
                if (prefix != null && !prefix.isBlank() && desc.contains(prefix)) {
                    return prefix;
                }
            }
        }
        if (!genericEnabled) return null;
        for (String prefix : BUILTIN_RENDER_LISTENER_PREFIXES) {
            if (desc.contains(prefix)) {
                return prefix;
            }
        }
        String lower = handler.toLowerCase(Locale.ROOT);
        for (String token : GENERIC_RENDER_TOKENS) {
            if (lower.contains(token)) {
                return "heuristic:" + token;
            }
        }
        return null;
    }

    static boolean isBlockedScareScreen(String className, List<? extends String> configPatterns, boolean genericEnabled) {
        if (isExemptClass(className)) return false;
        String lower = className.toLowerCase(Locale.ROOT);
        if (configPatterns != null) {
            for (String raw : configPatterns) {
                if (raw == null || raw.isBlank()) continue;
                if (lower.contains(raw.trim().toLowerCase(Locale.ROOT))) return true;
            }
        }
        if (!genericEnabled) return false;
        for (String prefix : BUILTIN_SCARE_SCREEN_PREFIXES) {
            if (className.startsWith(prefix)) return true;
        }
        if (className.startsWith("net.mcreator.creepingwoods.client.gui.") && lower.contains("jumpscare")) {
            return true;
        }
        for (String token : DEFAULT_BLOCKED_SCREEN_PATTERNS) {
            if (lower.contains(token)) return true;
        }
        return false;
    }

    static boolean isBlockedScareMenu(String className, boolean genericEnabled) {
        if (!genericEnabled || isExemptClass(className)) return false;
        String lower = className.toLowerCase(Locale.ROOT);
        for (String prefix : BUILTIN_SCARE_MENU_PREFIXES) {
            if (className.startsWith(prefix)) return true;
        }
        if (className.startsWith("net.mcreator.creepingwoods.world.inventory.") && lower.contains("jumpscare")) {
            return true;
        }
        for (String token : DEFAULT_BLOCKED_SCREEN_PATTERNS) {
            if (lower.contains(token)) return true;
        }
        return false;
    }

    static boolean isBlockedGuiOverlay(String overlayId, List<? extends String> configPatterns, boolean genericEnabled) {
        if (overlayId == null || overlayId.isBlank()) return false;
        String lower = overlayId.toLowerCase(Locale.ROOT);
        if (matches(lower, configPatterns)) return true;
        if (!genericEnabled || lower.startsWith("minecraft:") || lower.startsWith("infinitefeast:")) {
            return false;
        }
        for (String token : BUILTIN_GUI_OVERLAY_TOKENS) {
            if (lower.contains(token)) return true;
        }
        return false;
    }

    static boolean isScareMobEffect(ResourceLocation id, boolean genericEnabled) {
        if (!genericEnabled || id == null) return false;
        String ns = id.getNamespace().toLowerCase(Locale.ROOT);
        if (SAFE_EXEMPT_NAMESPACES.contains(ns)) return false;
        String path = id.getPath().toLowerCase(Locale.ROOT);

        switch (ns) {
            case "the_slumbering_omen" -> {
                for (String prefix : OMEN_SCARE_EFFECT_PREFIXES) {
                    if (path.startsWith(prefix)) return true;
                }
            }
            case "midnightlurker" -> {
                if (path.contains("insanity") || path.contains("static") || path.contains("amnesia")) return true;
            }
            case "man_from_the_shadow" -> {
                if (path.contains("jumpscare") || path.contains("madness")) return true;
            }
            case "creepingwoods" -> {
                if (path.contains("insanity") || path.contains("static")) return true;
            }
            case "boh" -> {
                if (path.contains("face_hugger") || path.contains("facehugger")
                    || path.contains("slender_influence") || path.contains("slenderinfluence")
                    || path.contains("witness")) return true;
            }
            case "slenderman" -> {
                if (path.contains("stunned")) return true;
            }
            case "skinandbonesremastered" -> {
                if (path.contains("frozen_slaughter") || path.contains("frozenslaughter")) return true;
            }
            case "whispers_of_the_wendigo" -> {
                if (path.contains("insanity")) return true;
            }
            default -> {}
        }

        for (String token : GENERIC_SCARE_EFFECT_TOKENS) {
            if (path.contains(token)) return true;
        }
        return false;
    }

    static boolean isHorrorSoundNamespace(String soundId) {
        if (soundId == null || soundId.isBlank()) return false;
        String lower = soundId.toLowerCase(Locale.ROOT);
        int colon = lower.indexOf(':');
        if (colon <= 0) return false;
        String ns = lower.substring(0, colon);
        if (SAFE_EXEMPT_NAMESPACES.contains(ns)) return false;
        if (BUILTIN_HORROR_NAMESPACES.contains(ns)) return true;
        for (String token : GENERIC_HORROR_NS_TOKENS) {
            if (ns.contains(token)) return true;
        }
        return false;
    }

    static boolean shouldMuteSound(
        String soundId,
        List<? extends String> configPatterns,
        List<? extends String> extraExactIds,
        boolean genericEnabled
    ) {
        return shouldMuteSound(soundId, configPatterns, extraExactIds, genericEnabled, genericEnabled);
    }

    static boolean shouldMuteSound(
        String soundId,
        List<? extends String> configPatterns,
        List<? extends String> extraExactIds,
        boolean genericEnabled,
        boolean muteAllHorrorAudio
    ) {
        if (soundId == null || soundId.isBlank()) return false;
        String lower = soundId.toLowerCase(Locale.ROOT);
        if (matches(lower, configPatterns)) return true;
        if (extraExactIds != null) {
            for (String exact : extraExactIds) {
                if (exact != null && !exact.isBlank() && lower.equals(exact.trim().toLowerCase(Locale.ROOT))) {
                    return true;
                }
            }
        }
        if (lower.startsWith("minecraft:") || lower.startsWith("infinitefeast:")) {
            return false;
        }
        if (muteAllHorrorAudio && isHorrorSoundNamespace(lower)) {
            return true;
        }
        if (!genericEnabled) {
            return false;
        }
        for (String pattern : BUILTIN_SCARE_SOUND_PATTERNS) {
            if (lower.contains(pattern)) return true;
        }
        int colon = lower.indexOf(':');
        String path = colon >= 0 ? lower.substring(colon + 1) : lower;
        for (String token : GENERIC_SOUND_PATH_TOKENS) {
            if (path.contains(token)) return true;
        }
        return false;
    }

    static boolean isHorrorEntity(ResourceLocation id, List<? extends String> configNamespaces, boolean genericEnabled) {
        if (id == null) return false;
        String ns = id.getNamespace().toLowerCase(Locale.ROOT);
        if (SAFE_EXEMPT_NAMESPACES.contains(ns)) return false;
        if (configNamespaces != null) {
            for (String entry : configNamespaces) {
                if (entry != null && entry.trim().equalsIgnoreCase(ns)) return true;
            }
        }
        if (!genericEnabled) return false;
        if (BUILTIN_HORROR_NAMESPACES.contains(ns)) return true;
        for (String token : GENERIC_HORROR_NS_TOKENS) {
            if (ns.contains(token)) return true;
        }
        return false;
    }

    static boolean isJumpscareDummy(ResourceLocation id, List<? extends String> configDummyIds, boolean genericEnabled) {
        if (id == null) return false;
        String ns = id.getNamespace().toLowerCase(Locale.ROOT);
        if (SAFE_EXEMPT_NAMESPACES.contains(ns)) return false;
        String full = id.toString().toLowerCase(Locale.ROOT);
        if (configDummyIds != null) {
            for (String entry : configDummyIds) {
                if (entry != null && entry.trim().equalsIgnoreCase(full)) return true;
            }
        }
        if (!genericEnabled) return false;
        if (BUILTIN_JUMPSCARE_DUMMY_ENTITIES.contains(full)) return true;
        String path = id.getPath().toLowerCase(Locale.ROOT);
        for (String token : GENERIC_DUMMY_PATH_TOKENS) {
            if (path.contains(token)) return true;
        }
        return false;
    }
}

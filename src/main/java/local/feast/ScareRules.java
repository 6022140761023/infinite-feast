package local.feast;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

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
}

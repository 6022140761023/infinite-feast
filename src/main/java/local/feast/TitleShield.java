package local.feast;

import java.lang.reflect.Field;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

/** Only loaded on the physical client. Cache the two 1.20.1 mappings, never the player GUI. */
final class TitleShield {
    private Field title, subtitle;
    private boolean disabled;

    boolean disabled() { return disabled; }

    boolean blocked(Gui gui) throws ReflectiveOperationException {
        if (disabled) return false;
        try {
            if (title == null) {
                title = ObfuscationReflectionHelper.findField(Gui.class, "f_93001_");
                subtitle = ObfuscationReflectionHelper.findField(Gui.class, "f_93002_");
            }
            var namespaces = FeastConfig.blockTitleFontNamespaces();
            return ScareRules.blockedTitle((Component) title.get(gui), namespaces)
                || ScareRules.blockedTitle((Component) subtitle.get(gui), namespaces);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            disabled = true;
            throw ex;
        }
    }
}

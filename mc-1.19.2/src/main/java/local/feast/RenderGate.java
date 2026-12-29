package local.feast;

import java.util.Arrays;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraftforge.eventbus.EventBus;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventListenerHelper;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventListener;

final class RenderGate {
    private RenderGate() {}

    static int busId(EventBus bus) throws ReflectiveOperationException {
        var field = EventBus.class.getDeclaredField("busID");
        field.setAccessible(true);
        return field.getInt(bus);
    }

    static void install(int id, Class<?> event, Function<String,String> match, Predicate<String> active,
                        Consumer<String> installed, Consumer<String> blocked) {
        var list = EventListenerHelper.getListenerList(event);
        var priority = EventPriority.NORMAL;
        for (var listener : list.getListeners(id)) {
            if (listener instanceof EventPriority phase) {
                priority = phase;
                continue;
            }
            if (listener instanceof Gate) continue;
            var prefix = match.apply(listener.toString());
            if (prefix == null) continue;
            var gate = new Gate(listener, prefix, active, blocked);
            list.unregister(id, listener);
            // An inherited listener still present belongs to its parent. Do not duplicate it.
            if (Arrays.asList(list.getListeners(id)).contains(listener)) continue;
            try {
                list.register(id, priority, gate);
            } catch (RuntimeException | LinkageError failure) {
                list.register(id, priority, listener);
                throw failure;
            }
            installed.accept(prefix);
        }
    }

    private record Gate(IEventListener original, String prefix, Predicate<String> active,
                        Consumer<String> blocked) implements IEventListener {
        @Override public void invoke(Event event) {
            if (active.test(prefix)) blocked.accept(prefix);
            else original.invoke(event);
        }
    }
}

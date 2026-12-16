package com.hbm.port.overlay;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;

/**
 * Client-side state of the original {@code RenderInfoSystem}: one entry per id, replaced
 * when the same id is pushed again, expired once {@code start + millis} has passed.
 * Entries render longest-lived last (the original {@code InfoEntry.compareTo} compares
 * {@code millis} ascending) with the original alpha ramp. This class is common-safe (pure
 * data); only the client renderer reads it for drawing.
 */
public final class InformClientState {
    public record Entry(Component text, long start, int millis, int color) {
        public boolean expired(long now) {
            return start + millis < now;
        }

        /** {@code alpha = clamp(510 * (millis - elapsed) / millis, 5, 255)} in the original. */
        public int alpha(long now) {
            long elapsed = now - start;
            long value = millis == 0 ? 255 : 510L * (millis - elapsed) / millis;
            return (int) Math.max(Math.min(value, 255), 5);
        }
    }

    private static final Map<Integer, Entry> ENTRIES = new HashMap<>();
    private static int nextAutoId = 1000;

    private InformClientState() { }

    /** Push with an explicit id, replacing any entry under that id (the original did the same). */
    public static void push(Component text, int id, int millis, long now) {
        int duration = millis == 0 ? 1000 : millis;
        synchronized (ENTRIES) {
            ENTRIES.put(id, new Entry(text, now, duration, 0xffffff));
        }
    }

    public static void push(Component text, int millis, long now) {
        push(text, nextAutoId++, millis, now);
    }

    /** Live entries sorted ascending by duration, as the original {@code Collections.sort}. */
    public static List<Entry> active(long now) {
        synchronized (ENTRIES) {
            ENTRIES.values().removeIf(entry -> entry.expired(now));
            List<Entry> list = new ArrayList<>(ENTRIES.values());
            list.sort(Comparator.comparingInt(Entry::millis));
            return list;
        }
    }

    public static void clear() {
        synchronized (ENTRIES) {
            ENTRIES.clear();
        }
    }
}

package com.yosip.client.util;

import com.yosip.client.core.Module;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class Notifier {
    public static final class Note {
        public final String title, text;
        public final long created = System.currentTimeMillis();

        Note(String title, String text) {
            this.title = title;
            this.text = text;
        }
    }

    private static final List<Note> NOTES = new ArrayList<>();
    public static boolean enabled = false;
    public static boolean toggles = true;
    public static long durationMs = 2500;

    private Notifier() {}

    public static void push(String title, String text) {
        if (!enabled) return;
        NOTES.add(new Note(title, text));
        if (NOTES.size() > 6) NOTES.removeFirst();
    }

    public static void moduleToggled(Module m) {
        if (toggles) push(m.name, m.isEnabled() ? "включён" : "выключен");
    }

    public static List<Note> active() {
        long now = System.currentTimeMillis();
        for (Iterator<Note> it = NOTES.iterator(); it.hasNext(); ) {
            if (now - it.next().created > durationMs) it.remove();
        }
        return NOTES;
    }
}

package dev.vibecode.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Saved setups ("profiles"): modules, settings, keybinds, stars, HUD layout,
 * theme and HUD look. The GUI only needs the names and four actions, so the
 * Minecraft layer supplies the store and this package stays engine agnostic.
 */
public final class Profiles {
    public interface Store {
        List<String> names();

        boolean save(String name);

        boolean load(String name);

        boolean delete(String name);
    }

    private static final List<String> NAMES = new ArrayList<>();
    private static Store store;

    public static void setStore(Store value) {
        store = value;
        refresh();
    }

    public static boolean available() {
        return store != null;
    }

    /** Re-reads the stored names; called when the page opens and after writes. */
    public static void refresh() {
        NAMES.clear();
        if (store == null) {
            return;
        }
        for (String name : store.names()) {
            if (name != null && !name.isBlank()) {
                NAMES.add(name);
            }
        }
        NAMES.sort(String.CASE_INSENSITIVE_ORDER);
    }

    public static List<String> names() {
        return Collections.unmodifiableList(NAMES);
    }

    public static boolean exists(String name) {
        return match(name) != null;
    }

    public static boolean save(String name) {
        String clean = clean(name);
        if (store == null || clean.isEmpty()) {
            return false;
        }
        boolean saved = store.save(clean);
        if (saved) {
            refresh();
        }
        return saved;
    }

    public static boolean load(String name) {
        String stored = match(name);
        return stored != null && store.load(stored);
    }

    public static boolean delete(String name) {
        String stored = match(name);
        if (stored == null || !store.delete(stored)) {
            return false;
        }
        refresh();
        return true;
    }

    /** Stored name matching the query regardless of case, or null. */
    private static String match(String name) {
        if (name == null) {
            return null;
        }
        String wanted = name.trim();
        for (String stored : NAMES) {
            if (stored.equalsIgnoreCase(wanted)) {
                return stored;
            }
        }
        return null;
    }

    /** Keeps a typed name usable as a file name and readable in the list. */
    public static String clean(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char ch : raw.trim().toCharArray()) {
            if (sb.length() >= 18) {
                break;
            }
            boolean allowed = Character.isLetterOrDigit(ch) || ch == ' ' || ch == '-' || ch == '_';
            if (allowed) {
                sb.append(ch);
            }
        }
        return sb.toString().trim();
    }

    private Profiles() {
    }
}

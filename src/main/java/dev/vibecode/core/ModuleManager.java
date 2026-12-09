package dev.vibecode.core;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;

/** Holds every registered module and the search/category queries the GUI uses. */
public final class ModuleManager {
    private static final Map<String, Module> MODULES = new LinkedHashMap<>();
    private static Runnable saveHook = () -> {
    };
    private static BiConsumer<String, Boolean> toggleHook = (name, on) -> {
    };

    private ModuleManager() {
    }

    public static void setSaveHook(Runnable hook) {
        saveHook = hook;
    }

    public static void setToggleHook(BiConsumer<String, Boolean> hook) {
        toggleHook = hook;
    }

    /** Called after a module changes state, used for the HUD notifications. */
    public static void notifyToggle(Module module) {
        toggleHook.accept(module.name(), module.isEnabled());
    }

    public static void saveSoon() {
        saveHook.run();
    }

    public static void register(Module module) {
        MODULES.put(module.id(), module);
    }

    public static List<Module> all() {
        return new ArrayList<>(MODULES.values());
    }

    public static Module get(String id) {
        return MODULES.get(id);
    }

    public static List<Module> byCategory(Category category) {
        List<Module> list = new ArrayList<>();
        for (Module module : MODULES.values()) {
            if (module.category() == category) {
                list.add(module);
            }
        }
        return list;
    }

    /**
     * Ranked search: every word must match, in any order. An exact name beats a
     * prefix, which beats a word start, a loose name hit, the id, the category
     * and finally the description. Ties stay alphabetical.
     */
    public static List<Module> search(String query) {
        String needle = query.trim().toLowerCase(Locale.ROOT);
        if (needle.isEmpty()) {
            return all();
        }
        String[] words = needle.split("\\s+");
        List<Module> matches = new ArrayList<>();
        Map<Module, Integer> scores = new LinkedHashMap<>();
        for (Module module : MODULES.values()) {
            int total = 0;
            boolean matched = true;
            for (String word : words) {
                int rank = rank(module, word);
                if (rank < 0) {
                    matched = false;
                    break;
                }
                total += rank;
            }
            if (matched) {
                matches.add(module);
                scores.put(module, total);
            }
        }
        matches.sort(Comparator.comparingInt((Module module) -> scores.get(module))
                .thenComparing(Module::name, String.CASE_INSENSITIVE_ORDER));
        return matches;
    }

    /**
     * Lower is a better match; -1 means the word does not match this module.
     * A plain plural ("coords") also tries its stem ("coord"), so a typed plural
     * still finds "Coordinates".
     */
    private static int rank(Module module, String word) {
        int direct = rankExact(module, word);
        if (direct >= 0) {
            return direct;
        }
        if (word.length() >= 4 && word.endsWith("s")) {
            int stem = rankExact(module, word.substring(0, word.length() - 1));
            if (stem >= 0) {
                return stem + 1;
            }
        }
        return -1;
    }

    private static int rankExact(Module module, String word) {
        String name = module.name().toLowerCase(Locale.ROOT);
        String id = module.id().toLowerCase(Locale.ROOT);
        String description = module.description().toLowerCase(Locale.ROOT);
        String category = module.category().label.toLowerCase(Locale.ROOT);
        if (name.equals(word)) {
            return 0;
        }
        if (name.startsWith(word)) {
            return 1;
        }
        if (id.startsWith(word) || name.contains(" " + word)) {
            return 2;
        }
        if (name.contains(word)) {
            return 3;
        }
        if (id.contains(word)) {
            return 4;
        }
        if (category.startsWith(word)) {
            return 5;
        }
        if (category.contains(word)) {
            return 6;
        }
        if (description.contains(word)) {
            return 7;
        }
        return -1;
    }

    /** Other modules that already use this key, for the shared-bind warning. */
    public static List<Module> sharingKey(Module module, int key) {
        List<Module> list = new ArrayList<>();
        if (key == Module.UNBOUND) {
            return list;
        }
        for (Module other : MODULES.values()) {
            if (other != module && other.key() == key) {
                list.add(other);
            }
        }
        list.sort(Comparator.comparing(Module::name, String.CASE_INSENSITIVE_ORDER));
        return list;
    }

    public static int enabledCount() {
        int count = 0;
        for (Module module : MODULES.values()) {
            if (module.isEnabled()) {
                count++;
            }
        }
        return count;
    }

    public static void clear() {
        MODULES.clear();
    }
}

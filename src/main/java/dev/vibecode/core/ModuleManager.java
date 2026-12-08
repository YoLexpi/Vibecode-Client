package dev.vibecode.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Holds every registered module and the search/category queries the GUI uses. */
public final class ModuleManager {
    private static final Map<String, Module> MODULES = new LinkedHashMap<>();
    private static Runnable saveHook = () -> {
    };

    private ModuleManager() {
    }

    public static void setSaveHook(Runnable hook) {
        saveHook = hook;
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

    public static List<Module> search(String query) {
        List<Module> list = new ArrayList<>();
        String needle = query.trim().toLowerCase(Locale.ROOT);
        for (Module module : MODULES.values()) {
            if (needle.isEmpty()
                    || module.name().toLowerCase(Locale.ROOT).contains(needle)
                    || module.description().toLowerCase(Locale.ROOT).contains(needle)) {
                list.add(module);
            }
        }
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

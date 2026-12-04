package data.scripts.util;

import com.fs.starfarer.api.Global;
import java.util.HashMap;
import java.util.Map;
import lunalib.lunaSettings.LunaSettings;

/**
 * Small LunaSettings cache to avoid repeated modManager checks and map lookups per frame.
 * Refreshes every 2 seconds or on demand.
 */
public class LunaCache {
    private static final Map<String, Object> cache = new HashMap<>();
    private static long lastRefresh = 0L;

    private static void refreshIfNeeded() {
        if (cache.isEmpty()) return;
        long sysNow = System.currentTimeMillis();
        if (sysNow - lastRefresh < 2000) return;
        cache.clear();
        lastRefresh = sysNow;
    }

    public static Boolean getBoolean(String mod, String id) {
        refreshIfNeeded();
        String key = "b:" + mod + ":" + id;
        if (cache.containsKey(key)) return (Boolean) cache.get(key);
        Boolean val = null;
        if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
            val = LunaSettings.getBoolean(mod, id);
        }
        cache.put(key, val);
        return val;
    }

    public static Integer getInt(String mod, String id) {
        refreshIfNeeded();
        String key = "i:" + mod + ":" + id;
        if (cache.containsKey(key)) return (Integer) cache.get(key);
        Integer val = null;
        if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
            val = LunaSettings.getInt(mod, id);
        }
        cache.put(key, val);
        return val;
    }

    public static Float getFloat(String mod, String id) {
        refreshIfNeeded();
        String key = "f:" + mod + ":" + id;
        if (cache.containsKey(key)) return (Float) cache.get(key);
        Float val = null;
        if (Global.getSettings().getModManager().isModEnabled("lunalib")) {
            val = LunaSettings.getFloat(mod, id);
        }
        cache.put(key, val);
        return val;
    }

    public static void clear() { cache.clear(); }
}

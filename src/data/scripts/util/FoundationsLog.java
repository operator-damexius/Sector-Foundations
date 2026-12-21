package data.scripts.util;

import com.fs.starfarer.api.Global;
import java.util.HashSet;
import java.util.Set;

/** Throttled logging for guarded API calls: each key logs once per game session. */
public final class FoundationsLog {

    private static final Set<String> SEEN = new HashSet<>();

    private FoundationsLog() {}

    public static void warnOnce(String key, String message, Throwable t) {
        if (key == null || !SEEN.add(key)) return;
        try {
            Global.getLogger(FoundationsLog.class).warn(message, t);
        } catch (Throwable ignored) {
            // Logger unavailable (e.g. during early load); nothing else to do.
        }
    }

    public static void warn(String message, Throwable t) {
        try {
            Global.getLogger(FoundationsLog.class).warn(message, t);
        } catch (Throwable ignored) {
        }
    }
}

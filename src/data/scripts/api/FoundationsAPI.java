package data.scripts.api;

/**
 * Central API entry point for Sector Foundations.
 * Other mods: guard all calls with isModEnabled("sector_foundations"),
 * and check getVersion() for compatibility (format "1.4.5").
 *
 * <p>Sub-APIs: {@link FoundationsRegistryAPI}, {@link FoundationsRecipeAPI},
 * {@link FoundationsNetworkAPI}, {@link FoundationsEventAPI}, {@link FoundationsTooltipAPI},
 * {@link FoundationsSupportAPI}, {@link FoundationsEconomyAPI}, {@link FoundationsConditionsAPI}.
 */
public class FoundationsAPI {

    public static final String MOD_ID = "sector_foundations";
    public static final String VERSION = "1.4.6";
    public static final int MAJOR = 1;
    public static final int MINOR = 4;
    public static final int PATCH = 6;

    /** Version string "1.4.5" — compare or parse for compatibility checks. */
    public static String getVersion() { return VERSION; }

    /** True if otherVersion is at least major.minor (patch ignored). Format "1.4.x". */
    public static boolean isCompatible(String otherVersion) {
        if (otherVersion == null) return false;
        String[] p = otherVersion.split("\\.");
        try {
            int maj = Integer.parseInt(p[0]);
            int min = p.length > 1 ? Integer.parseInt(p[1]) : 0;
            return (maj == MAJOR && min >= MINOR) || (maj > MAJOR);
        } catch (Exception e) {
            return false;
        }
    }

    /** True if this mod is enabled — use before any other Foundations*API call. */
    public static boolean isEnabled() {
        try {
            return com.fs.starfarer.api.Global.getSettings()
                    .getModManager().isModEnabled(MOD_ID);
        } catch (Exception e) {
            return false;
        }
    }
}

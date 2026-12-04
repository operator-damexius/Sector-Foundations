package data.scripts.api;

/**
 * NETWORK API - delegates to {@link FoundationsRegistryAPI} (single source of truth).
 * Kept for backwards compatibility - prefer RegistryAPI directly.
 */
public class FoundationsNetworkAPI {
    public static void registerNetworkIndustry(String industryId) {
        FoundationsRegistryAPI.register(industryId, 1, true);
    }
    public static boolean isFoundationsIndustry(String id) {
        return FoundationsRegistryAPI.isFoundationsIndustry(id);
    }
}

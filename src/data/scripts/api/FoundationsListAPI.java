package data.scripts.api;

import java.util.*;

/**
 * List organization API - paginates and groups recipes by tech/manufacturer.
 * Centralizes PAGE_SIZE=9 logic used by Tech/Domain dialogs and Building panel.
 */
public class FoundationsListAPI {
    public static final int PAGE_SIZE = 9;

    public static int getPages(int total) { return (total + PAGE_SIZE - 1) / PAGE_SIZE; }
    public static int getPages(List<?> list) { return getPages(list == null ? 0 : list.size()); }

    public static <T> List<T> getPage(List<T> all, int page) {
        if (all == null) return new ArrayList<>();
        int pages = getPages(all);
        if (page < 0) page = 0;
        if (page >= pages) page = Math.max(0, pages-1);
        int s = page * PAGE_SIZE;
        int e = Math.min(s + PAGE_SIZE, all.size());
        if (s >= e) return new ArrayList<>();
        return new ArrayList<>(all.subList(s, e));
    }

    /** Group by tech/manufacturer brand */
    public static Map<String, List<FoundationsRecipe>> organizeByTech(List<FoundationsRecipe> recs) {
        Map<String, List<FoundationsRecipe>> m = new LinkedHashMap<>();
        if (recs == null) return m;
        for (FoundationsRecipe r : recs) {
            String k = r.tech == null ? "Unknown" : r.tech;
            if (!m.containsKey(k)) m.put(k, new ArrayList<>());
            m.get(k).add(r);
        }
        return m;
    }

    public static List<String> getBrands(List<FoundationsRecipe> recs) {
        return new ArrayList<>(organizeByTech(recs).keySet());
    }
}

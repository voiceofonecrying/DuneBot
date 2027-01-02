package caches;

import java.io.IOException;
import java.util.List;
import java.util.Map;

public final class MoritaniTerrorTokensCache {
    private static final String NAME = "MoritaniTerror";
    private static final String CSV_PATH = "cards/moritani.csv";

    static {
        try {
            CardCache.loadCardMap(NAME, CSV_PATH);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private MoritaniTerrorTokensCache() {}

    public static List<String> getNames() {
        return CardCache.getNames(NAME);
    }

    public static Map<String, String> getCardInfo(String id) {
        return CardCache.getCardInfo(NAME, id);
    }

    public static String getName(String id) {
        return getCardInfo(id).getOrDefault("Name", id);
    }

    public static String getDescription(String id) {
        return getCardInfo(id).getOrDefault("Description", "");
    }
}

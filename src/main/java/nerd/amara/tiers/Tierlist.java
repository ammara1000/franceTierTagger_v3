package nerd.amara.tiers;

import java.util.Locale;

public enum Tierlist {
    FRANCETIERS("FranceTiers", "frtl", ""),
    SUB_FRANCETIERS("Sub-FranceTiers", "subfrtl", "subfrtl:");

    private final String displayName;
    private final String apiId;
    private final String cachePrefix;

    Tierlist(String displayName, String apiId, String cachePrefix) {
        this.displayName = displayName;
        this.apiId = apiId;
        this.cachePrefix = cachePrefix;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getApiId() {
        return apiId;
    }

    public String cacheKey(String pseudo) {
        return cachePrefix + (pseudo == null ? "" : pseudo.toLowerCase(Locale.ROOT));
    }

    public Tierlist other() {
        return this == FRANCETIERS ? SUB_FRANCETIERS : FRANCETIERS;
    }
}

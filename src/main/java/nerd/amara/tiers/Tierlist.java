package nerd.amara.tiers;

import java.util.Locale;

public enum Tierlist {
    FRANCETIERS("FranceTiers", "", ""),
    SUB_FRANCETIERS("Sub-FranceTiers", "&mode=subfrtl", "subfrtl:");

    private final String displayName;
    private final String urlSuffix;
    private final String cachePrefix;

    Tierlist(String displayName, String urlSuffix, String cachePrefix) {
        this.displayName = displayName;
        this.urlSuffix = urlSuffix;
        this.cachePrefix = cachePrefix;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getUrlSuffix() {
        return urlSuffix;
    }

    public String cacheKey(String pseudo) {
        return cachePrefix + (pseudo == null ? "" : pseudo.toLowerCase(Locale.ROOT));
    }

    public Tierlist other() {
        return this == FRANCETIERS ? SUB_FRANCETIERS : FRANCETIERS;
    }
}

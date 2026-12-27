package nerd.amara.tiers;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ApiPlayer {
    private static final String DEFAULT_REGION = "EU";
    private static final List<Gamemode> MAIN_MODES = List.of(
            GamemodeType.DIASMP, GamemodeType.POT, GamemodeType.NETHPOT,
            GamemodeType.SMP, GamemodeType.SWORD, GamemodeType.CRYSTAL,
            GamemodeType.AXE, GamemodeType.UHC, GamemodeType.MACE);
    private static final List<Gamemode> SUB_MODES = Arrays.stream(SubGamemodeType.values())
            .filter(mode -> !mode.isAll() && !mode.isOff())
            .map(Gamemode.class::cast)
            .toList();

    public String uuid;
    public String name;
    public String region;
    public Map<String, ApiTierlist> lists;

    public static class ApiTierlist {
        public Integer points;
        public Integer rank;
        public Map<String, ApiTier> tiers;
    }

    public static class ApiTier {
        public String tier;
        public String peak;
        public Integer peak_points;
        public boolean retired;
    }

    public PlayerInfo toPlayerInfo(Tierlist tierlist, String pseudo) {
        PlayerInfo info = new PlayerInfo();
        info.pseudo = pseudo;
        info.uuid = uuid;
        info.region = region == null || region.isBlank() ? DEFAULT_REGION : region;
        info.tiers = new LinkedHashMap<>();
        info.retired_tiers = new ArrayList<>();

        ApiTierlist list = lists == null ? null : lists.get(tierlist.getApiId());
        if (list == null) {
            return info;
        }
        info.total_points = list.points == null ? null : list.points.toString();
        info.global_rank = list.rank == null ? null : list.rank.toString();
        if (list.tiers == null) {
            return info;
        }
        for (Gamemode mode : tierlist == Tierlist.SUB_FRANCETIERS ? SUB_MODES : MAIN_MODES) {
            String category = mode.getDisplayName();
            ApiTier source = list.tiers.get(category.toLowerCase(Locale.ROOT));
            if (source != null && source.tier != null) {
                info.tiers.put(category, toTier(source, category));
            }
        }
        return info;
    }

    private static Tier toTier(ApiTier source, String category) {
        Tier tier = new Tier();
        tier.category = category;
        tier.tier = source.retired ? "R" + source.tier : source.tier;
        tier.peak_tier = source.tier.equals(source.peak) ? tier.tier : source.peak;
        tier.peak_points = source.peak_points;
        return tier;
    }
}

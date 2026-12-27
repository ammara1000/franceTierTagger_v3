package nerd.amara;

import nerd.amara.tiers.ApiPlayer;
import nerd.amara.tiers.PlayerInfo;
import nerd.amara.tiers.Tierlist;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.regex.Pattern;

public class RequestManager {
    private static final String BATCH_URL = "https://francetiers.fr/api/v1/players/batch";
    private static final long BATCH_DELAY_MILLIS = 200L;
    private static final long FORCE_REFRESH_COOLDOWN_MILLIS = 30 * 1000L;
    private static final Pattern PSEUDO_PATTERN = Pattern.compile("^\\.?\\w{1,16}$");

    private static final PlayerBatcher batcher = new PlayerBatcher(RequestManager::send, RequestManager::store, BATCH_DELAY_MILLIS);
    private static final Map<String, Long> lastForceRefresh = new ConcurrentHashMap<>();

    static class BatchRequest {
        final List<RequestedPlayer> players = new ArrayList<>();
    }

    static class RequestedPlayer {
        final String uuid;
        final String name;

        RequestedPlayer(PlayerRef player) {
            this.uuid = player.uuid() == null ? null : player.uuid().toString();
            this.name = player.pseudo();
        }
    }

    static class BatchResponse {
        List<ApiPlayer> players;
    }

    static Http.HttpResult<List<ApiPlayer>> send(List<PlayerRef> players) {
        BatchRequest request = new BatchRequest();
        players.forEach(player -> request.players.add(new RequestedPlayer(player)));
        return Http.postJson(BATCH_URL, request, BatchResponse.class).map(response -> response.players);
    }

    private static void store(PlayerRef player, Http.HttpResult<ApiPlayer> result) {
        if (result.status == Http.Status.RATE_LIMITED) {
            return;
        }
        for (Tierlist tierlist : Tierlist.values()) {
            String key = tierlist.cacheKey(player.pseudo());
            if (result.status == Http.Status.OK) {
                PlayerInfoCache.putFound(key, toPlayerInfo(player, result.data, tierlist));
            } else if (result.status == Http.Status.NOT_FOUND) {
                PlayerInfoCache.putNotFound(key);
            } else {
                PlayerInfoCache.putError(key, result.status);
            }
        }
        if (result.status == Http.Status.OK) {
            TierSuffixCache.invalidate(player.pseudo());
        }
    }

    static PlayerInfo toPlayerInfo(PlayerRef player, ApiPlayer data, Tierlist tierlist) {
        boolean online = player.uuid() != null;
        return data.toPlayerInfo(tierlist, online || data.name == null ? player.pseudo() : data.name);
    }

    private static boolean isValid(PlayerRef player) {
        return player.pseudo() != null && PSEUDO_PATTERN.matcher(player.pseudo()).matches();
    }

    private static void dispatchOnClient(Runnable action) {
        Minecraft client = Minecraft.getInstance();
        if (client.isSameThread()) {
            action.run();
        } else {
            client.execute(action);
        }
    }

    public static void prefetch(PlayerRef player, Tierlist tierlist) {
        if (isValid(player) && PlayerInfoCache.isExpired(tierlist.cacheKey(player.pseudo()))) {
            batcher.request(player, false);
        }
    }

    public static void loadPlayerInfo(PlayerRef player, Tierlist tierlist, Consumer<PlayerInfo> onSuccess, Consumer<Http.Status> onError) {
        fetch(player, tierlist, false, onSuccess, onError);
    }

    public static void requestPlayerInfo(PlayerRef player, Tierlist tierlist, Consumer<PlayerInfo> onSuccess, Consumer<Http.Status> onError) {
        fetch(player, tierlist, true, onSuccess, onError);
    }

    private static void fetch(PlayerRef player, Tierlist tierlist, boolean interactive, Consumer<PlayerInfo> onSuccess, Consumer<Http.Status> onError) {
        if (!isValid(player)) {
            dispatchOnClient(() -> onError.accept(Http.Status.NOT_FOUND));
            return;
        }

        String key = tierlist.cacheKey(player.pseudo());
        PlayerInfoCache.CachedEntry cached = PlayerInfoCache.get(key);
        boolean alreadyShown = cached != null && cached.result == PlayerInfoCache.Result.FOUND;
        if (alreadyShown) {
            dispatchOnClient(() -> onSuccess.accept(cached.info));
        }
        if (!PlayerInfoCache.isExpired(key)) {
            if (cached != null && !alreadyShown) {
                dispatchOnClient(() -> onError.accept(cached.errorStatus));
            }
            return;
        }

        batcher.request(player, interactive).thenAccept(result -> dispatchOnClient(() -> {
            if (result.status == Http.Status.OK) {
                onSuccess.accept(toPlayerInfo(player, result.data, tierlist));
            } else if (!alreadyShown) {
                onError.accept(result.status);
            }
        }));
    }

    public static void forcePlayerInfoRefresh(PlayerRef player, Tierlist tierlist, Consumer<PlayerInfo> onSuccess, Consumer<Http.Status> onError, Consumer<Long> onCooldown) {
        if (!isValid(player)) {
            dispatchOnClient(() -> onError.accept(Http.Status.NOT_FOUND));
            return;
        }

        String key = player.pseudo().toLowerCase(Locale.ROOT);
        long now = System.currentTimeMillis();
        Long last = lastForceRefresh.get(key);
        if (last != null && now - last < FORCE_REFRESH_COOLDOWN_MILLIS) {
            long remainingSeconds = (FORCE_REFRESH_COOLDOWN_MILLIS - (now - last) + 999) / 1000L;
            dispatchOnClient(() -> onCooldown.accept(remainingSeconds));
            return;
        }
        lastForceRefresh.put(key, now);
        PlayerInfoCache.invalidate(tierlist.cacheKey(player.pseudo()));
        requestPlayerInfo(player, tierlist, onSuccess, onError);
    }

    public static void clear() {
        batcher.clear();
        PlayerInfoCache.clear();
        TierSuffixCache.clear();
    }
}

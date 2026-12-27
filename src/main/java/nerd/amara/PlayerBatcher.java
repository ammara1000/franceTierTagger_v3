package nerd.amara;

import nerd.amara.tiers.ApiPlayer;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class PlayerBatcher {
    static final int MAX_BATCH_SIZE = 50;

    private static class Pending {
        final String key;
        final PlayerRef player;
        final CompletableFuture<Http.HttpResult<ApiPlayer>> future = new CompletableFuture<>();
        boolean interactive;

        Pending(String key, PlayerRef player, boolean interactive) {
            this.key = key;
            this.player = player;
            this.interactive = interactive;
        }
    }

    private final Function<List<PlayerRef>, Http.HttpResult<List<ApiPlayer>>> sender;
    private final BiConsumer<PlayerRef, Http.HttpResult<ApiPlayer>> onResult;
    private final long delayMillis;
    private final Map<String, Pending> inFlight = new HashMap<>();
    private final Deque<Pending> waiting = new ArrayDeque<>();
    private long blockedUntil = 0;
    private boolean scheduled = false;

    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "francetiers-fetch");
        t.setDaemon(true);
        return t;
    });

    public PlayerBatcher(Function<List<PlayerRef>, Http.HttpResult<List<ApiPlayer>>> sender,
                         BiConsumer<PlayerRef, Http.HttpResult<ApiPlayer>> onResult, long delayMillis) {
        this.sender = sender;
        this.onResult = onResult;
        this.delayMillis = delayMillis;
    }

    public synchronized CompletableFuture<Http.HttpResult<ApiPlayer>> request(PlayerRef player, boolean interactive) {
        if (interactive && System.currentTimeMillis() < blockedUntil) {
            return CompletableFuture.completedFuture(Http.HttpResult.error(Http.Status.RATE_LIMITED));
        }
        String key = player.pseudo().toLowerCase(Locale.ROOT);
        Pending pending = inFlight.get(key);
        if (pending == null) {
            pending = new Pending(key, player, interactive);
            inFlight.put(key, pending);
            if (interactive) {
                waiting.addFirst(pending);
            } else {
                waiting.addLast(pending);
            }
            schedule(delayMillis);
        } else if (interactive) {
            pending.interactive = true;
            if (waiting.remove(pending)) {
                waiting.addFirst(pending);
            }
        }
        return pending.future;
    }

    public synchronized void clear() {
        waiting.clear();
        inFlight.clear();
    }

    private void schedule(long delay) {
        if (scheduled) {
            return;
        }
        scheduled = true;
        long wait = Math.max(delay, blockedUntil - System.currentTimeMillis());
        executor.schedule(this::flush, wait, TimeUnit.MILLISECONDS);
    }

    private void flush() {
        List<Pending> batch = takeBatch();
        if (batch.isEmpty()) {
            return;
        }
        try {
            Http.HttpResult<List<ApiPlayer>> result = send(batch);
            if (result.status == Http.Status.RATE_LIMITED) {
                postpone(batch, result.retryAfterSeconds);
            } else {
                for (int i = 0; i < batch.size(); i++) {
                    complete(batch.get(i), resultAt(result, i));
                }
            }
        } finally {
            synchronized (this) {
                if (!waiting.isEmpty()) {
                    schedule(0);
                }
            }
        }
    }

    private synchronized List<Pending> takeBatch() {
        scheduled = false;
        List<Pending> batch = new ArrayList<>();
        while (batch.size() < MAX_BATCH_SIZE && !waiting.isEmpty()) {
            batch.add(waiting.pollFirst());
        }
        return batch;
    }

    private Http.HttpResult<List<ApiPlayer>> send(List<Pending> batch) {
        try {
            Http.HttpResult<List<ApiPlayer>> result = sender.apply(batch.stream().map(p -> p.player).toList());
            if (result.status == Http.Status.OK && (result.data == null || result.data.size() != batch.size())) {
                return Http.HttpResult.error(Http.Status.PARSE_ERROR);
            }
            return result;
        } catch (RuntimeException e) {
            return Http.HttpResult.error(Http.Status.NETWORK_ERROR);
        }
    }

    private static Http.HttpResult<ApiPlayer> resultAt(Http.HttpResult<List<ApiPlayer>> result, int index) {
        if (result.status != Http.Status.OK) {
            return Http.HttpResult.error(result.status);
        }
        ApiPlayer player = result.data.get(index);
        return player == null ? Http.HttpResult.error(Http.Status.NOT_FOUND) : Http.HttpResult.ok(player);
    }

    private void postpone(List<Pending> batch, long retryAfterSeconds) {
        List<Pending> refused = new ArrayList<>();
        synchronized (this) {
            blockedUntil = System.currentTimeMillis() + retryAfterSeconds * 1000L;
            for (int i = batch.size() - 1; i >= 0; i--) {
                Pending pending = batch.get(i);
                if (inFlight.get(pending.key) == pending) {
                    waiting.addFirst(pending);
                }
            }
            for (Iterator<Pending> it = waiting.iterator(); it.hasNext(); ) {
                Pending pending = it.next();
                if (pending.interactive) {
                    it.remove();
                    refused.add(pending);
                }
            }
        }
        for (Pending pending : refused) {
            complete(pending, Http.HttpResult.error(Http.Status.RATE_LIMITED));
        }
    }

    private void complete(Pending pending, Http.HttpResult<ApiPlayer> result) {
        synchronized (this) {
            if (!inFlight.remove(pending.key, pending)) {
                return;
            }
        }
        onResult.accept(pending.player, result);
        pending.future.complete(result);
    }
}

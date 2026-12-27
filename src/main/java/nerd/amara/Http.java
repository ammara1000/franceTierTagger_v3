package nerd.amara;

import com.google.gson.Gson;
import com.google.gson.JsonParseException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;

public class Http {
    private static final Logger LOGGER = LoggerFactory.getLogger("FranceTiersHttp");
    private static final String USER_AGENT = "FranceTiersTagger/" + UpdateChecker.getCurrentVersion();
    private static final long DEFAULT_RETRY_AFTER_SECONDS = 60L;
    private static final long MAX_RETRY_AFTER_SECONDS = 300L;

    private static final ExecutorService HTTP_EXECUTOR = Executors.newFixedThreadPool(4, r -> {
        Thread t = new Thread(r, "francetiers-http");
        t.setDaemon(true);
        return t;
    });

    private static final HttpClient client = HttpClient.newBuilder()
            .executor(HTTP_EXECUTOR)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private static final Gson gson = new Gson();

    public enum Status {
        OK,
        NOT_FOUND,
        RATE_LIMITED,
        SERVER_ERROR,
        NETWORK_ERROR,
        PARSE_ERROR
    }

    public static class HttpResult<T> {
        public final Status status;
        public final T data;
        public final long retryAfterSeconds;

        private HttpResult(Status status, T data, long retryAfterSeconds) {
            this.status = status;
            this.data = data;
            this.retryAfterSeconds = retryAfterSeconds;
        }

        static <T> HttpResult<T> ok(T data) {
            return new HttpResult<>(Status.OK, data, 0);
        }

        static <T> HttpResult<T> error(Status status) {
            return new HttpResult<>(status, null, 0);
        }

        static <T> HttpResult<T> rateLimited(long retryAfterSeconds) {
            return new HttpResult<>(Status.RATE_LIMITED, null, retryAfterSeconds);
        }

        <R> HttpResult<R> map(Function<T, R> mapper) {
            return new HttpResult<>(status, data == null ? null : mapper.apply(data), retryAfterSeconds);
        }
    }

    public static <T> HttpResult<T> postJson(String url, Object body, Class<T> responseType) {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("User-Agent", USER_AGENT)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(10))
                    .POST(HttpRequest.BodyPublishers.ofString(gson.toJson(body)))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() == 200) {
                T data = gson.fromJson(response.body(), responseType);
                return data == null ? HttpResult.error(Status.PARSE_ERROR) : HttpResult.ok(data);
            }
            if (response.statusCode() == 429) {
                long retryAfter = parseRetryAfter(response.headers().firstValue("Retry-After").orElse(null));
                LOGGER.warn("Limite de l'API atteinte, reprise dans {} s", retryAfter);
                return HttpResult.rateLimited(retryAfter);
            }
            LOGGER.warn("HTTP erreur {} sur URL : {}", response.statusCode(), url);
            return HttpResult.error(response.statusCode() == 404 ? Status.NOT_FOUND : Status.SERVER_ERROR);
        } catch (JsonParseException e) {
            LOGGER.warn("Réponse JSON invalide sur URL : {}", url, e);
            return HttpResult.error(Status.PARSE_ERROR);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            LOGGER.warn("Requête interrompue sur URL {}", url);
            return HttpResult.error(Status.NETWORK_ERROR);
        } catch (Exception e) {
            LOGGER.warn("Erreur réseau sur URL {} : {}", url, e.getMessage());
            return HttpResult.error(Status.NETWORK_ERROR);
        }
    }

    static long parseRetryAfter(String value) {
        if (value == null) {
            return DEFAULT_RETRY_AFTER_SECONDS;
        }
        try {
            return Math.clamp(Long.parseLong(value.trim()), 1L, MAX_RETRY_AFTER_SECONDS);
        } catch (NumberFormatException e) {
            return DEFAULT_RETRY_AFTER_SECONDS;
        }
    }

    public static byte[] getBytes(String url, Duration timeout) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", USER_AGENT)
                .timeout(timeout)
                .GET()
                .build();
        HttpResponse<byte[]> response = client.send(request, HttpResponse.BodyHandlers.ofByteArray());
        if (response.statusCode() == 200) {
            return response.body();
        }
        throw new IOException("HTTP " + response.statusCode());
    }

    public static String getString(String url, Duration timeout) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", USER_AGENT)
                .timeout(timeout)
                .GET()
                .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 200) {
            return response.body();
        }
        throw new IOException("HTTP " + response.statusCode());
    }
}

package dev.talltales.model;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import dev.talltales.BridgeConfig;

/**
 * Talks to an OpenAI-compatible model server ({@code /v1/chat/completions}).
 *
 * The pure pieces (request building, response parsing) are static and
 * side-effect free so the GameTests can cover them without a network. The
 * I/O piece ({@link #ask}) is asynchronous: the returned future completes on
 * the HttpClient's own executor. Callers that touch game state must hop back
 * onto the server thread themselves (slice-1 plan, step 6).
 */
public class ModelClient {
    private static final Gson GSON = new Gson();

    /** The outcome of one ask: either a reply, or a readable failure. */
    public record ModelOutcome(boolean success, String reply, String error) {
        public static ModelOutcome ok(String reply) {
            return new ModelOutcome(true, reply, null);
        }

        public static ModelOutcome fail(String error) {
            return new ModelOutcome(false, null, error);
        }
    }

    private final String baseUrl;
    private final String model;
    private final Duration timeout;
    private final HttpClient http;

    public ModelClient(String baseUrl, String model, Duration timeout) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.model = model;
        this.timeout = timeout;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    /** A client built from the current config values. */
    public static ModelClient fromConfig() {
        return new ModelClient(
                BridgeConfig.SERVER_URL.get(),
                BridgeConfig.MODEL.get(),
                Duration.ofSeconds(BridgeConfig.TIMEOUT_SECONDS.get()));
    }

    /**
     * Asks the model one question with the given system prompt. Never throws:
     * transport failures and bad responses come back as failed outcomes.
     */
    public CompletableFuture<ModelOutcome> ask(String systemPrompt, String userMessage) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(baseUrl + "/v1/chat/completions"))
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(GSON.toJson(buildRequest(model, systemPrompt, userMessage)), StandardCharsets.UTF_8))
                .build();
        return http.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
                .thenApply(response -> parseResponse(response.statusCode(), response.body()))
                .exceptionally(t -> ModelOutcome.fail(describe(t)));
    }

    /** Builds the {@code /v1/chat/completions} request body. Pure. */
    public static JsonObject buildRequest(String model, String systemPrompt, String userMessage) {
        JsonObject request = new JsonObject();
        request.addProperty("model", model);
        JsonArray messages = new JsonArray();
        messages.add(message("system", systemPrompt));
        messages.add(message("user", userMessage));
        request.add("messages", messages);
        return request;
    }

    private static JsonObject message(String role, String content) {
        JsonObject json = new JsonObject();
        json.addProperty("role", role);
        json.addProperty("content", content);
        return json;
    }

    /** Turns an HTTP status + body into an outcome. Pure. */
    public static ModelOutcome parseResponse(int status, String body) {
        if (status < 200 || status >= 300) {
            return ModelOutcome.fail("model server returned HTTP " + status);
        }
        try {
            JsonObject json = GSON.fromJson(body, JsonObject.class);
            JsonArray choices = json == null ? null : json.getAsJsonArray("choices");
            if (choices == null || choices.isEmpty()) {
                return ModelOutcome.fail("model server sent no choices");
            }
            JsonObject choice = choices.get(0).getAsJsonObject();
            JsonObject message = choice == null ? null : choice.getAsJsonObject("message");
            JsonElement content = message == null ? null : message.get("content");
            if (content == null || content.isJsonNull()) {
                return ModelOutcome.fail("model server sent an empty reply");
            }
            return ModelOutcome.ok(content.getAsString());
        } catch (RuntimeException e) {
            return ModelOutcome.fail("could not read the model server's reply: " + e.getMessage());
        }
    }

    private static String describe(Throwable t) {
        Throwable cause = t instanceof CompletionException && t.getCause() != null ? t.getCause() : t;
        String message = cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
        return "could not reach the model server: " + message;
    }
}

package frb.axeron.manager.ai;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;

/** A single chat request to a user-configured OpenAI-compatible endpoint. */
public final class ChatClient {
    private static final int MAX_REPLY_BYTES = 1024 * 1024;
    public static final int MAX_HISTORY_MESSAGES = 12;
    public static final int MAX_HISTORY_CHARS = 48000;
    private ChatClient() {}

    /** A prior user or assistant message, kept only for the current conversation. */
    public static final class Turn {
        private final String role;
        private final String content;

        public Turn(String role, String content) {
            if (!("user".equals(role) || "assistant".equals(role)) || content == null) {
                throw new IllegalArgumentException("Invalid conversation message");
            }
            this.role = role;
            this.content = content;
        }
        public String getContent() { return content; }
    }

    public static String ask(String endpoint, boolean offline, String model, String token,
                             String instructions, String question) throws IOException {
        return ask(endpoint, offline, model, token, instructions, question, Collections.emptyList());
    }

    static URI validateEndpoint(String endpoint, boolean offline) throws IOException {
        URI uri;
        try {
            uri = URI.create(endpoint.trim());
        } catch (IllegalArgumentException ex) {
            throw new IOException("Invalid endpoint URL");
        }
        String host = uri.getHost();
        boolean loopback = "localhost".equalsIgnoreCase(host) || "127.0.0.1".equals(host)
                || "[::1]".equals(host) || "::1".equals(host);
        if (host == null || uri.getUserInfo() != null || uri.getRawQuery() != null
                || uri.getRawFragment() != null || uri.getPath() == null || uri.getPath().isEmpty()) {
            throw new IOException("Use a complete endpoint URL without credentials or query parameters");
        }
        if (offline ? !(loopback && ("http".equalsIgnoreCase(uri.getScheme())
                    || "https".equalsIgnoreCase(uri.getScheme())))
                : !"https".equalsIgnoreCase(uri.getScheme())) {
            throw new IOException(offline ? "Offline mode requires a local endpoint"
                    : "Online mode requires HTTPS");
        }
        return uri;
    }

    public static String ask(String endpoint, boolean offline, String model, String token,
                             String instructions, String question, List<Turn> history) throws IOException {
        URI uri = validateEndpoint(endpoint, offline);
        if (model.trim().isEmpty() || question.trim().isEmpty()) {
            throw new IOException("Model and question are required");
        }
        if (token.indexOf('\n') >= 0 || token.indexOf('\r') >= 0) {
            throw new IOException("Invalid API key");
        }

        JsonObject request = new JsonObject();
        request.addProperty("model", model.trim());
        JsonArray messages = new JsonArray();
        if (!instructions.trim().isEmpty()) messages.add(message("system", instructions));
        if (history == null || history.size() > MAX_HISTORY_MESSAGES) {
            throw new IOException("Conversation history is too large");
        }
        int historyChars = 0;
        for (Turn turn : history) {
            if (turn == null || turn.content.length() > MAX_HISTORY_CHARS - historyChars) {
                throw new IOException("Conversation history is too large");
            }
            historyChars += turn.content.length();
            messages.add(message(turn.role, turn.content));
        }
        messages.add(message("user", question));
        request.add("messages", messages);
        byte[] body = request.toString().getBytes(StandardCharsets.UTF_8);

        HttpURLConnection connection = (HttpURLConnection) new URL(uri.toString()).openConnection();
        try {
            connection.setInstanceFollowRedirects(false);
            connection.setConnectTimeout(20000);
            connection.setReadTimeout(120000);
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            if (!token.isEmpty()) connection.setRequestProperty("Authorization", "Bearer " + token);
            connection.setFixedLengthStreamingMode(body.length);
            try (java.io.OutputStream out = connection.getOutputStream()) { out.write(body); }
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) throw new IOException("Model server returned HTTP " + status);
            String json;
            try (InputStream in = connection.getInputStream(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                byte[] buffer = new byte[4096];
                int count;
                while ((count = in.read(buffer)) != -1) {
                    if (out.size() + count > MAX_REPLY_BYTES) throw new IOException("Model response is too large");
                    out.write(buffer, 0, count);
                }
                json = new String(out.toByteArray(), StandardCharsets.UTF_8);
            }
            try {
                JsonObject root = JsonParser.parseString(json).getAsJsonObject();
                JsonArray choices = root.getAsJsonArray("choices");
                JsonElement content = choices.get(0).getAsJsonObject().getAsJsonObject("message").get("content");
                if (content == null || !content.isJsonPrimitive() || !content.getAsJsonPrimitive().isString())
                    throw new IllegalStateException();
                return content.getAsString();
            } catch (RuntimeException ex) {
                throw new IOException("Model server returned an unsupported response");
            }
        } finally {
            connection.disconnect();
        }
    }

    private static JsonObject message(String role, String content) {
        JsonObject message = new JsonObject();
        message.addProperty("role", role);
        message.addProperty("content", content);
        return message;
    }
}

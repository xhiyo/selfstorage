import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class ApiClient {
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    private static final String BASE_URL = resolveBaseUrl();

    private ApiClient() {
    }

    public static void healthCheck() throws Exception {
        sendJson("GET", "/health", null);
    }

    public static LoginResponse login(String username, String password) throws Exception {
        JsonObject payload = new JsonObject();
        payload.addProperty("username", username);
        payload.addProperty("password", password);

        JsonObject response = sendJson("POST", "/auth/login", GSON.toJson(payload));
        LoginResponse result = new LoginResponse();
        result.userDocId = getAsString(response, "userDocId");
        result.userName = getAsString(response, "userName");
        result.userId = getAsLong(response, "userId");
        return result;
    }

    public static String register(String username, String password) throws Exception {
        JsonObject payload = new JsonObject();
        payload.addProperty("username", username);
        payload.addProperty("password", password);

        JsonObject response = sendJson("POST", "/auth/register", GSON.toJson(payload));
        return getAsString(response, "userName");
    }

    public static DashboardStats getStats(String ownerUserDocId) throws Exception {
        String path = "/stats?ownerUserDocId=" + encode(ownerUserDocId);
        JsonObject response = sendJson("GET", path, null);

        DashboardStats stats = new DashboardStats();
        stats.totalItems = (int) getAsLong(response, "totalItems");
        stats.totalAsset = getAsLong(response, "totalAsset");
        return stats;
    }

    public static List<UnitItem> getUnits(String ownerUserDocId) throws Exception {
        String path = "/units?ownerUserDocId=" + encode(ownerUserDocId);
        JsonObject response = sendJson("GET", path, null);

        List<UnitItem> items = new ArrayList<>();
        if (!response.has("items") || !response.get("items").isJsonArray()) {
            return items;
        }

        response.getAsJsonArray("items").forEach(entry -> {
            JsonObject row = entry.getAsJsonObject();
            UnitItem item = new UnitItem();
            item.docId = getAsString(row, "docId");
            item.productId = getAsString(row, "productId");
            item.name = getAsString(row, "name");
            item.price = getAsLong(row, "price");
            item.description = getAsString(row, "description");
            item.imagePath = getAsString(row, "imagePath");
            item.ownerUserDocId = getAsString(row, "ownerUserDocId");
            item.ownerUserName = getAsString(row, "ownerUserName");
            item.ownerUserId = getAsLong(row, "ownerUserId");
            items.add(item);
        });

        return items;
    }

    public static String getNextProductId(String ownerUserDocId) throws Exception {
        String path = "/units/next-product-id?ownerUserDocId=" + encode(ownerUserDocId);
        JsonObject response = sendJson("GET", path, null);
        return getAsString(response, "nextProductId");
    }

    public static String saveUnit(String mode, UnitItem item) throws Exception {
        String payload = GSON.toJson(Map.of(
                "mode", mode,
                "docId", nullToEmpty(item.docId),
                "productId", nullToEmpty(item.productId),
                "name", nullToEmpty(item.name),
                "price", item.price,
                "description", nullToEmpty(item.description),
                "imagePath", nullToEmpty(item.imagePath),
                "ownerUserDocId", nullToEmpty(item.ownerUserDocId),
                "ownerUserName", nullToEmpty(item.ownerUserName),
                "ownerUserId", item.ownerUserId
        ));

        JsonObject response = sendJson("POST", "/units/save", payload);
        return getAsString(response, "docId");
    }

    public static void deleteUnit(String docId, String ownerUserDocId) throws Exception {
        JsonObject payload = new JsonObject();
        payload.addProperty("docId", docId);
        payload.addProperty("ownerUserDocId", ownerUserDocId);
        sendJson("POST", "/units/delete", GSON.toJson(payload));
    }

    private static JsonObject sendJson(String method, String path, String body) throws Exception {
        HttpRequest.Builder requestBuilder = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + path))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json");

        if ("POST".equalsIgnoreCase(method)) {
            requestBuilder.header("Content-Type", "application/json; charset=utf-8");
            requestBuilder.POST(HttpRequest.BodyPublishers.ofString(body == null ? "{}" : body));
        } else {
            requestBuilder.GET();
        }

        HttpResponse<String> response;
        try {
            response = HTTP_CLIENT.send(requestBuilder.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IOException | InterruptedException ex) {
            throw new IllegalStateException("Tidak bisa terhubung ke backend API: " + BASE_URL, ex);
        }

        String responseBody = response.body() == null ? "{}" : response.body();
        JsonObject json;
        try {
            json = JsonParser.parseString(responseBody).getAsJsonObject();
        } catch (Exception ex) {
            throw new IllegalStateException("Respon backend tidak valid. Cek URL API: " + BASE_URL, ex);
        }

        int code = response.statusCode();
        if (code >= 200 && code < 300) {
            return json;
        }

        String message = getAsString(json, "message");
        if (message == null || message.isBlank()) {
            message = "Request gagal dengan status " + code;
        }
        throw new IllegalStateException(message);
    }

    private static String getAsString(JsonObject json, String key) {
        if (json == null || !json.has(key) || json.get(key).isJsonNull()) {
            return null;
        }
        return json.get(key).getAsString();
    }

    private static long getAsLong(JsonObject json, String key) {
        if (json == null || !json.has(key) || json.get(key).isJsonNull()) {
            return 0L;
        }
        return json.get(key).getAsLong();
    }

    private static String resolveBaseUrl() {
        String fromEnv = normalizeBaseUrl(System.getenv("SELFSTORAGE_API_BASE_URL"));
        if (fromEnv != null && !fromEnv.isBlank()) {
            return trimSlash(fromEnv);
        }

        String fromUserConfig = normalizeBaseUrl(readConfigFile(Paths.get(System.getProperty("user.home"), ".selfstorage", "api-base-url.txt")));
        if (fromUserConfig != null && !fromUserConfig.isBlank()) {
            return trimSlash(fromUserConfig);
        }

        Path appDir = resolveApplicationDirectory();
        if (appDir != null) {
            String fromAppDirConfig = normalizeBaseUrl(readConfigFile(appDir.resolve("api-base-url.txt")));
            if (fromAppDirConfig != null && !fromAppDirConfig.isBlank()) {
                return trimSlash(fromAppDirConfig);
            }
        }

        return "http://localhost:8080";
    }

    private static String trimSlash(String value) {
        return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
    }

    private static String normalizeBaseUrl(String value) {
        if (value == null) {
            return null;
        }

        String normalized = value
                .replace("\uFEFF", "")
                .replace("\r", "")
                .replace("\n", "")
                .trim();

        if (normalized.startsWith("\"") && normalized.endsWith("\"") && normalized.length() >= 2) {
            normalized = normalized.substring(1, normalized.length() - 1).trim();
        }

        return normalized;
    }

    private static String readConfigFile(Path path) {
        try {
            if (path == null || !Files.exists(path)) {
                return null;
            }
            List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
            if (lines.isEmpty()) {
                return null;
            }
            return lines.get(0).trim();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static Path resolveApplicationDirectory() {
        try {
            Path codeSourcePath = Paths.get(
                    ApiClient.class.getProtectionDomain().getCodeSource().getLocation().toURI()
            ).toAbsolutePath().normalize();

            if (Files.isDirectory(codeSourcePath)) {
                return codeSourcePath;
            }
            return codeSourcePath.getParent();
        } catch (Exception ex) {
            return null;
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public static final class LoginResponse {
        public String userDocId;
        public String userName;
        public long userId;
    }

    public static final class DashboardStats {
        public int totalItems;
        public long totalAsset;
    }

    public static final class UnitItem {
        public String docId;
        public String productId;
        public String name;
        public long price;
        public String description;
        public String imagePath;
        public String ownerUserDocId;
        public String ownerUserName;
        public long ownerUserId;
    }
}
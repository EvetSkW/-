package ru.white.party;

import com.google.gson.*;
import ru.white.utils.MinecraftAccessor;
import ru.white.utils.ChatMessageUtils;
import ru.white.manager.ToastManager;

import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class PartyManager implements MinecraftAccessor {

    private static final String PRIMARY_API_URL = System.getProperty("party.apiUrl", "https://skuikdlc.netlify.app/api/v1/party");
    private static final String LOCAL_API_URL = System.getProperty("party.localApiUrl", "");
    private static final Gson GSON = new Gson();

    private static PartyManager instance;

    public static PartyManager getInstance() {
        if (instance == null) {
            instance = new PartyManager();
        }
        return instance;
    }

    public static class PartyMember {
        public final String username;
        public final String uid;
        public final String hwid;
        public double x;
        public double y;
        public double z;
        public String dimension;
        public long lastSeen;
        public boolean isLeader;

        public PartyMember(String username, String uid, String hwid, double x, double y, double z, String dimension, long lastSeen, boolean isLeader) {
            this.username = username;
            this.uid = uid;
            this.hwid = hwid;
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimension = dimension;
            this.lastSeen = lastSeen;
            this.isLeader = isLeader;
        }
    }

    public static class PartyMarker {
        public final String id;
        public final String creatorUsername;
        public final String creatorUid;
        public final double x;
        public final double y;
        public final double z;
        public final String dimension;
        public final long createdAt;
        public final long durationMs;

        public PartyMarker(String id, String creatorUsername, String creatorUid, double x, double y, double z, String dimension, long createdAt, long durationMs) {
            this.id = id;
            this.creatorUsername = creatorUsername;
            this.creatorUid = creatorUid;
            this.x = x;
            this.y = y;
            this.z = z;
            this.dimension = dimension;
            this.createdAt = createdAt;
            this.durationMs = durationMs;
        }

        public boolean isExpired() {
            return System.currentTimeMillis() - createdAt >= durationMs;
        }
    }

    private volatile String currentPartyCode = null;
    private volatile boolean isLeader = false;
    private volatile String leaderUsername = "";
    private volatile String leaderUid = "";

    private final List<PartyMember> members = new CopyOnWriteArrayList<>();
    private final List<PartyMarker> markers = new CopyOnWriteArrayList<>();
    private final Set<String> knownMarkerIds = ConcurrentHashMap.newKeySet();
    private final Set<String> pendingMarkerIds = ConcurrentHashMap.newKeySet();

    private Thread syncThread;
    private Thread longPollThread;
    private volatile boolean running = false;
    private volatile long lastSyncError;
    private volatile String markerCursor;

    public PartyManager() {
        instance = this;
    }

    public void init() {
        if (running) return;
        running = true;

        syncThread = new Thread(this::syncLoop, "Party-Sync-Worker");
        syncThread.setDaemon(true);
        syncThread.start();

        longPollThread = new Thread(this::longPollLoop, "Party-Long-Poll-Worker");
        longPollThread.setDaemon(true);
        longPollThread.start();
    }

    public boolean isInParty() {
        return currentPartyCode != null && !currentPartyCode.isEmpty();
    }

    public String getCurrentPartyCode() {
        return currentPartyCode;
    }

    public boolean isLeader() {
        return isLeader;
    }

    public String getLeaderUsername() {
        return leaderUsername;
    }

    public String getLeaderUid() {
        return leaderUid;
    }

    public List<PartyMember> getMembers() {
        return members;
    }

    public List<PartyMarker> getMarkers() {
        return markers;
    }

    public void createParty() {
        new Thread(() -> {
            String username = getUsername();
            String uid = getUid();

            JsonObject req = new JsonObject();
            req.addProperty("username", username);
            req.addProperty("uid", uid);
            if (mc.player != null) {
                req.addProperty("x", mc.player.getX());
                req.addProperty("y", mc.player.getY());
                req.addProperty("z", mc.player.getZ());
            }

            JsonObject resp = sendRequest("/create", req);
            String code;
            if (resp != null && resp.has("success") && resp.get("success").getAsBoolean()) {
                code = resp.get("code").getAsString();
                this.currentPartyCode = code;
                this.isLeader = true;
                this.leaderUsername = username;
                this.leaderUid = uid;
                this.knownMarkerIds.clear();
                this.pendingMarkerIds.clear();
                this.markerCursor = null;
                this.markers.clear();
                this.members.clear();

                if (resp.has("party") && resp.getAsJsonObject("party").has("members")) {
                    parseMembers(resp.getAsJsonObject("party").getAsJsonArray("members"));
                }
            } else {
                String error = resp != null && resp.has("error") ? resp.get("error").getAsString() : "Party API unavailable";
                ChatMessageUtils.addChatMessage("§6[Party] §cНе удалось создать пати: §f" + error);
                notify("Не удалось создать пати: " + error, true, 4000);
                return;
            }

            ChatMessageUtils.addChatMessage("§6[Party] §aПати успешно создано! Код: §f" + code);
            notify("Пати создано! Код: " + code, false, 4000);
        }, "Party-Create-Thread").start();
    }

    public void joinParty(String code) {
        if (code == null || code.trim().isEmpty()) {
            ChatMessageUtils.addChatMessage("§6[Party] §cУкажите 6-значный код пати!");
            return;
        }

        final String cleanCode = code.trim();
        new Thread(() -> {
            String username = getUsername();
            String uid = getUid();

            JsonObject req = new JsonObject();
            req.addProperty("code", cleanCode);
            req.addProperty("username", username);
            req.addProperty("uid", uid);
            if (mc.player != null) {
                req.addProperty("x", mc.player.getX());
                req.addProperty("y", mc.player.getY());
                req.addProperty("z", mc.player.getZ());
            }

            JsonObject resp = sendRequest("/join", req);
            if (resp != null && resp.has("success") && resp.get("success").getAsBoolean()) {
                this.currentPartyCode = cleanCode;
                this.isLeader = false;
                this.knownMarkerIds.clear();
                this.pendingMarkerIds.clear();
                this.markerCursor = null;

                if (resp.has("leader") && resp.get("leader").isJsonObject()) {
                    JsonObject lObj = resp.getAsJsonObject("leader");
                    this.leaderUsername = lObj.has("username") ? lObj.get("username").getAsString() : "";
                    this.leaderUid = lObj.has("uid") ? lObj.get("uid").getAsString() : "";
                    if (this.leaderUsername.equalsIgnoreCase(username)) {
                        this.isLeader = true;
                    }
                }

                if (resp.has("members") && resp.get("members").isJsonArray()) {
                    parseMembers(resp.getAsJsonArray("members"));
                }
                if (resp.has("markers") && resp.get("markers").isJsonArray()) {
                    parseMarkers(resp.getAsJsonArray("markers"));
                }

                ChatMessageUtils.addChatMessage("§6[Party] §aВы успешно подключились к пати §f" + cleanCode + "§a!");
                notify("Подключено к пати: " + cleanCode, false, 4000);
            } else {
                String error = resp != null && resp.has("error") ? resp.get("error").getAsString() : "Party API unavailable";
                ChatMessageUtils.addChatMessage("§6[Party] §cНе удалось подключиться к пати: §f" + error);
                notify("Не удалось подключиться к пати: " + error, true, 4000);
            }
        }, "Party-Join-Thread").start();
    }

    public void leaveParty() {
        if (currentPartyCode == null) {
            ChatMessageUtils.addChatMessage("§6[Party] §cВы не состоите в пати!");
            return;
        }

        final String code = currentPartyCode;
        new Thread(() -> {
            String username = getUsername();
            JsonObject req = new JsonObject();
            req.addProperty("code", code);
            req.addProperty("username", username);

            sendRequest("/leave", req);

            resetPartyState();
            ChatMessageUtils.addChatMessage("§6[Party] §aВы покинули пати!");
            notify("Вы покинули пати", false, 3000);
        }, "Party-Leave-Thread").start();
    }

    public void clearParty() {
        if (currentPartyCode == null) {
            ChatMessageUtils.addChatMessage("§6[Party] §cВы не состоите в пати!");
            return;
        }

        final String code = currentPartyCode;
        new Thread(() -> {
            String username = getUsername();
            String uid = getUid();
            JsonObject req = new JsonObject();
            req.addProperty("code", code);
            req.addProperty("username", username);
            req.addProperty("uid", uid);

            sendRequest("/clear", req);

            resetPartyState();
            ChatMessageUtils.addChatMessage("§6[Party] §aПати §f" + code + " §aуспешно удалено!");
            notify("Пати удалено", false, 3000);
        }, "Party-Clear-Thread").start();
    }

    public void listParty() {
        if (currentPartyCode == null) {
            ChatMessageUtils.addChatMessage("§6[Party] §cВы не состоите в пати! Используйте §f.party create §cили §f.party join <код>");
            return;
        }

        final String code = currentPartyCode;
        new Thread(() -> {
            if (mc.player != null && !syncParty()) {
                ChatMessageUtils.addChatMessage("§6[Party] §cНе удалось обновить список пати. Проверь ошибку синхронизации.");
                return;
            }

            ChatMessageUtils.addChatMessage("§6[Party] §7Участников в пати §f" + code + " §7(§f" + members.size() + "§7):");
            for (PartyMember m : members) {
                String leaderBadge = m.isLeader ? " §a[Создатель]" : "";
                ChatMessageUtils.addChatMessage("§8 · §d" + m.username + " §7[UID: §f" + m.uid + "§7]" + leaderBadge);
            }
        }, "Party-List-Thread").start();
    }

    public void placeMarker(double x, double y, double z, long durationSec) {
        if (currentPartyCode == null) {
            notify("Вы не в пати! Введите .party create", true, 3000);
            ChatMessageUtils.addChatMessage("§6[Party] §cВы не состоите в пати! Создайте пати (§f.party create§c) или подключитесь (§f.party join <код>§c)");
            return;
        }

        final String code = currentPartyCode;
        final String username = getUsername();
        final String uid = getUid();
        final String dimension = getDimension();
        final String localId = UUID.randomUUID().toString();
        final PartyMarker localMarker = new PartyMarker(
                localId, username, uid, x, y, z, dimension,
                System.currentTimeMillis(), durationSec * 1000L
        );
        pendingMarkerIds.add(localId);
        knownMarkerIds.add(localId);
        markers.removeIf(existing -> existing.id.equals(localId));
        markers.add(localMarker);

        new Thread(() -> {
            JsonObject req = new JsonObject();
            req.addProperty("code", code);
            req.addProperty("username", username);
            req.addProperty("uid", uid);
            req.addProperty("x", x);
            req.addProperty("y", y);
            req.addProperty("z", z);
            req.addProperty("dimension", dimension);
            req.addProperty("duration", durationSec);

            JsonObject resp = sendRequest("/marker", req);
            if (resp == null || !resp.has("success") || !resp.get("success").getAsBoolean()
                    || !resp.has("marker") || !resp.get("marker").isJsonObject()) {
                pendingMarkerIds.remove(localId);
                knownMarkerIds.remove(localId);
                markers.removeIf(existing -> existing.id.equals(localId));
                String error = resp != null && resp.has("error") ? resp.get("error").getAsString() : "Party API unavailable";
                ChatMessageUtils.addChatMessage("§6[Party] §cНе удалось создать метку: §f" + error);
                notify("Не удалось создать метку: " + error, true, 4000);
                return;
            }

            JsonObject mObj = resp.getAsJsonObject("marker");
            String mId = mObj.has("id") ? mObj.get("id").getAsString() : UUID.randomUUID().toString().substring(0, 8);
            PartyMarker marker = new PartyMarker(
                    mId,
                    mObj.has("creatorUsername") ? mObj.get("creatorUsername").getAsString() : username,
                    mObj.has("creatorUid") ? mObj.get("creatorUid").getAsString() : uid,
                    mObj.has("x") ? mObj.get("x").getAsDouble() : x,
                    mObj.has("y") ? mObj.get("y").getAsDouble() : y,
                    mObj.has("z") ? mObj.get("z").getAsDouble() : z,
                    mObj.has("dimension") ? mObj.get("dimension").getAsString() : dimension,
                    mObj.has("createdAt") ? mObj.get("createdAt").getAsLong() : System.currentTimeMillis(),
                    mObj.has("durationMs") ? mObj.get("durationMs").getAsLong() : durationSec * 1000L
            );
            pendingMarkerIds.remove(localId);
            knownMarkerIds.remove(localId);
            knownMarkerIds.add(mId);
            markers.removeIf(existing -> existing.id.equals(localId) || existing.id.equals(mId));
            markers.add(marker);
            syncParty();

            notify(username + " (" + uid + ") создал метку на X: " + (int)x + " Y: " + (int)y + " Z: " + (int)z, false, 4000);
            ChatMessageUtils.addChatMessage("§6[Party] §dМетка установлена на X: §f" + (int)x + " §dY: §f" + (int)y + " §dZ: §f" + (int)z);
        }, "Party-Marker-Thread").start();
    }

    public static boolean isSameDimension(String dim1, String dim2) {
        if (dim1 == null || dim2 == null || dim1.isEmpty() || dim2.isEmpty()) return true;
        String clean1 = dim1.replace("minecraft:", "").trim().toLowerCase();
        String clean2 = dim2.replace("minecraft:", "").trim().toLowerCase();
        return clean1.equals(clean2);
    }

    private void syncLoop() {
        long delay = 300L;
        while (running) {
            try {
                Thread.sleep(delay);
            } catch (InterruptedException ignored) {
                break;
            }

            if (currentPartyCode == null || mc.player == null) {
                delay = 300L;
                continue;
            }
            markers.removeIf(PartyMarker::isExpired);
            delay = syncParty() ? 300L : 250L;
        }
    }

    private void longPollLoop() {
        while (running && !Thread.currentThread().isInterrupted()) {
            final String code = currentPartyCode;
            if (code == null || mc.player == null) {
                if (!sleepLongPoll(500L)) break;
                continue;
            }

            try {
                JsonObject req = new JsonObject();
                req.addProperty("code", code);
                req.addProperty("username", getUsername());
                req.addProperty("uid", getUid());
                if (markerCursor != null) {
                    req.addProperty("lastMarkerETag", markerCursor);
                }

                JsonObject resp = sendRequest("/watch", req, 20000);
                if (!code.equals(currentPartyCode)) continue;
                if (resp == null) {
                    if (!sleepLongPoll(1000L)) break;
                    continue;
                }
                if (resp.has("disbanded") && resp.get("disbanded").getAsBoolean()) {
                    resetPartyState();
                    continue;
                }
                if (!resp.has("success") || !resp.get("success").getAsBoolean()) {
                    if (!sleepLongPoll(1000L)) break;
                    continue;
                }
                if (resp.has("markerETag")) {
                    markerCursor = resp.get("markerETag").getAsString();
                }
                if (resp.has("timeout") && resp.get("timeout").getAsBoolean()) {
                    continue;
                }
                if (!syncParty()) {
                    markerCursor = null;
                    if (!sleepLongPoll(250L)) break;
                }
            } catch (Throwable ignored) {
                if (!sleepLongPoll(1000L)) break;
            }
        }
    }

    private boolean sleepLongPoll(long millis) {
        try {
            Thread.sleep(millis);
            return true;
        } catch (InterruptedException ignored) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private synchronized boolean syncParty() {
        final String code = currentPartyCode;
        if (code == null || mc.player == null) return false;

        try {
            String username = getUsername();
            String uid = getUid();

            JsonObject req = new JsonObject();
            req.addProperty("code", code);
            req.addProperty("username", username);
            req.addProperty("uid", uid);
            req.addProperty("x", mc.player.getX());
            req.addProperty("y", mc.player.getY());
            req.addProperty("z", mc.player.getZ());
            req.addProperty("dimension", getDimension());

            JsonObject resp = sendRequest("/sync", req, 1000);
            if (resp == null) {
                reportSyncError("нет ответа от API");
                return false;
            }
            if (!code.equals(currentPartyCode)) return false;
            if (resp.has("disbanded") && resp.get("disbanded").getAsBoolean()) {
                resetPartyState();
                ChatMessageUtils.addChatMessage("§6[Party] §cПати было распущено или удалено!");
                notify("Пати распущено", true, 4000);
                return false;
            }
            if (!resp.has("success") || !resp.get("success").getAsBoolean()) {
                reportSyncError(resp.has("error") ? resp.get("error").getAsString() : "ошибка API");
                return false;
            }

            if (resp.has("leader") && resp.get("leader").isJsonObject()) {
                JsonObject lObj = resp.getAsJsonObject("leader");
                this.leaderUsername = lObj.has("username") ? lObj.get("username").getAsString() : "";
                this.leaderUid = lObj.has("uid") ? lObj.get("uid").getAsString() : "";
                this.isLeader = this.leaderUsername.equalsIgnoreCase(username);
            }

            if (resp.has("members") && resp.get("members").isJsonArray()) {
                parseMembers(resp.getAsJsonArray("members"));
            }
            if (resp.has("markers") && resp.get("markers").isJsonArray()) {
                parseMarkers(resp.getAsJsonArray("markers"));
            }
            return true;
        } catch (Throwable throwable) {
            String message = throwable.getMessage() == null ? throwable.getClass().getSimpleName() : throwable.getMessage();
            reportSyncError(message);
            return false;
        }
    }

    private void reportSyncError(String error) {
        long now = System.currentTimeMillis();
        if (now - lastSyncError < 10000L) return;
        lastSyncError = now;
        ChatMessageUtils.addChatMessage("§6[Party] §cОшибка синхронизации: §f" + error);
    }

    private void parseMembers(JsonArray arr) {
        List<PartyMember> newMembers = new ArrayList<>();
        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            String name = o.has("username") ? o.get("username").getAsString() : "";
            String uid = o.has("uid") ? o.get("uid").getAsString() : "#1";
            String hwid = o.has("hwid") ? o.get("hwid").getAsString() : "";
            double x = o.has("x") ? o.get("x").getAsDouble() : 0;
            double y = o.has("y") ? o.get("y").getAsDouble() : 0;
            double z = o.has("z") ? o.get("z").getAsDouble() : 0;
            String dim = o.has("dimension") ? o.get("dimension").getAsString() : "overworld";
            long lastSeen = o.has("lastSeen") ? o.get("lastSeen").getAsLong() : System.currentTimeMillis();
            boolean isLead = o.has("isLeader") && o.get("isLeader").getAsBoolean();

            if (!name.isEmpty()) {
                newMembers.add(new PartyMember(name, uid, hwid, x, y, z, dim, lastSeen, isLead));
            }
        }
        members.clear();
        members.addAll(newMembers);
    }

    private void parseMarkers(JsonArray arr) {
        List<PartyMarker> newMarkers = new ArrayList<>();
        for (PartyMarker existing : markers) {
            if (pendingMarkerIds.contains(existing.id) && !existing.isExpired()) {
                newMarkers.add(existing);
            }
        }
        String myUsername = getUsername();

        for (JsonElement el : arr) {
            if (!el.isJsonObject()) continue;
            JsonObject o = el.getAsJsonObject();
            String id = o.has("id") ? o.get("id").getAsString() : "";
            String creator = o.has("creatorUsername") ? o.get("creatorUsername").getAsString() : "User";
            String uid = o.has("creatorUid") ? o.get("creatorUid").getAsString() : "#1";
            double x = o.has("x") ? o.get("x").getAsDouble() : 0;
            double y = o.has("y") ? o.get("y").getAsDouble() : 0;
            double z = o.has("z") ? o.get("z").getAsDouble() : 0;
            String dim = o.has("dimension") ? o.get("dimension").getAsString() : "overworld";
            long created = o.has("createdAt") ? o.get("createdAt").getAsLong() : System.currentTimeMillis();
            long durMs = o.has("durationMs") ? o.get("durationMs").getAsLong() : 15000L;

            PartyMarker marker = new PartyMarker(id, creator, uid, x, y, z, dim, created, durMs);
            if (!marker.isExpired()) {
                newMarkers.add(marker);

                // Notify if newly received marker from someone else
                if (!id.isEmpty() && knownMarkerIds.add(id)) {
                    if (!creator.equalsIgnoreCase(myUsername)) {
                        notify(creator + " (" + uid + ") создал метку на X: " + (int)x + " Y: " + (int)y + " Z: " + (int)z, false, 4000);
                    }
                }
            }
        }

        markers.clear();
        markers.addAll(newMarkers);
    }

    private void resetPartyState() {
        this.currentPartyCode = null;
        this.isLeader = false;
        this.leaderUsername = "";
        this.leaderUid = "";
        this.members.clear();
        this.markers.clear();
        this.knownMarkerIds.clear();
        this.pendingMarkerIds.clear();
        this.markerCursor = null;
    }

    private static void notify(String text, boolean warning, long duration) {
        ToastManager.send(text,
                warning ? ToastManager.iiliilliliilliliilliliillilliililliililiililli.WARNING
                        : ToastManager.iiliilliliilliliilliliillilliililliililiililli.INFO,
                duration);
    }

    public String getUsername() {
        try {
            String name = mc.getSession().getUsername();
            if (name != null && !name.isEmpty()) return name;
        } catch (Throwable ignored) {
        }
        if (mc.player != null) {
            String name = mc.player.getName().getString();
            if (name != null && !name.isEmpty()) return name;
        }
        return "User";
    }

    public String getUid() {
        try {
            UUID uuid = mc.getSession().getUuidOrNull();
            if (uuid != null) return uuid.toString();
        } catch (Throwable ignored) {
        }
        if (mc.player != null) {
            return mc.player.getUuid().toString();
        }
        return "#1";
    }

    private String getDimension() {
        if (mc.world == null) return "overworld";
        return mc.world.getRegistryKey().getValue().getPath();
    }

    private JsonObject sendRequest(String endpoint, JsonObject body) {
        return sendRequest(endpoint, body, 2500);
    }

    private JsonObject sendRequest(String endpoint, JsonObject body, int timeout) {
        JsonObject result = sendSingleHttp(PRIMARY_API_URL + endpoint, body, timeout);
        if (result != null || LOCAL_API_URL.isEmpty()) return result;

        return sendSingleHttp(LOCAL_API_URL + endpoint, body, timeout);
    }

    private JsonObject sendSingleHttp(String urlStr, JsonObject body, int timeout) {
        HttpURLConnection conn = null;
        try {
            URL url = URI.create(urlStr).toURL();
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            conn.setRequestProperty("Accept", "application/json");
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36");
            String adminKey = System.getProperty("party.adminKey", "");
            if (!adminKey.isEmpty()) {
                conn.setRequestProperty("X-Admin-Key", adminKey);
            }
            conn.setRequestProperty("X-Exclusive-User", getUsername());
            conn.setConnectTimeout(timeout);
            conn.setReadTimeout(timeout);
            conn.setDoOutput(true);

            try (OutputStreamWriter writer = new OutputStreamWriter(conn.getOutputStream(), StandardCharsets.UTF_8)) {
                writer.write(GSON.toJson(body));
                writer.flush();
            }

            int code = conn.getResponseCode();
            if (code >= 200 && code < 400) {
                try (InputStreamReader reader = new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8)) {
                    return JsonParser.parseReader(reader).getAsJsonObject();
                }
            } else if (conn.getErrorStream() != null) {
                try (InputStreamReader reader = new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8)) {
                    return JsonParser.parseReader(reader).getAsJsonObject();
                }
            }
        } catch (Throwable ignored) {
        } finally {
            if (conn != null) conn.disconnect();
        }
        return null;
    }
}

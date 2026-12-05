package fr.chiasse.bedwars.replay;

import fr.chiasse.bedwars.api.ReplayRecorder;
import fr.chiasse.bedwars.model.GameSummary;
import fr.chiasse.bedwars.model.PlayerResult;
import org.bukkit.Location;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Enregistreur événementiel : rien de couteux n'est fait pendant la partie,
 * la sérialisation a lieu à la fin, hors du thread principal.
 */
public final class ReplayRecorderImpl implements ReplayRecorder {

    private final String gameId;
    private final Map<String, Object> metadata;
    private final long maxBytes;
    private final Consumer<ReplayData> sink;
    private final long startNanos = System.nanoTime();

    private final List<ReplayData.Event> events = new ArrayList<>();
    private final List<ReplayData.Snapshot> snapshots = new ArrayList<>();
    private final Map<String, ReplayData.Pos> pending = new LinkedHashMap<>();
    private final Map<String, String> names = new LinkedHashMap<>();
    private final Map<String, String> teams = new LinkedHashMap<>();
    private final Set<String> winners = new LinkedHashSet<>();

    private long currentSecond = -1;
    private long approxBytes;
    private boolean trimmed;
    private volatile boolean active = true;

    public ReplayRecorderImpl(String gameId, Map<String, Object> metadata, long maxBytes, Consumer<ReplayData> sink) {
        this.gameId = gameId;
        this.metadata = metadata == null ? Map.of() : new LinkedHashMap<>(metadata);
        this.maxBytes = Math.max(256 * 1024L, maxBytes);
        this.sink = sink;
        captureMetadataPlayers();
    }

    private void captureMetadataPlayers() {
        Object raw = metadata.get("players");
        if (!(raw instanceof Collection<?> collection)) {
            return;
        }
        for (Object entry : collection) {
            if (entry instanceof Map<?, ?> map) {
                String uuid = mapValue(map, "uuid");
                String name = mapValue(map, "name");
                String team = mapValue(map, "team");
                if (!uuid.isBlank()) {
                    names.put(uuid, name.isBlank() ? uuid.substring(0, Math.min(8, uuid.length())) : name);
                    if (!team.isBlank() && !"null".equals(team)) {
                        teams.put(uuid, team);
                    }
                }
            }
        }
    }

    private static String mapValue(Map<?, ?> map, String key) {
        Object value = map.get(key);
        return value == null ? "" : String.valueOf(value);
    }

    private long elapsed() {
        return (System.nanoTime() - startNanos) / 1_000_000L;
    }

    @Override
    public String gameId() {
        return gameId;
    }

    @Override
    public boolean active() {
        return active;
    }

    @Override
    public void log(String type, Map<String, Object> data) {
        if (!active || type == null) {
            return;
        }
        long t = elapsed();
        Map<String, Object> safe = sanitize(data);
        captureIdentity(safe);
        events.add(new ReplayData.Event(t, type, safe));
        approxBytes += 48L + type.length() + estimate(safe);
        trimIfNeeded();
    }

    @Override
    public void position(UUID player, Location location) {
        if (!active || player == null || location == null) {
            return;
        }
        long second = elapsed() / 1000L;
        if (second != currentSecond) {
            flushSnapshot();
            currentSecond = second;
        }
        String id = player.toString();
        ReplayData.Pos pos = pending.computeIfAbsent(id, key -> new ReplayData.Pos());
        pos.uuid = id;
        pos.x = location.getX();
        pos.y = location.getY();
        pos.z = location.getZ();
        pos.yaw = location.getYaw();
        pos.pitch = location.getPitch();
        if (pos.team == null) {
            pos.team = teams.get(id);
        }
        approxBytes += 8;
    }

    @Override
    public void snapshot(UUID player, String type, Map<String, Object> data) {
        if (!active || player == null) {
            return;
        }
        String id = player.toString();
        Map<String, Object> safe = sanitize(data);
        String name = stringOf(safe.get("name"));
        if (name != null) {
            names.put(id, name);
        }
        String team = stringOf(safe.get("team"));
        if (team != null) {
            teams.put(id, team);
        }
        ReplayData.Pos pos = pending.computeIfAbsent(id, key -> new ReplayData.Pos());
        pos.uuid = id;
        if (team != null) {
            pos.team = team;
        }
        Object health = safe.get("health");
        if (health instanceof Number number) {
            pos.health = number.doubleValue();
        }
        Object alive = safe.get("alive");
        if (alive instanceof Boolean bool) {
            pos.alive = bool;
        }
        Object item = safe.get("item");
        if (item != null) {
            pos.item = String.valueOf(item);
        }
        if (type != null && !"state".equals(type)) {
            events.add(new ReplayData.Event(elapsed(), type, safe));
            approxBytes += 64;
        }
    }

    private void flushSnapshot() {
        if (pending.isEmpty()) {
            return;
        }
        ReplayData.Snapshot snapshot = new ReplayData.Snapshot(Math.max(0, currentSecond) * 1000L);
        for (ReplayData.Pos pos : pending.values()) {
            snapshot.positions.add(pos.copy());
        }
        snapshots.add(snapshot);
        pending.clear();
        approxBytes += 96L + snapshot.positions.size() * 72L;
        trimIfNeeded();
    }

    private void trimIfNeeded() {
        if (approxBytes <= maxBytes) {
            return;
        }
        trimmed = true;
        while (approxBytes > maxBytes && snapshots.size() > 8) {
            ReplayData.Snapshot removed = snapshots.remove(0);
            approxBytes -= 96L + removed.positions.size() * 72L;
        }
        while (approxBytes > maxBytes && events.size() > 32) {
            ReplayData.Event removed = events.remove(0);
            approxBytes -= 48L + (removed.type == null ? 0 : removed.type.length());
        }
    }

    @Override
    public void finish(GameSummary summary) {
        if (!active) {
            return;
        }
        flushSnapshot();
        active = false;
        ReplayData data = build(summary);
        if (sink != null && data != null) {
            sink.accept(data);
        }
    }

    private ReplayData build(GameSummary summary) {
        ReplayData data = new ReplayData();
        data.gameId = gameId;
        data.id = gameId;
        data.metadata.putAll(metadata);
        data.events = new ArrayList<>(events);
        data.snapshots = new ArrayList<>(snapshots);
        data.trimmed = trimmed;
        if (summary != null) {
            data.arena = summary.arena;
            data.theme = summary.theme;
            data.mode = summary.mode;
            data.variant = summary.variant;
            data.winnerTeam = summary.winnerTeam;
            data.startedAt = summary.startedAt > 0 ? summary.startedAt : System.currentTimeMillis() - elapsed();
            data.endedAt = summary.endedAt > 0 ? summary.endedAt : System.currentTimeMillis();
            for (PlayerResult result : summary.players) {
                if (result.uuid == null) {
                    continue;
                }
                String id = result.uuid.toString();
                if (result.name != null) {
                    names.put(id, result.name);
                }
                if (result.team != null) {
                    teams.put(id, result.team);
                }
                if (result.winner) {
                    winners.add(id);
                }
            }
        } else {
            data.startedAt = System.currentTimeMillis() - elapsed();
            data.endedAt = System.currentTimeMillis();
        }
        if (data.startedAt <= 0) {
            data.startedAt = System.currentTimeMillis() - elapsed();
        }
        if (data.endedAt <= data.startedAt) {
            data.endedAt = data.startedAt + elapsed();
        }
        for (String id : unionPlayers()) {
            data.players.add(new ReplayData.PlayerInfo(id, names.getOrDefault(id, id), teams.get(id), winners.contains(id)));
        }
        return data;
    }

    private Set<String> unionPlayers() {
        Set<String> all = new LinkedHashSet<>(names.keySet());
        all.addAll(teams.keySet());
        all.addAll(winners);
        return all;
    }

    @Override
    public void abort(String reason) {
        active = false;
        events.clear();
        snapshots.clear();
        pending.clear();
    }

    @Override
    public long sizeEstimate() {
        return approxBytes + 128L;
    }

    // ---- helpers de sérialisation sûre ----

    private void captureIdentity(Map<String, Object> data) {
        String uuid = stringOf(data.get("uuid"));
        if (uuid == null) {
            return;
        }
        String name = stringOf(data.get("name"));
        if (name != null) {
            names.put(uuid, name);
        }
        String team = stringOf(data.get("team"));
        if (team != null) {
            teams.put(uuid, team);
        }
    }

    private static String stringOf(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private long estimate(Object value) {
        if (value == null) {
            return 4;
        }
        if (value instanceof Map<?, ?> map) {
            long total = 8;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                total += 16 + estimate(entry.getValue());
            }
            return total;
        }
        if (value instanceof Collection<?> collection) {
            long total = 8;
            for (Object entry : collection) {
                total += estimate(entry);
            }
            return total;
        }
        return 16;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> sanitize(Map<String, Object> input) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (input == null) {
            return result;
        }
        for (Map.Entry<String, Object> entry : input.entrySet()) {
            if (entry.getKey() == null) {
                continue;
            }
            result.put(entry.getKey(), sanitizeValue(entry.getValue()));
        }
        return result;
    }

    private Object sanitizeValue(Object value) {
        if (value == null || value instanceof Number || value instanceof Boolean) {
            return value;
        }
        if (value instanceof UUID uuid) {
            return uuid.toString();
        }
        if (value instanceof CharSequence sequence) {
            String text = sequence.toString();
            return text.length() > 160 ? text.substring(0, 160) : text;
        }
        if (value instanceof Enum<?> enumeration) {
            return enumeration.name();
        }
        if (value instanceof Map<?, ?> map) {
            Map<String, Object> copy = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                copy.put(String.valueOf(entry.getKey()), sanitizeValue(entry.getValue()));
            }
            return copy;
        }
        if (value instanceof Collection<?> collection) {
            List<Object> copy = new ArrayList<>();
            int limit = 0;
            for (Object entry : collection) {
                if (limit++ >= 64) {
                    break;
                }
                copy.add(sanitizeValue(entry));
            }
            return copy;
        }
        if (value instanceof Location location) {
            Map<String, Object> copy = new LinkedHashMap<>();
            copy.put("x", location.getX());
            copy.put("y", location.getY());
            copy.put("z", location.getZ());
            copy.put("world", location.getWorld() == null ? "" : location.getWorld().getName());
            return copy;
        }
        String fallback = value.toString();
        return fallback.length() > 160 ? fallback.substring(0, 160) : fallback;
    }
}

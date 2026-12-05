package fr.chiasse.bedwars.replay;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Format de replay versionné : métadonnées, joueurs, journal d'évènements
 * et snapshots d'état. Volontairement simple (POJO Gson) pour rester
 * compatible entre versions et exportable vers des outils externes.
 */
public class ReplayData {

    public int formatVersion = ReplayFormat.VERSION;
    public String id;
    public String gameId;
    public String arena;
    public String theme;
    public String mode;
    public String variant;
    public String winnerTeam;
    public long startedAt;
    public long endedAt;
    public boolean trimmed;
    public Map<String, Object> metadata = new LinkedHashMap<>();
    public List<PlayerInfo> players = new ArrayList<>();
    public List<Event> events = new ArrayList<>();
    public List<Snapshot> snapshots = new ArrayList<>();

    public long durationMs() {
        return Math.max(1, endedAt - startedAt);
    }

    public PlayerInfo player(String uuid) {
        for (PlayerInfo info : players) {
            if (info.uuid != null && info.uuid.equals(uuid)) {
                return info;
            }
        }
        return null;
    }

    /** Evenements de changement de blocs uniquement. */
    public List<Event> blockEvents() {
        List<Event> result = new ArrayList<>();
        for (Event event : events) {
            if ("block_place".equals(event.type) || "block_break".equals(event.type)) {
                result.add(event);
            }
        }
        return result;
    }

    public static class PlayerInfo {
        public String uuid;
        public String name;
        public String team;
        public boolean winner;

        public PlayerInfo() {
        }

        public PlayerInfo(String uuid, String name, String team, boolean winner) {
            this.uuid = uuid;
            this.name = name;
            this.team = team;
            this.winner = winner;
        }

        public String display() {
            return name == null ? uuid : name;
        }
    }

    public static class Event {
        public long t;
        public String type;
        public Map<String, Object> data = new LinkedHashMap<>();

        public Event() {
        }

        public Event(long t, String type, Map<String, Object> data) {
            this.t = t;
            this.type = type;
            this.data = data == null ? new LinkedHashMap<>() : data;
        }
    }

    public static class Snapshot {
        public long t;
        public List<Pos> positions = new ArrayList<>();

        public Snapshot() {
        }

        public Snapshot(long t) {
            this.t = t;
        }

        public Pos get(String uuid) {
            for (Pos pos : positions) {
                if (pos.uuid != null && pos.uuid.equals(uuid)) {
                    return pos;
                }
            }
            return null;
        }
    }

    public static class Pos {
        public String uuid;
        public double x;
        public double y;
        public double z;
        public float yaw;
        public float pitch;
        public double health = 20.0;
        public String team;
        public boolean alive = true;
        public String item;

        public Pos() {
        }

        public Pos copy() {
            Pos copy = new Pos();
            copy.uuid = uuid;
            copy.x = x;
            copy.y = y;
            copy.z = z;
            copy.yaw = yaw;
            copy.pitch = pitch;
            copy.health = health;
            copy.team = team;
            copy.alive = alive;
            copy.item = item;
            return copy;
        }

        public org.bukkit.Location toLocation(org.bukkit.World world) {
            return world == null ? null : new org.bukkit.Location(world, x, y, z, yaw, pitch);
        }
    }
}

package fr.chiasse.bedwars.lobby;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * PNJ du lobby : affichage, compteurs dynamiques et interactions.
 */
public final class NpcManager {

    private static final double LABEL_OFFSET = 2.45;

    private final ChiasseBedWars plugin;
    private final World world;
    private final Map<String, LobbyNpc> npcs = new LinkedHashMap<>();
    private final Map<UUID, String> byEntity = new HashMap<>();
    private final Map<String, TextDisplay> counters = new HashMap<>();
    private final NamespacedKey npcKey;
    private final File customizationFile;
    private YamlConfiguration customization;

    public NpcManager(ChiasseBedWars plugin, World world) {
        this.plugin = plugin;
        this.world = world;
        this.npcKey = new NamespacedKey(plugin, "lobby_npc");
        this.customizationFile = new File(plugin.getDataFolder(), "lobby-npcs.yml");
        this.customization = YamlConfiguration.loadConfiguration(customizationFile);
    }

    /** Personnalisation persistante des PNJ (peau, nom). */
    public void setType(String id, EntityType type) {
        LobbyNpc npc = npcs.get(id);
        if (npc == null) {
            return;
        }
        npc.type = type;
        customization.set("npcs." + id + ".type", type.name());
        saveCustomization();
        spawn(npc);
    }

    public void rename(String id, String displayName) {
        LobbyNpc npc = npcs.get(id);
        if (npc == null) {
            return;
        }
        npc.displayName = displayName;
        customization.set("npcs." + id + ".name", displayName);
        saveCustomization();
        spawn(npc);
    }

    public void setSkin(String id, String playerName) {
        LobbyNpc npc = npcs.get(id);
        if (npc == null) {
            return;
        }
        npc.headPlayer = playerName;
        npc.type = EntityType.ARMOR_STAND;
        customization.set("npcs." + id + ".head", playerName);
        customization.set("npcs." + id + ".type", EntityType.ARMOR_STAND.name());
        saveCustomization();
        spawn(npc);
    }

    private void saveCustomization() {
        try {
            customization.save(customizationFile);
        } catch (Exception exception) {
            plugin.getLogger().warning("Impossible d'enregistrer lobby-npcs.yml : " + exception.getMessage());
        }
    }

    private void applyOverrides(LobbyNpc npc) {
        String path = "npcs." + npc.id;
        String type = customization.getString(path + ".type");
        if (type != null) {
            try {
                npc.type = EntityType.valueOf(type.toUpperCase());
            } catch (IllegalArgumentException ignored) {
                // type inconnu : on garde la valeur par defaut
            }
        }
        String name = customization.getString(path + ".name");
        if (name != null) {
            npc.displayName = name;
        }
        npc.headPlayer = customization.getString(path + ".head", npc.headPlayer);
    }

    public void spawnDefaults() {
        int index = 0;
        GameModeType[] modes = GameModeType.values();
        for (GameModeType mode : modes) {
            int[] column = LobbyLayout.MODE_NPC_POSITIONS[Math.min(index, LobbyLayout.MODE_NPC_POSITIONS.length - 1)];
            LobbyNpc npc = new LobbyNpc("queue_" + mode.key(), mode.colored() + " &f&l" + mode.display().toUpperCase(),
                    "queue:" + mode.name(), EntityType.VILLAGER, LobbyLayout.npcStand(world, column));
            npc.describe("&7" + mode.teamSize() + " joueur(s) par équipe", "&7" + mode.teams() + " équipes");
            spawn(npc);
            index++;
        }

        spawn(new LobbyNpc("private", "&d&lPARTIES PRIVÉES", "menu:private", EntityType.VILLAGER,
                LobbyLayout.npcStand(world, LobbyLayout.PRIVATE_NPC))
                .describe("&7Personnalise ta partie", "&7entre amis."));
        spawn(new LobbyNpc("leaderboard", "&6&lCLASSEMENTS", "menu:leaderboard", EntityType.VILLAGER,
                LobbyLayout.npcStand(world, LobbyLayout.LEADERBOARD_NPC))
                .describe("&7Top joueurs du serveur", "&7et divisions classées."));
        spawn(new LobbyNpc("cosmetics", "&d&lCOSMÉTIQUES", "menu:cosmetics", EntityType.VILLAGER,
                LobbyLayout.npcStand(world, LobbyLayout.COSMETICS_NPC))
                .describe("&7Effets d'élimination,", "&7animations de victoire."));
        spawn(new LobbyNpc("stats", "&f&lSTATISTIQUES", "menu:stats", EntityType.VILLAGER,
                LobbyLayout.npcStand(world, LobbyLayout.STATS_NPC))
                .describe("&7Consulte ta progression", "&7et tes records."));
        spawn(new LobbyNpc("training", "&b&lENTRAÎNEMENT", "menu:training", EntityType.VILLAGER,
                LobbyLayout.npcStand(world, LobbyLayout.TRAINING_NPC))
                .describe("&7Bridging, PvP, lits,", "&7parcours chronométrés."));
        spawn(new LobbyNpc("guild", "&a&lGUILDES", "menu:guild", EntityType.VILLAGER,
                LobbyLayout.npcStand(world, LobbyLayout.GUILD_NPC))
                .describe("&7Fonde ta guilde", "&7et recrute des membres."));
    }

    public void spawn(LobbyNpc npc) {
        remove(npc.id);
        if (!plugin.config().bool("lobby.npcs." + configKey(npc.id), true)) {
            return;
        }
        applyOverrides(npc);
        Location location = npc.location.clone();
        location.getChunk().load();
        Entity entity;
        if (npc.type == EntityType.ARMOR_STAND) {
            String head = npc.headPlayer;
            entity = world.spawn(location, ArmorStand.class, stand -> {
                stand.setMarker(false);
                stand.setBasePlate(false);
                stand.setArms(true);
                stand.setGravity(false);
                stand.setInvisible(false);
                stand.setSilent(true);
                stand.setInvulnerable(true);
                stand.setPersistent(true);
                stand.setCustomNameVisible(false);
                if (head != null && !head.isBlank()) {
                    java.util.UUID id = plugin.getServer().getOfflinePlayer(head).getUniqueId();
                    if (stand.getEquipment() != null) {
                        stand.getEquipment().setHelmet(fr.chiasse.bedwars.util.Items.head(id, " ", null));
                    }
                }
            });
        } else {
            entity = world.spawnEntity(location, npc.type);
            if (entity instanceof LivingEntity living) {
                living.setSilent(true);
                living.setInvulnerable(true);
                living.setPersistent(true);
                living.setCanPickupItems(false);
                living.setRemoveWhenFarAway(false);
                living.setCollidable(false);
            }
            if (entity instanceof Mob mob) {
                mob.setAI(false);
            }
            if (entity instanceof Villager villager) {
                villager.setProfession(Villager.Profession.NONE);
            }
        }
        entity.setPersistent(true);
        entity.setGravity(false);
        entity.setInvulnerable(true);
        entity.setSilent(true);
        entity.customName(Text.c(npc.displayName));
        entity.setCustomNameVisible(true);
        entity.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, npc.id);

        npc.entityId = entity.getUniqueId();
        npcs.put(npc.id, npc);
        byEntity.put(entity.getUniqueId(), npc.id);

        TextDisplay counter = world.spawn(location.clone().add(0, 2.55, 0), TextDisplay.class, display -> {
            display.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
            display.setSeeThrough(true);
            display.setShadowed(false);
            display.setDefaultBackground(false);
            display.setBackgroundColor(org.bukkit.Color.fromARGB(0x33000000));
            display.setPersistent(true);
            display.setViewRange(1.0f);
            display.text(Text.c(description(npc)));
        });
        counter.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, "counter:" + npc.id);
        counters.put(npc.id, counter);
    }

    private String configKey(String id) {
        return switch (id) {
            case "private" -> "private";
            case "leaderboard" -> "leaderboard";
            case "cosmetics" -> "cosmetics";
            case "stats" -> "stats";
            case "training" -> "training";
            case "guild" -> "guild";
            default -> id.startsWith("queue_") ? id.substring("queue_".length()) : id;
        };
    }

    private String description(LobbyNpc npc) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < npc.description.size(); i++) {
            if (i > 0) {
                sb.append('\n');
            }
            sb.append(npc.description.get(i));
        }
        return sb.toString();
    }

    public void handleInteract(Player player, Entity entity) {
        String id = entity.getPersistentDataContainer().get(npcKey, PersistentDataType.STRING);
        if (id == null || id.startsWith("counter:")) {
            return;
        }
        LobbyNpc npc = npcs.get(id);
        if (npc == null) {
            return;
        }
        if (!plugin.config().bool("lobby.npcs." + configKey(npc.id), true)) {
            return;
        }
        perform(player, npc);
    }

    private void perform(Player player, LobbyNpc npc) {
        String action = npc.action == null ? "" : npc.action;
        try {
            if (action.startsWith("queue:")) {
                GameModeType mode = GameModeType.parse(action.substring("queue:".length()));
                queue(player, mode);
                return;
            }
            switch (action) {
                case "menu:cosmetics" -> withApi(player, api -> api.cosmetics().openMenu(player));
                case "menu:stats" -> withApi(player, api -> api.stats().openMenu(player, api.profiles().get(player.getUniqueId(), player.getName())));
                case "menu:training" -> withApi(player, api -> api.training().openMenu(player));
                case "menu:leaderboard" -> new LeaderboardMenu(plugin, 0).open(player);
                case "menu:private" -> new ServerMenu(plugin, true).open(player);
                case "menu:guild" -> {
                    plugin.messages().send(player, "lobby.guild-hint");
                    withApi(player, api -> api.messages().sendRaw(player,
                            "&aGuilde &8» &7Utilise &f/guild create <nom> &7pour fonder ta guilde, &f/guild top &7pour le classement."));
                }
                default -> plugin.messages().send(player, "lobby.npc-idle");
            }
        } catch (Exception exception) {
            plugin.getLogger().warning("Action PNJ " + npc.id + " impossible : " + exception.getMessage());
            plugin.messages().send(player, "general.error");
        }
    }

    private void queue(Player player, GameModeType mode) {
        BwApi api = Services.api();
        if (api.queues() == null) {
            plugin.messages().send(player, "general.disabled");
            return;
        }
        if (api.queues().inQueue(player.getUniqueId())) {
            api.queues().leave(player);
            plugin.messages().send(player, "lobby.queue-left");
            return;
        }
        api.queues().join(player, mode, GameVariant.NORMAL, GameSettings.defaults(mode));
    }

    private void withApi(Player player, java.util.function.Consumer<BwApi> action) {
        if (!Services.ready()) {
            plugin.messages().send(player, "general.disabled");
            return;
        }
        action.accept(Services.api());
    }

    /** Les PNJ regardent le joueur le plus proche (animation discrete). */
    public void tickLook() {
        for (LobbyNpc npc : npcs.values()) {
            if (npc.entityId == null) {
                continue;
            }
            Entity entity = plugin.getServer().getEntity(npc.entityId);
            if (entity == null || !entity.isValid()) {
                continue;
            }
            Player nearest = null;
            double best = 64;
            for (Player player : world.getPlayers()) {
                double distance = player.getLocation().distanceSquared(entity.getLocation());
                if (distance < best) {
                    best = distance;
                    nearest = player;
                }
            }
            if (nearest != null) {
                org.bukkit.util.Vector direction = nearest.getEyeLocation().toVector()
                        .subtract(entity.getLocation().add(0, 1.6, 0).toVector());
                Location look = entity.getLocation().clone().setDirection(direction);
                entity.setRotation(look.getYaw(), look.getPitch());
            }
        }
    }

    public void tickCounters() {
        BwApi api = Services.ready() ? Services.api() : null;
        Map<GameModeType, Integer> counts = api == null || api.queues() == null ? Map.of() : api.queues().counts();
        int activeGames = api == null || api.games() == null ? 0 : api.games().count();
        for (LobbyNpc npc : npcs.values()) {
            TextDisplay display = counters.get(npc.id);
            if (display == null || !display.isValid()) {
                continue;
            }
            String key = npc.counterKey();
            if (key != null) {
                GameModeType mode = GameModeType.parse(key);
                int waiting = counts.getOrDefault(mode, 0);
                int needed = Math.max(2, mode.teamSize() * 2);
                display.text(Text.c("&f" + mode.display() + " &8» " + (waiting > 0 ? "&a" + waiting : "&c0")
                        + " &7en attente\n&8min. &7" + needed));
            } else {
                display.text(Text.c(description(npc) + "\n&8parties &7" + activeGames));
            }
        }
    }

    public void updateDisplay(LobbyNpc npc) {
        TextDisplay display = counters.get(npc.id);
        if (display != null && display.isValid()) {
            display.text(Text.c(description(npc)));
        }
    }

    public void remove(String id) {
        LobbyNpc npc = npcs.remove(id);
        if (npc != null && npc.entityId != null) {
            byEntity.remove(npc.entityId);
            Entity entity = plugin.getServer().getEntity(npc.entityId);
            if (entity != null) {
                entity.remove();
            }
        }
        TextDisplay display = counters.remove(id);
        if (display != null) {
            display.remove();
        }
    }

    public void removeAll() {
        for (String id : new ArrayList<>(npcs.keySet())) {
            remove(id);
        }
        npcs.clear();
        byEntity.clear();
    }

    public List<LobbyNpc> npcs() {
        return new ArrayList<>(npcs.values());
    }
}

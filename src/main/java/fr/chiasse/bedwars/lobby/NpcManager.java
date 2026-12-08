package fr.chiasse.bedwars.lobby;

import com.destroystokyo.paper.SkinParts;
import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.api.BwApi;
import fr.chiasse.bedwars.core.Messages;
import fr.chiasse.bedwars.i18n.Language;
import fr.chiasse.bedwars.model.GameModeType;
import fr.chiasse.bedwars.model.GameSettings;
import fr.chiasse.bedwars.model.GameVariant;
import fr.chiasse.bedwars.services.Services;
import fr.chiasse.bedwars.util.Text;
import io.papermc.paper.datacomponent.item.ResolvableProfile;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mannequin;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.entity.Villager;
import org.bukkit.inventory.MainHand;
import org.bukkit.persistence.PersistentDataType;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.util.ArrayList;
import java.util.EnumMap;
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
    private static final String[] MODE_SKINS = {
            "Technoblade", "Grian", "jeb_", "Notch"
    };

    private final ChiasseBedWars plugin;
    private final World world;
    private final Map<String, LobbyNpc> npcs = new LinkedHashMap<>();
    private final Map<UUID, String> byEntity = new HashMap<>();
    private final Map<String, Map<Language, TextDisplay>> counters = new HashMap<>();
    private final Map<String, Map<Language, TextDisplay>> labels = new HashMap<>();
    private final NamespacedKey npcKey;
    private final NamespacedKey legacyNpcKey;
    private final File customizationFile;
    private YamlConfiguration customization;

    public NpcManager(ChiasseBedWars plugin, World world) {
        this.plugin = plugin;
        this.world = world;
        this.npcKey = new NamespacedKey(plugin, "lobby_npc");
        // Ancienne namespace utilisee avant le renommage en ChiasseGames.
        this.legacyNpcKey = new NamespacedKey("chiassebedwars", "lobby_npc");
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
        npc.skin = playerName;
        npc.type = EntityType.MANNEQUIN;
        customization.set("npcs." + id + ".skin", playerName);
        customization.set("npcs." + id + ".head", playerName);
        customization.set("npcs." + id + ".type", EntityType.MANNEQUIN.name());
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
        String skin = customization.getString(path + ".skin");
        if (skin == null) {
            skin = customization.getString(path + ".head");
        }
        if (skin != null && !skin.isBlank()) {
            npc.skin = skin;
            npc.headPlayer = skin;
        }
        // Les anciens PNJ utilisaient des têtes sur armor stand ou des
        // villageois : on migre automatiquement vers le modèle joueur 3D.
        if (npc.type == EntityType.ARMOR_STAND || npc.type == EntityType.VILLAGER) {
            npc.type = EntityType.MANNEQUIN;
        }
    }

    public void spawnDefaults() {
        // Nettoie aussi les anciens villageois qui auraient survecu a un redemarrage.
        purgeOrphans();
        int index = 0;
        GameModeType[] modes = GameModeType.values();
        for (GameModeType mode : modes) {
            int[] column = LobbyLayout.MODE_NPC_POSITIONS[Math.min(index, LobbyLayout.MODE_NPC_POSITIONS.length - 1)];
            String modeLabel = plugin.messages().modeName(plugin.messages().defaultLanguage(), mode);
            LobbyNpc npc = new LobbyNpc("queue_" + mode.key(), mode.color() + modeLabel + " &f&l"
                    + modeLabel.toUpperCase(java.util.Locale.ROOT),
                    "queue:" + mode.name(), EntityType.MANNEQUIN, LobbyLayout.npcStand(world, column));
            npc.skin(MODE_SKINS[Math.min(index, MODE_SKINS.length - 1)]);
            npc.describe("&7" + mode.teamSize() + " joueur(s) par équipe", "&7" + mode.teams() + " équipes");
            spawn(npc);
            index++;
        }

        spawn(new LobbyNpc("private", "&d&lPARTIES PRIVÉES", "menu:private", EntityType.MANNEQUIN,
                LobbyLayout.npcStand(world, LobbyLayout.PRIVATE_NPC))
                .skin("Dinnerbone")
                .describe("&7Personnalise ta partie", "&7entre amis."));
        spawn(new LobbyNpc("leaderboard", "&6&lCLASSEMENTS", "menu:leaderboard", EntityType.MANNEQUIN,
                LobbyLayout.npcStand(world, LobbyLayout.LEADERBOARD_NPC))
                .skin("Hypixel")
                .describe("&7Top joueurs du serveur", "&7et divisions classées."));
        spawn(new LobbyNpc("cosmetics", "&d&lCOSMÉTIQUES", "menu:cosmetics", EntityType.MANNEQUIN,
                LobbyLayout.npcStand(world, LobbyLayout.COSMETICS_NPC))
                .skin("CaptainSparklez")
                .describe("&7Effets d'élimination,", "&7animations de victoire."));
        spawn(new LobbyNpc("stats", "&f&lSTATISTIQUES", "menu:stats", EntityType.MANNEQUIN,
                LobbyLayout.npcStand(world, LobbyLayout.STATS_NPC))
                .skin("SethBling")
                .describe("&7Consulte ta progression", "&7et tes records."));
        spawn(new LobbyNpc("training", "&b&lENTRAÎNEMENT", "menu:training", EntityType.MANNEQUIN,
                LobbyLayout.npcStand(world, LobbyLayout.TRAINING_NPC))
                .skin("Dream")
                .describe("&7Bridging, PvP, lits,", "&7parcours chronométrés."));
        spawn(new LobbyNpc("guild", "&a&lGUILDES", "menu:guild", EntityType.MANNEQUIN,
                LobbyLayout.npcStand(world, LobbyLayout.GUILD_NPC))
                .skin("fWhip")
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
        if (npc.type == EntityType.MANNEQUIN) {
            entity = world.spawn(location, Mannequin.class, mannequin -> {
                mannequin.setProfile(skinProfile(npc.skin));
                mannequin.setImmovable(true);
                mannequin.setGravity(false);
                mannequin.setInvulnerable(true);
                mannequin.setSilent(true);
                mannequin.setCollidable(false);
                mannequin.setPersistent(true);
                mannequin.setSkinParts(SkinParts.allParts());
                mannequin.setMainHand(MainHand.RIGHT);
                mannequin.setDescription(null);
            });
        } else if (npc.type == EntityType.ARMOR_STAND) {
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
        // Le nom est affiche par un TextDisplay traduit : la plaque vanilla est masquee.
        entity.customName(null);
        entity.setCustomNameVisible(false);
        entity.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, npc.id);

        npc.entityId = entity.getUniqueId();
        npcs.put(npc.id, npc);
        byEntity.put(entity.getUniqueId(), npc.id);

        Map<Language, TextDisplay> labelVariants = new EnumMap<>(Language.class);
        for (Language language : Language.values()) {
            TextDisplay label = world.spawn(location.clone().add(0, 2.55, 0), TextDisplay.class, display -> {
                display.setVisibleByDefault(false);
                display.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
                display.setSeeThrough(true);
                display.setShadowed(false);
                display.setDefaultBackground(false);
                display.setBackgroundColor(org.bukkit.Color.fromARGB(0x33000000));
                display.setPersistent(true);
                display.setViewRange(1.0f);
                display.text(Text.c(labelText(npc, language)));
            });
            label.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, "label:" + npc.id);
            labelVariants.put(language, label);
        }
        labels.put(npc.id, labelVariants);

        Map<Language, TextDisplay> counterVariants = new EnumMap<>(Language.class);
        for (Language language : Language.values()) {
            TextDisplay counter = world.spawn(location.clone().add(0, 2.20, 0), TextDisplay.class, display -> {
                display.setVisibleByDefault(false);
                display.setBillboard(org.bukkit.entity.Display.Billboard.CENTER);
                display.setSeeThrough(true);
                display.setShadowed(false);
                display.setDefaultBackground(false);
                display.setBackgroundColor(org.bukkit.Color.fromARGB(0x33000000));
                display.setPersistent(true);
                display.setViewRange(1.0f);
                display.text(Text.c(description(npc, language)));
            });
            counter.getPersistentDataContainer().set(npcKey, PersistentDataType.STRING, "counter:" + npc.id);
            counterVariants.put(language, counter);
        }
        counters.put(npc.id, counterVariants);
        applyVisibilityAll();
    }

    private ResolvableProfile skinProfile(String playerName) {
        String skin = playerName == null || playerName.isBlank() ? "Steve" : playerName.trim();
        return ResolvableProfile.resolvableProfile().name(skin).build();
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

    /** Nom traduit du PNJ (un nom personnalise par l'admin reste prioritaire). */
    private String labelText(LobbyNpc npc, Language language) {
        String custom = customization.getString("npcs." + npc.id + ".name");
        if (custom != null && !custom.isBlank()) {
            return custom;
        }
        if (npc.counterKey() != null) {
            GameModeType mode = GameModeType.parse(npc.counterKey());
            String modeLabel = plugin.messages().modeName(language, mode);
            return mode.color() + modeLabel + " &f&l" + modeLabel.toUpperCase(java.util.Locale.ROOT);
        }
        return plugin.messages().get(language, "gui.npc." + npc.id + ".name");
    }

    /** Description traduite du PNJ, une ligne par element. */
    private String description(LobbyNpc npc, Language language) {
        Messages messages = plugin.messages();
        List<String> lines = new ArrayList<>();
        if (npc.counterKey() != null) {
            GameModeType mode = GameModeType.parse(npc.counterKey());
            lines.add(messages.get(language, "gui.npc.queue.line1", "size", mode.teamSize()));
            lines.add(messages.get(language, "gui.npc.queue.line2", "teams", mode.teams()));
        } else {
            lines.add(messages.get(language, "gui.npc." + npc.id + ".line1"));
            lines.add(messages.get(language, "gui.npc." + npc.id + ".line2"));
        }
        return String.join("\n", lines);
    }

    /** Affiche la variante de langue de chaque PNJ au joueur. */
    public void applyVisibility(Player player) {
        if (player == null || !player.isOnline()) {
            return;
        }
        Language language = plugin.messages().languageOf(player);
        for (Map<Language, TextDisplay> variants : labels.values()) {
            toggle(player, language, variants);
        }
        for (Map<Language, TextDisplay> variants : counters.values()) {
            toggle(player, language, variants);
        }
    }

    public void applyVisibilityAll() {
        for (Player player : world.getPlayers()) {
            applyVisibility(player);
        }
    }

    private static void toggle(Player player, Language language, Map<Language, TextDisplay> variants) {
        for (Map.Entry<Language, TextDisplay> entry : variants.entrySet()) {
            TextDisplay display = entry.getValue();
            if (display == null || !display.isValid()) {
                continue;
            }
            if (entry.getKey() == language) {
                player.showEntity(fr.chiasse.bedwars.ChiasseBedWars.get(), display);
            } else {
                player.hideEntity(fr.chiasse.bedwars.ChiasseBedWars.get(), display);
            }
        }
    }

    private String npcId(Entity entity) {
        String id = entity.getPersistentDataContainer().get(npcKey, PersistentDataType.STRING);
        if (id == null) {
            id = entity.getPersistentDataContainer().get(legacyNpcKey, PersistentDataType.STRING);
        }
        return id;
    }

    public void handleInteract(Player player, Entity entity) {
        String id = npcId(entity);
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
            Map<Language, TextDisplay> variants = counters.get(npc.id);
            if (variants == null) {
                continue;
            }
            for (Map.Entry<Language, TextDisplay> entry : variants.entrySet()) {
                TextDisplay display = entry.getValue();
                if (display == null || !display.isValid()) {
                    continue;
                }
                Language language = entry.getKey();
                String key = npc.counterKey();
                if (key != null) {
                    GameModeType mode = GameModeType.parse(key);
                    int waiting = counts.getOrDefault(mode, 0);
                    int needed = Math.max(2, mode.teamSize() * 2);
                    display.text(Text.c(plugin.messages().get(language, "gui.npc.queue.count",
                            "mode", plugin.messages().modeName(language, mode),
                            "count", waiting > 0 ? "&a" + waiting : "&c0",
                            "needed", needed)));
                } else {
                    display.text(Text.c(description(npc, language) + "\n"
                            + plugin.messages().get(language, "gui.npc.games", "count", activeGames)));
                }
            }
        }
        applyVisibilityAll();
    }

    public void updateDisplay(LobbyNpc npc) {
        Map<Language, TextDisplay> variants = counters.get(npc.id);
        if (variants != null) {
            for (Map.Entry<Language, TextDisplay> entry : variants.entrySet()) {
                TextDisplay display = entry.getValue();
                if (display != null && display.isValid()) {
                    display.text(Text.c(description(npc, entry.getKey())));
                }
            }
        }
        Map<Language, TextDisplay> nameVariants = labels.get(npc.id);
        if (nameVariants != null) {
            for (Map.Entry<Language, TextDisplay> entry : nameVariants.entrySet()) {
                TextDisplay display = entry.getValue();
                if (display != null && display.isValid()) {
                    display.text(Text.c(labelText(npc, entry.getKey())));
                }
            }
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
        removeVariants(counters.remove(id));
        removeVariants(labels.remove(id));
    }

    private static void removeVariants(Map<Language, TextDisplay> variants) {
        if (variants == null) {
            return;
        }
        for (TextDisplay display : variants.values()) {
            if (display != null) {
                display.remove();
            }
        }
    }

    /** Supprime les PNJ et compteurs restes dans le monde apres un redemarrage. */
    public void purgeOrphans() {
        for (Entity entity : new ArrayList<>(world.getEntities())) {
            if (npcId(entity) != null) {
                entity.remove();
            }
        }
    }

    public void removeAll() {
        for (String id : new ArrayList<>(npcs.keySet())) {
            remove(id);
        }
        npcs.clear();
        byEntity.clear();
        purgeOrphans();
    }

    public List<LobbyNpc> npcs() {
        return new ArrayList<>(npcs.values());
    }
}

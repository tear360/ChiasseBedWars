package fr.chiasse.bedwars.util;

import org.bukkit.Material;

/**
 * Icônes du resource pack pour les interfaces.
 *
 * Le custom_model_data est défini dans assets/minecraft/items/&lt;material&gt;.json.
 * Le matériau de base reste reconnaissable lorsque le pack n'est pas installé.
 */
public enum UiIcon {

    PLAY("play", 2001, Material.COMPASS),
    BEDWARS("bedwars", 2002, Material.RED_BED),
    SHEEPWARS("sheepwars", 2003, Material.WHITE_WOOL),
    STATS("stats", 2004, Material.PAPER),
    COSMETICS("cosmetics", 2005, Material.NETHER_STAR),
    SOCIAL("social", 2006, Material.SLIME_BALL),
    DAILY("daily", 2007, Material.EMERALD),
    SERVER("server", 2008, Material.FEATHER),
    TRAINING("training", 2009, Material.DIAMOND_SWORD),
    REPLAYS("replays", 2010, Material.BOOK),
    LEADERBOARD("leaderboard", 2011, Material.GOLD_BLOCK),
    CLOSE("close", 2012, Material.BARRIER),
    BACK("back", 2013, Material.ARROW),
    QUEUE("queue", 2014, Material.COMPASS),
    VOTE("vote", 2015, Material.COMPARATOR),
    SETTINGS("settings", 2016, Material.COMPARATOR);

    private final String id;
    private final int customModelData;
    private final Material material;

    UiIcon(String id, int customModelData, Material material) {
        this.id = id;
        this.customModelData = customModelData;
        this.material = material;
    }

    public String id() {
        return id;
    }

    public int customModelData() {
        return customModelData;
    }

    public Material material() {
        return material;
    }
}

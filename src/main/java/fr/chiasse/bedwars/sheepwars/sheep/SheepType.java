package fr.chiasse.bedwars.sheepwars.sheep;

import org.bukkit.Material;

/**
 * Catalogue des moutons livres avec SheepWars.
 *
 * Le type ne contient que l'identite et les valeurs par defaut : tous les
 * reglages d'equilibrage vivent dans sheep-types.yml (SheepDefinition), ce qui
 * permet d'ajouter un mouton en ajoutant une entree ici + une capacite dans
 * le registre d'abilities, sans toucher au reste du systeme.
 *
 * Les particules et sons sont stockes par nom (pas par enum Bukkit) : le
 * catalogue reste utilisable hors serveur (tests) et une valeur inconnue est
 * simplement ignoree au rendu.
 */
public enum SheepType {

    EXPLOSIVE("explosive", "Mouton explosif", Rarity.RARE, 1001,
            "EXPLOSION", "entity.generic.explode",
            1.45, 0.045, 6.0, 60, 8.0, 60, 20),
    POISON("poison", "Mouton empoisonne", Rarity.RARE, 1002,
            "ITEM_SLIME", "block.brewing_stand.brew",
            1.30, 0.05, 5.0, 120, 4.0, 100, 20),
    SLOWING("slowing", "Mouton ralentissant", Rarity.COMMON, 1003,
            "SNOWFLAKE", "entity.slime.squish",
            1.35, 0.05, 6.0, 140, 3.0, 120, 20),
    HEALER("healer", "Mouton soigneur", Rarity.COMMON, 1004,
            "HEART", "block.amethyst_block.chime",
            1.20, 0.05, 7.0, 60, 0.0, 60, 20),
    FLAME("flame", "Mouton enflamme", Rarity.COMMON, 1005,
            "FLAME", "item.firecharge.use",
            1.40, 0.045, 5.0, 80, 6.0, 80, 20),
    ICE("ice", "Mouton de glace", Rarity.EPIC, 1006,
            "SNOWFLAKE", "block.glass.break",
            1.30, 0.05, 7.0, 160, 4.0, 140, 20),
    REPULSOR("repulsor", "Mouton repulseur", Rarity.RARE, 1007,
            "DRAGON_BREATH", "entity.illusioner.cast_spell",
            1.55, 0.04, 8.0, 60, 9.0, 60, 20),
    PROTECTOR("protector", "Mouton protecteur", Rarity.EPIC, 1008,
            "TOTEM_OF_UNDYING", "block.anvil.land",
            1.15, 0.055, 8.0, 120, 0.0, 80, 20),
    LIGHTNING("lightning", "Mouton foudre", Rarity.LEGENDARY, 1009,
            "ELECTRIC_SPARK", "entity.lightning_bolt.thunder",
            1.70, 0.04, 9.0, 60, 7.0, 60, 20),
    TELEPORTER("teleporter", "Mouton teleporteur", Rarity.EPIC, 1010,
            "END_ROD", "entity.enderman.teleport",
            1.50, 0.045, 7.0, 60, 0.0, 60, 20);

    private final String id;
    private final String display;
    private final Rarity rarity;
    private final int customModelData;
    private final String particleName;
    private final String soundName;
    private final double speed;
    private final double gravity;
    private final double radius;
    private final int durationTicks;
    private final double damage;
    private final int cooldownTicks;
    private final int weight;

    SheepType(String id, String display, Rarity rarity, int customModelData,
              String particleName, String soundName,
              double speed, double gravity, double radius, int durationTicks, double damage,
              int cooldownTicks, int weight) {
        this.id = id;
        this.display = display;
        this.rarity = rarity;
        this.customModelData = customModelData;
        this.particleName = particleName;
        this.soundName = soundName;
        this.speed = speed;
        this.gravity = gravity;
        this.radius = radius;
        this.durationTicks = durationTicks;
        this.damage = damage;
        this.cooldownTicks = cooldownTicks;
        this.weight = weight;
    }

    public String id() {
        return id;
    }

    public String display() {
        return display;
    }

    public Rarity rarity() {
        return rarity;
    }

    public int customModelData() {
        return customModelData;
    }

    public Material material() {
        return Material.SHEEP_SPAWN_EGG;
    }

    public String particleName() {
        return particleName;
    }

    public String soundName() {
        return soundName;
    }

    public double speed() {
        return speed;
    }

    public double gravity() {
        return gravity;
    }

    public double radius() {
        return radius;
    }

    public int durationTicks() {
        return durationTicks;
    }

    public double damage() {
        return damage;
    }

    public int cooldownTicks() {
        return cooldownTicks;
    }

    public int weight() {
        return weight;
    }

    public String messageKey() {
        return "sw.sheep." + id;
    }

    public static SheepType parse(String input) {
        if (input == null) {
            return null;
        }
        String normalized = input.trim().toLowerCase(java.util.Locale.ROOT);
        for (SheepType type : values()) {
            if (type.id.equals(normalized) || type.name().equalsIgnoreCase(normalized)
                    || type.display.equalsIgnoreCase(input.trim())) {
                return type;
            }
        }
        return null;
    }
}

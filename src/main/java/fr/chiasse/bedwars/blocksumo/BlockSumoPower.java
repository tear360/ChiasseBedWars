package fr.chiasse.bedwars.blocksumo;

import org.bukkit.Material;

import java.util.Random;

/**
 * Objets speciaux qui apparaissent sur l'ile centrale.
 */
public enum BlockSumoPower {

    /** Trident : explosion au point d'impact, souffle les joueurs et la laine. */
    TRIDENT("trident", Material.TRIDENT),

    /** Oeuf : echange la position du lanceur avec un autre joueur vivant. */
    EGG("egg", Material.EGG),

    /** Boule de neige : fort recul sur le joueur touche. */
    SNOWBALL("snowball", Material.SNOWBALL),

    /** Charge de vent : repousse tous les joueurs proches. */
    WIND("wind", Material.WIND_CHARGE);

    private final String id;
    private final Material material;

    BlockSumoPower(String id, Material material) {
        this.id = id;
        this.material = material;
    }

    public String id() {
        return id;
    }

    public Material material() {
        return material;
    }

    public String nameKey() {
        return "bsumo.power." + id + ".name";
    }

    public String descKey() {
        return "bsumo.power." + id + ".desc";
    }

    public static BlockSumoPower parse(String value) {
        if (value == null) {
            return null;
        }
        for (BlockSumoPower power : values()) {
            if (power.id.equalsIgnoreCase(value) || power.name().equalsIgnoreCase(value)) {
                return power;
            }
        }
        return null;
    }

    public static BlockSumoPower random(Random random) {
        BlockSumoPower[] values = values();
        return values[random.nextInt(values.length)];
    }
}

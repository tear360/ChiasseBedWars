package fr.chiasse.bedwars.blocksumo;

import fr.chiasse.bedwars.gamemode.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * BlockSumo vu par le registre multi-jeux.
 */
public final class BlockSumoGameMode implements GameMode {

    private final BlockSumoModule module;

    public BlockSumoGameMode(BlockSumoModule module) {
        this.module = module;
    }

    @Override
    public String id() {
        return "blocksumo";
    }

    @Override
    public String display() {
        return "BlockSumo";
    }

    @Override
    public String description() {
        return "Des iles dans le vide, de la laine qui s'effrite : pousse les autres dans le vide.";
    }

    @Override
    public Material icon() {
        return Material.WHITE_WOOL;
    }

    @Override
    public boolean available() {
        return module.available();
    }

    @Override
    public void openMenu(Player player) {
        module.openMenu(player);
    }

    @Override
    public void quickJoin(Player player) {
        module.join(player);
    }

    @Override
    public void leave(Player player) {
        module.leave(player);
    }

    @Override
    public int playing() {
        return module.playing();
    }

    @Override
    public int waiting() {
        return module.waiting();
    }
}

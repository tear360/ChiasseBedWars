package fr.chiasse.bedwars.bomberman;

import fr.chiasse.bedwars.gamemode.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * Bomberman vu par le registre multi-jeux.
 */
public final class BombermanGameMode implements GameMode {

    private final BombermanModule module;

    public BombermanGameMode(BombermanModule module) {
        this.module = module;
    }

    @Override
    public String id() {
        return "bomberman";
    }

    @Override
    public String display() {
        return "Bomberman";
    }

    @Override
    public String description() {
        return "TNT, cobblestone et quatre equipes : fais sauter l'arene avant les autres.";
    }

    @Override
    public Material icon() {
        return Material.TNT;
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

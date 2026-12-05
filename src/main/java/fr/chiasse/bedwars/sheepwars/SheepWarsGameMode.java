package fr.chiasse.bedwars.sheepwars;

import fr.chiasse.bedwars.gamemode.GameMode;
import org.bukkit.Material;
import org.bukkit.entity.Player;

/**
 * SheepWars vu par le registre multi-jeux.
 */
public final class SheepWarsGameMode implements GameMode {

    private final SheepWarsModule module;

    public SheepWarsGameMode(SheepWarsModule module) {
        this.module = module;
    }

    @Override
    public String id() {
        return "sheepwars";
    }

    @Override
    public String display() {
        return "SheepWars";
    }

    @Override
    public String description() {
        return "Moutons explosifs, iles flottantes : fais tomber l'equipe adverse dans le vide.";
    }

    @Override
    public Material icon() {
        return Material.WHITE_WOOL;
    }

    @Override
    public boolean available() {
        return module.config() != null && module.config().enabled();
    }

    @Override
    public void openMenu(Player player) {
        module.openMenu(player);
    }

    @Override
    public void quickJoin(Player player) {
        module.join(player, module.config() == null ? 2 : module.config().playersPerTeam());
    }

    @Override
    public void leave(Player player) {
        module.leave(player);
    }

    @Override
    public int playing() {
        return module.sessions() == null ? 0 : module.sessions().playing();
    }

    @Override
    public int waiting() {
        return module.queues() == null ? 0 : module.queues().total();
    }
}

package fr.chiasse.bedwars.sheepwars;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.sheepwars.game.SwSessions;
import fr.chiasse.bedwars.sheepwars.map.SwArenaStore;
import fr.chiasse.bedwars.sheepwars.map.SwMapGenerator;
import fr.chiasse.bedwars.sheepwars.map.SwMapValidator;
import fr.chiasse.bedwars.sheepwars.queue.SwQueues;
import fr.chiasse.bedwars.sheepwars.replay.SwReplays;
import fr.chiasse.bedwars.sheepwars.sheep.SheepProjectiles;
import fr.chiasse.bedwars.sheepwars.sheep.SheepRegistry;

/**
 * Dependances partagees par les objets du mode SheepWars. Evite les singletons
 * et les dependances circulaires entre packages.
 */
public final class SwContext {

    public final ChiasseBedWars plugin;
    public final SheepWarsConfig config;
    public final SheepRegistry registry;
    public final SwArenaStore arenas;
    public final SheepProjectiles projectiles;
    public final SwReplays replays;
    public final SwMapGenerator generator;
    public final SwMapValidator validator;
    public final fr.chiasse.bedwars.sheepwars.kit.KitService kits;

    public SwSessions sessions;
    public SwQueues queues;

    public SheepWarsConfig config() {
        return config;
    }

    public SwContext(ChiasseBedWars plugin, SheepWarsConfig config, SheepRegistry registry,
                     SwArenaStore arenas, SheepProjectiles projectiles, SwReplays replays,
                     SwMapGenerator generator, SwMapValidator validator) {
        this.plugin = plugin;
        this.config = config;
        this.registry = registry;
        this.arenas = arenas;
        this.projectiles = projectiles;
        this.replays = replays;
        this.generator = generator;
        this.validator = validator;
        this.kits = new fr.chiasse.bedwars.sheepwars.kit.KitService(plugin);
    }
}

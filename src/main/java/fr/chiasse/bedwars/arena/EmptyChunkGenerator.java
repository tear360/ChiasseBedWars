package fr.chiasse.bedwars.arena;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.generator.ChunkGenerator;

import java.util.Random;

/**
 * Generateur de chunks vide : les mondes d'arene sont entierement construits
 * par le generateur de maps, il ne doit jamais y avoir de terrain vanilla.
 */
public class EmptyChunkGenerator extends ChunkGenerator {

    private final int spawnY;

    public EmptyChunkGenerator(int spawnY) {
        this.spawnY = spawnY;
    }

    @Override
    public Location getFixedSpawnLocation(World world, Random random) {
        return new Location(world, 0.5, spawnY, 0.5);
    }

    @Override
    public boolean shouldGenerateNoise() {
        return false;
    }

    @Override
    public boolean shouldGenerateSurface() {
        return false;
    }

    @Override
    public boolean shouldGenerateCaves() {
        return false;
    }

    @Override
    public boolean shouldGenerateDecorations() {
        return false;
    }

    @Override
    public boolean shouldGenerateMobs() {
        return false;
    }

    @Override
    public boolean shouldGenerateStructures() {
        return false;
    }
}

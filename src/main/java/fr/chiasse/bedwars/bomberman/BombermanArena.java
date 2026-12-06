package fr.chiasse.bedwars.bomberman;

import fr.chiasse.bedwars.ChiasseBedWars;
import fr.chiasse.bedwars.arena.WorldService;
import org.bukkit.Difficulty;
import org.bukkit.GameRule;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.type.Switch;
import org.bukkit.block.data.type.TrapDoor;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Map Bomberman generee dans le monde void bw_bomberman.
 *
 * Repere :
 *   - sol indestructible : bedrock y=64, arene 25x25 de x/z -12 a 12 ;
 *   - grille de cobblestone : y=65, un pilier tous les deux blocs ;
 *   - cellules du lobby : y=79 (sol) et y=80/81 (murs), chute vers y=65.
 */
public final class BombermanArena {

    public static final int MIN = -12;
    public static final int MAX = 12;
    public static final int FLOOR_Y = 64;
    public static final int GRID_Y = 65;
    public static final int LOBBY_Y = 79;
    public static final int CELL_FEET_Y = 80;
    public static final int ARENA_FEET_Y = 65;
    public static final int CEILING_Y = 82;

    private final ChiasseBedWars plugin;
    private final BombermanConfig config;
    private final Random random = new Random();
    private final Map<GridPos, BombermanBonus> bonuses = new HashMap<>();

    private World world;

    public BombermanArena(ChiasseBedWars plugin, BombermanConfig config) {
        this.plugin = plugin;
        this.config = config;
    }

    /** Petite cle immuable pour les caisses bonus. */
    public record GridPos(int x, int y, int z) {
    }

    public boolean build() {
        world = WorldService.of(plugin).createVoidWorld(config.worldName());
        if (world == null) {
            return false;
        }
        world.setDifficulty(Difficulty.NORMAL);
        world.setGameRule(GameRule.DO_MOB_SPAWNING, false);
        world.setGameRule(GameRule.MOB_GRIEFING, false);
        world.setGameRule(GameRule.KEEP_INVENTORY, true);
        world.setGameRule(GameRule.DO_IMMEDIATE_RESPAWN, false);
        world.setGameRule(GameRule.DO_ENTITY_DROPS, false);
        world.setGameRule(GameRule.DO_FIRE_TICK, false);
        world.setGameRule(GameRule.FALL_DAMAGE, false);
        world.setStorm(false);
        world.setThundering(false);
        world.setTime(6000);

        clearVolume();
        buildLobby();
        resetField();
        plugin.getLogger().info("Bomberman: arene construite dans " + world.getName());
        return true;
    }

    private void clearVolume() {
        for (int x = -16; x <= 16; x++) {
            for (int z = -16; z <= 16; z++) {
                for (int y = 60; y <= 86; y++) {
                    world.getBlockAt(x, y, z).setType(Material.AIR, false);
                }
            }
        }
    }

    private void buildLobby() {
        // Plateforme du lobby. Les cages des joueurs sont posees par-dessus.
        for (int x = MIN; x <= MAX; x++) {
            for (int z = MIN; z <= MAX; z++) {
                world.getBlockAt(x, LOBBY_Y, z).setType(Material.SMOOTH_STONE, false);
            }
        }
        for (BombermanTeam team : BombermanTeam.values()) {
            for (BombermanTeam.Cell cell : team.cells()) {
                buildCell(team, cell);
            }
        }
        // Eclairage sous la plateforme, sans boucher les colonnes de chute.
        for (int x = MIN + 2; x <= MAX - 2; x += 4) {
            for (int z = MIN + 2; z <= MAX - 2; z += 4) {
                if (!aboveCell(x, z) && !aboveCell(x + 1, z) && !aboveCell(x - 1, z)
                        && !aboveCell(x, z + 1) && !aboveCell(x, z - 1)) {
                    world.getBlockAt(x, LOBBY_Y - 1, z).setType(Material.SEA_LANTERN, false);
                }
            }
        }
        buildLobbyFurniture();
    }

    private boolean aboveCell(int x, int z) {
        for (BombermanTeam team : BombermanTeam.values()) {
            for (BombermanTeam.Cell cell : team.cells()) {
                if (Math.abs(cell.x() - x) <= 1 && Math.abs(cell.z() - z) <= 1) {
                    return true;
                }
            }
        }
        return false;
    }

    private void buildCell(BombermanTeam team, BombermanTeam.Cell cell) {
        int cx = cell.x();
        int cz = cell.z();
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                Block floor = world.getBlockAt(x, LOBBY_Y, z);
                TrapDoor trapdoor = (TrapDoor) Material.OAK_TRAPDOOR.createBlockData();
                trapdoor.setFacing(BlockFace.NORTH);
                trapdoor.setHalf(org.bukkit.block.data.Bisected.Half.BOTTOM);
                trapdoor.setOpen(false);
                floor.setBlockData(trapdoor, false);
                // Colonne de chute de 3x3 : les joueurs arrivent dans l'arene.
                for (int y = LOBBY_Y - 1; y > ARENA_FEET_Y; y--) {
                    world.getBlockAt(x, y, z).setType(Material.AIR, false);
                }
                // Degage le point d'atterrissage des piliers eventuels.
                world.getBlockAt(x, GRID_Y, z).setType(Material.AIR, false);
                world.getBlockAt(x, GRID_Y + 1, z).setType(Material.AIR, false);
            }
        }
        // Murs de la cellule, deux blocs de haut.
        for (int y = CELL_FEET_Y; y <= CELL_FEET_Y + 1; y++) {
            for (int x = cx - 1; x <= cx + 1; x++) {
                for (int z = cz - 1; z <= cz + 1; z++) {
                    if (x == cx && z == cz) {
                        continue;
                    }
                    world.getBlockAt(x, y, z).setType(team.glass(), false);
                }
            }
        }
        // Marquage de couleur au sol autour de la trappe.
        for (int x = cx - 1; x <= cx + 1; x++) {
            for (int z = cz - 1; z <= cz + 1; z++) {
                if (x == cx && z == cz) {
                    continue;
                }
                world.getBlockAt(x, LOBBY_Y - 1, z).setType(team.concrete(), false);
            }
        }
    }

    private void buildLobbyFurniture() {
        Block chestBlock = world.getBlockAt(0, CELL_FEET_Y, 10);
        chestBlock.setType(Material.CHEST, false);
        if (chestBlock.getState() instanceof Chest chest) {
            chest.getInventory().clear();
            chest.getInventory().addItem(new ItemStack(Material.TNT, 16));
            chest.getInventory().addItem(new ItemStack(Material.LEVER, 4));
            chest.update(true, false);
        }
        BlockData buttonData = Material.STONE_BUTTON.createBlockData();
        if (buttonData instanceof Switch button) {
            button.setFace(Switch.Face.FLOOR);
        }
        world.getBlockAt(0, CELL_FEET_Y, 8).setBlockData(buttonData, false);
    }

    /** Reconstruit uniquement le terrain de jeu, sans toucher au lobby. */
    public void resetField() {
        if (world == null) {
            return;
        }
        bonuses.clear();
        for (int x = MIN; x <= MAX; x++) {
            for (int z = MIN; z <= MAX; z++) {
                world.getBlockAt(x, FLOOR_Y, z).setType(Material.BEDROCK, false);
                world.getBlockAt(x, GRID_Y, z).setType(Material.AIR, false);
                if (x == MIN || x == MAX || z == MIN || z == MAX) {
                    for (int y = GRID_Y; y <= GRID_Y + 2; y++) {
                        world.getBlockAt(x, y, z).setType(Material.BEDROCK, false);
                    }
                }
            }
        }
        // Piliers en damier, avec des caisses bonus.
        for (int x = MIN + 1; x < MAX; x++) {
            for (int z = MIN + 1; z < MAX; z++) {
                if (Math.abs(x) % 2 != 0 || Math.abs(z) % 2 != 0) {
                    continue;
                }
                if (isDropColumn(x, z)) {
                    continue;
                }
                Block block = world.getBlockAt(x, GRID_Y, z);
                if (random.nextDouble() < config.bonusChance()) {
                    block.setType(Material.CHEST, false);
                    bonuses.put(new GridPos(x, GRID_Y, z), BombermanBonus.random(random));
                } else {
                    block.setType(Material.COBBLESTONE, false);
                }
            }
        }
    }

    /** True si la colonne x/z est sous une cellule de depart. */
    public boolean isDropColumn(int x, int z) {
        for (BombermanTeam team : BombermanTeam.values()) {
            for (BombermanTeam.Cell cell : team.cells()) {
                if (Math.abs(cell.x() - x) <= 1 && Math.abs(cell.z() - z) <= 1) {
                    return true;
                }
            }
        }
        return false;
    }

    public void openTrapdoors() {
        setTrapdoors(true);
    }

    public void closeTrapdoors() {
        setTrapdoors(false);
    }

    private void setTrapdoors(boolean open) {
        if (world == null) {
            return;
        }
        for (BombermanTeam team : BombermanTeam.values()) {
            for (BombermanTeam.Cell cell : team.cells()) {
                for (int x = cell.x() - 1; x <= cell.x() + 1; x++) {
                    for (int z = cell.z() - 1; z <= cell.z() + 1; z++) {
                        Block block = world.getBlockAt(x, LOBBY_Y, z);
                        if (block.getBlockData() instanceof TrapDoor trapdoor) {
                            trapdoor.setOpen(open);
                            block.setBlockData(trapdoor, false);
                        }
                    }
                }
            }
        }
    }

    public Location cellSpawn(BombermanTeam team, int index) {
        BombermanTeam.Cell cell = team.cell(index);
        return new Location(world, cell.x() + 0.5, CELL_FEET_Y, cell.z() + 0.5, 0f, 0f);
    }

    public Location arenaSpawn(BombermanTeam team, int index) {
        BombermanTeam.Cell cell = team.cell(index);
        return new Location(world, cell.x() + 0.5, ARENA_FEET_Y, cell.z() + 0.5, 0f, 0f);
    }

    public Location spectatorLocation() {
        return new Location(world, 0.5, 72, 0.5, 0f, 0f);
    }

    public Location center() {
        return new Location(world, 0.5, ARENA_FEET_Y, 0.5);
    }

    public World world() {
        return world;
    }

    public Map<GridPos, BombermanBonus> bonuses() {
        return bonuses;
    }

    public boolean isArena(Location location) {
        if (location == null || !isArenaWorld(location.getWorld())) {
            return false;
        }
        int x = location.getBlockX();
        int z = location.getBlockZ();
        return x >= MIN && x <= MAX && z >= MIN && z <= MAX
                && location.getY() >= FLOOR_Y && location.getY() <= GRID_Y + 2;
    }

    public boolean isArenaWorld(World other) {
        return other != null && world != null && other.getName().equals(world.getName());
    }

    public boolean isArenaBlock(Block block) {
        return block != null && isArenaWorld(block.getWorld())
                && block.getX() >= MIN && block.getX() <= MAX
                && block.getZ() >= MIN && block.getZ() <= MAX
                && block.getY() >= FLOOR_Y && block.getY() <= GRID_Y + 1;
    }

    /** Emplacement valide pour une bombe : au-dessus du sol ou d'un pilier. */
    public Block bombSpot(Block clicked, BlockFace face) {
        if (clicked == null) {
            return null;
        }
        Block candidate = clicked.getRelative(face == null ? BlockFace.UP : face);
        if (isFreeBombSpot(candidate)) {
            return candidate;
        }
        Block above = clicked.getRelative(BlockFace.UP);
        if (isFreeBombSpot(above)) {
            return above;
        }
        return null;
    }

    private boolean isFreeBombSpot(Block block) {
        if (block == null || !isArenaWorld(block.getWorld())) {
            return false;
        }
        int y = block.getY();
        return (y == GRID_Y || y == GRID_Y + 1)
                && block.getType().isAir()
                && block.getX() >= MIN + 1 && block.getX() <= MAX - 1
                && block.getZ() >= MIN + 1 && block.getZ() <= MAX - 1;
    }

    public boolean isStartButton(Block block) {
        return block != null && isArenaWorld(block.getWorld())
                && block.getX() == 0 && block.getY() == CELL_FEET_Y && block.getZ() == 8;
    }

    public boolean isBonusChest(Block block) {
        return block != null && block.getType() == Material.CHEST
                && bonuses.containsKey(new GridPos(block.getX(), block.getY(), block.getZ()));
    }

    /**
     * Casse les blocs destructibles autour d'un point d'explosion.
     * @return les bonus liberes par les caisses detruites
     */
    public List<BombermanBonus> destroyAround(Location center, int radius) {
        List<BombermanBonus> found = new ArrayList<>();
        if (world == null || center == null || !isArenaWorld(center.getWorld())) {
            return found;
        }
        int cx = center.getBlockX();
        int cy = center.getBlockY();
        int cz = center.getBlockZ();
        for (int x = cx - radius; x <= cx + radius; x++) {
            for (int y = cy - radius; y <= cy + radius; y++) {
                for (int z = cz - radius; z <= cz + radius; z++) {
                    int dx = x - cx;
                    int dy = y - cy;
                    int dz = z - cz;
                    if (dx * dx + dy * dy + dz * dz > radius * radius) {
                        continue;
                    }
                    Block block = world.getBlockAt(x, y, z);
                    if (block.getType() == Material.BEDROCK) {
                        continue;
                    }
                    if (block.getType() == Material.COBBLESTONE) {
                        block.setType(Material.AIR, false);
                        continue;
                    }
                    if (block.getType() == Material.CHEST) {
                        BombermanBonus bonus = bonuses.remove(new GridPos(x, y, z));
                        block.setType(Material.AIR, false);
                        if (bonus != null) {
                            found.add(bonus);
                        }
                    }
                }
            }
        }
        return found;
    }

    public Location randomSafeSpot() {
        for (int attempt = 0; attempt < 80; attempt++) {
            int x = MIN + 1 + random.nextInt(MAX - MIN - 1);
            int z = MIN + 1 + random.nextInt(MAX - MIN - 1);
            if (world.getBlockAt(x, GRID_Y, z).getType().isAir()
                    && world.getBlockAt(x, GRID_Y + 1, z).getType().isAir()) {
                return new Location(world, x + 0.5, ARENA_FEET_Y, z + 0.5);
            }
        }
        return center();
    }

    public void removeDisplays() {
        if (world == null) {
            return;
        }
        for (org.bukkit.entity.Entity entity : new ArrayList<>(world.getEntities())) {
            if (entity instanceof org.bukkit.entity.BlockDisplay display
                    && display.getPersistentDataContainer().has(BombermanKeys.BOMB,
                    org.bukkit.persistence.PersistentDataType.BYTE)) {
                display.remove();
            }
        }
    }
}

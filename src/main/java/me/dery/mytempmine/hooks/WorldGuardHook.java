package me.dery.mytempmine.hooks;

import com.sk89q.worldedit.bukkit.BukkitAdapter;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldguard.WorldGuard;
import com.sk89q.worldguard.bukkit.WorldGuardPlugin;
import com.sk89q.worldguard.protection.ApplicableRegionSet;
import com.sk89q.worldguard.protection.flags.Flags;
import com.sk89q.worldguard.protection.managers.RegionManager;
import com.sk89q.worldguard.protection.regions.ProtectedCuboidRegion;
import com.sk89q.worldguard.protection.regions.ProtectedRegion;
import com.sk89q.worldguard.protection.regions.RegionContainer;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

public class WorldGuardHook {

    private final RegionContainer container;

    public WorldGuardHook() {
        this.container = WorldGuard.getInstance().getPlatform().getRegionContainer();
    }

    /**
     * Verifica se é seguro criar uma mina nesta área.
     */
    public boolean canCreateDirectionalMine(Player player, Location start, int size, BlockFace direction) {
        int x = start.getBlockX();
        int y = start.getBlockY();
        int z = start.getBlockZ();

        int minX, maxX, minZ, maxZ;
        int minY = y;
        int maxY = y + size - 1;
        int half = size / 2;

        switch (direction) {
            case NORTH:
                minZ = z - size + 1;
                maxZ = z;
                minX = x - half;
                maxX = x + half;
                break;
            case SOUTH:
                minZ = z;
                maxZ = z + size - 1;
                minX = x - half;
                maxX = x + half;
                break;
            case WEST:
                minX = x - size + 1;
                maxX = x;
                minZ = z - half;
                maxZ = z + half;
                break;
            case EAST:
                minX = x;
                maxX = x + size - 1;
                minZ = z - half;
                maxZ = z + half;
                break;
            default:
                return false;
        }

        BlockVector3 min = BlockVector3.at(minX, minY, minZ);
        BlockVector3 max = BlockVector3.at(maxX, maxY, maxZ);

        ProtectedRegion mineShape = new ProtectedCuboidRegion("temp_check_region", min, max);

        RegionManager regions = container.get(BukkitAdapter.adapt(start.getWorld()));
        if (regions == null) return true;

        ApplicableRegionSet set = regions.getApplicableRegions(mineShape);

        if (set.size() == 0) {
            return regions.getApplicableRegions(min).testState(WorldGuardPlugin.inst().wrapPlayer(player), Flags.BUILD);
        }

        return set.testState(WorldGuardPlugin.inst().wrapPlayer(player), Flags.BUILD);
    }
}
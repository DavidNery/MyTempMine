package me.dery.mytempmine.models;

import org.bukkit.Location;
import org.bukkit.block.BlockFace;

import java.util.Map;
import java.util.UUID;

public class Mine {
    private final UUID ownerId;
    private final String typeId;
    private final int size;
    private final Location center;
    private final long expirationTime;
    private final Map<Location, String> originalBlocks;

    private final BlockFace direction;

    private final int minX, maxX, minY, maxY, minZ, maxZ;
    private final String worldName;

    /**
     * @param durationOrTimestamp Se isLoad=true, é timestamp absoluto. Se false, é duração em ms.
     */
    public Mine(UUID ownerId, String typeId, BlockFace direction, int size, Location center, long durationOrTimestamp, Map<Location, String> originalBlocks, boolean isLoad) {
        this.ownerId = ownerId;
        this.typeId = typeId;
        this.direction = direction;
        this.size = size;
        this.center = center;
        this.originalBlocks = originalBlocks;

        if (isLoad) {
            this.expirationTime = durationOrTimestamp;
        } else {
            this.expirationTime = System.currentTimeMillis() + durationOrTimestamp;
        }

        this.worldName = center.getWorld().getName();

        // --- PRÉ-CÁLCULO DO BOUNDING BOX (O(1) Runtime Check) ---
        // A mesma matemática usada na geração, agora persistida para validação rápida.
        int startX = center.getBlockX();
        int startY = center.getBlockY();
        int startZ = center.getBlockZ();
        int halfSize = size / 2;

        this.minY = startY;
        this.maxY = startY + size; // ou size - 1, dependendo se quer incluir a borda superior exata

        switch (direction) {
            case NORTH: // -Z
                this.minZ = startZ - size + 1;
                this.maxZ = startZ;
                this.minX = startX - halfSize;
                this.maxX = startX + halfSize;
                break;
            case SOUTH: // +Z
                this.minZ = startZ;
                this.maxZ = startZ + size - 1;
                this.minX = startX - halfSize;
                this.maxX = startX + halfSize;
                break;
            case WEST: // -X
                this.minX = startX - size + 1;
                this.maxX = startX;
                this.minZ = startZ - halfSize;
                this.maxZ = startZ + halfSize;
                break;
            case EAST: // +X
                this.minX = startX;
                this.maxX = startX + size - 1;
                this.minZ = startZ - halfSize;
                this.maxZ = startZ + halfSize;
                break;
            default: // Fallback
                this.minX = startX;
                this.maxX = startX;
                this.minZ = startZ;
                this.maxZ = startZ;
        }
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getTypeId() {
        return typeId;
    }

    public BlockFace getDirection() {
        return direction;
    }

    public int getSize() {
        return size;
    }

    public Location getCenter() {
        return center;
    }

    public long getExpirationTimestamp() {
        return expirationTime;
    }

    public Map<Location, String> getOriginalBlocks() {
        return originalBlocks;
    }

    public int getMinX() {
        return minX;
    }

    public int getMaxX() {
        return maxX;
    }

    public int getMinY() {
        return minY;
    }

    public int getMaxY() {
        return maxY;
    }

    public int getMinZ() {
        return minZ;
    }

    public int getMaxZ() {
        return maxZ;
    }

    public boolean isInside(Location loc) {
        if (!loc.getWorld().getName().equals(worldName)) return false;

        int x = loc.getBlockX();
        int y = loc.getBlockY();
        int z = loc.getBlockZ();

        return x >= minX && x <= maxX &&
                y >= minY && y <= maxY &&
                z >= minZ && z <= maxZ;
    }
}
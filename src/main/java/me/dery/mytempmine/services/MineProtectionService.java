package me.dery.mytempmine.services;

import me.dery.mytempmine.models.Mine;
import org.bukkit.Location;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MineProtectionService {

    // World -> (ChunkKey -> Set<UUID>)
    private final Map<String, Map<Long, Set<UUID>>> worldChunkIndex = new ConcurrentHashMap<>();

    /**
     * Registra uma mina no índice espacial.
     */
    public void register(Mine mine) {
        String worldName = mine.getCenter().getWorld().getName();

        // Calcula o intervalo de Chunks que a mina ocupa (Bounding Box de Chunks)
        // Isso cobre casos onde a mina cruza fronteiras de chunks
        int minChunkX = mine.getMinX() >> 4;
        int maxChunkX = mine.getMaxX() >> 4;
        int minChunkZ = mine.getMinZ() >> 4;
        int maxChunkZ = mine.getMaxZ() >> 4;

        Map<Long, Set<UUID>> chunkMap = worldChunkIndex.computeIfAbsent(worldName, k -> new ConcurrentHashMap<>());

        for (int x = minChunkX; x <= maxChunkX; x++) {
            for (int z = minChunkZ; z <= maxChunkZ; z++) {
                long chunkKey = getChunkKey(x, z);
                chunkMap.computeIfAbsent(chunkKey, k -> Collections.synchronizedSet(new HashSet<>()))
                        .add(mine.getOwnerId());
            }
        }
    }

    /**
     * Remove uma mina do índice.
     */
    public void unregister(Mine mine) {
        String worldName = mine.getCenter().getWorld().getName();
        Map<Long, Set<UUID>> chunkMap = worldChunkIndex.get(worldName);
        if (chunkMap == null) return;

        int minChunkX = mine.getMinX() >> 4;
        int maxChunkX = mine.getMaxX() >> 4;
        int minChunkZ = mine.getMinZ() >> 4;
        int maxChunkZ = mine.getMaxZ() >> 4;

        for (int x = minChunkX; x <= maxChunkX; x++) {
            for (int z = minChunkZ; z <= maxChunkZ; z++) {
                long chunkKey = getChunkKey(x, z);
                Set<UUID> minesInChunk = chunkMap.get(chunkKey);

                if (minesInChunk != null) {
                    minesInChunk.remove(mine.getOwnerId());
                    // Limpeza de memória se o set ficar vazio
                    if (minesInChunk.isEmpty()) {
                        chunkMap.remove(chunkKey);
                    }
                }
            }
        }
    }

    /**
     * Retorna os IDs das minas que "tocam" o chunk desta localização.
     */
    public Set<UUID> getPotentialMines(Location loc) {
        Map<Long, Set<UUID>> chunkMap = worldChunkIndex.get(loc.getWorld().getName());
        if (chunkMap == null) return Collections.emptySet();

        long key = getChunkKey(loc.getBlockX() >> 4, loc.getBlockZ() >> 4);
        return chunkMap.getOrDefault(key, Collections.emptySet());
    }

    // Bit shifting para criar uma chave única de long a partir de X e Z
    private long getChunkKey(int x, int z) {
        return (long) x << 32 | z & 0xFFFFFFFFL;
    }
}
package me.dery.mytempmine.managers;

import me.dery.mytempmine.MyTempMine;
import me.dery.mytempmine.handlers.AsyncConcurrencyHandler;
import me.dery.mytempmine.handlers.MinePersistenceHandler;
import me.dery.mytempmine.models.Mine;
import me.dery.mytempmine.models.MineType;
import me.dery.mytempmine.renderers.BlockBatchRenderer;
import me.dery.mytempmine.services.MineEffectService;
import me.dery.mytempmine.services.MineProtectionService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;

import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

public class MineManager {

    private final MyTempMine instance;
    private final AsyncConcurrencyHandler concurrencyHandler;
    private final MinePersistenceHandler persistenceHandler;
    private final BlockBatchRenderer batchRenderer;
    private final MineEffectService effectService;
    private final MineProtectionService mineProtectionService;

    private final Map<UUID, Mine> mines = new ConcurrentHashMap<>();

    public MineManager(MyTempMine instance) {
        this.instance = instance;
        this.concurrencyHandler = instance.getConcurrencyHandler();
        this.persistenceHandler = instance.getPersistenceHandler();

        this.batchRenderer = new BlockBatchRenderer(instance);
        this.effectService = new MineEffectService(instance);
        this.mineProtectionService = instance.getMineProtectionService();

        startExpirationTask();
    }

    public Mine getMine(UUID player) {
        return mines.get(player);
    }

    public void loadState() {
        Map<UUID, Mine> loaded = persistenceHandler.loadAllMines();

        long now = System.currentTimeMillis();

        for (Mine mine : loaded.values()) {
            if (now > mine.getExpirationTimestamp()) {
                instance.getLogger().info("Mina de " + mine.getOwnerId() + " expirou offline. Revertendo...");
                revertMineVisualsOnly(mine);
                persistenceHandler.deleteFileAsync(mine.getOwnerId());
            } else {
                mines.put(mine.getOwnerId(), mine);
                mineProtectionService.register(mine);
            }
        }
        instance.getLogger().info(mines.size() + " minas ativas carregadas.");
    }

    private void revertMineVisualsOnly(Mine mine) {
        batchRenderer.renderRestoration(mine.getOriginalBlocks(), null);
    }

    public void createMine(UUID playerId, MineType mineType, Location center, int size, int durationSecs, BlockFace direction) {
        if (mines.containsKey(playerId)) return;

        final Location centerLoc = center.clone();
        final String worldName = centerLoc.getWorld().getName();

        CompletableFuture.supplyAsync(() -> {
                    Map<Location, Material> calculatedBlocks = new HashMap<>();

                    int startX = centerLoc.getBlockX();
                    int startY = centerLoc.getBlockY();
                    int startZ = centerLoc.getBlockZ();

                    int minX, maxX, minZ, maxZ;

                    int minY = startY;
                    int maxY = startY + size - 1;

                    int halfSize = size / 2;

                    switch (direction) {
                        case NORTH: // -Z
                            minZ = startZ - size + 1;
                            maxZ = startZ;
                            minX = startX - halfSize;
                            maxX = startX + halfSize;
                            break;
                        case SOUTH: // +Z
                            minZ = startZ;
                            maxZ = startZ + size - 1;
                            minX = startX - halfSize;
                            maxX = startX + halfSize;
                            break;
                        case WEST: // -X
                            minX = startX - size + 1;
                            maxX = startX;
                            minZ = startZ - halfSize;
                            maxZ = startZ + halfSize;
                            break;
                        case EAST: // +X
                            minX = startX;
                            maxX = startX + size - 1;
                            minZ = startZ - halfSize;
                            maxZ = startZ + halfSize;
                            break;
                        default:
                            minX = startX;
                            maxX = startX + size;
                            minZ = startZ;
                            maxZ = startZ + size;
                            break;
                    }

                    for (int y = minY; y <= maxY; y++) {
                        for (int x = minX; x <= maxX; x++) {
                            for (int z = minZ; z <= maxZ; z++) {
                                Location loc = new Location(Bukkit.getWorld(worldName), x, y, z);
                                calculatedBlocks.put(loc, mineType.pickRandomBlock());
                            }
                        }
                    }
                    return calculatedBlocks;
                }, concurrencyHandler.getExecutor())
                .thenCompose(blockMap -> {
                    CompletableFuture<Mine> futureMine = new CompletableFuture<>();

                    Bukkit.getScheduler().runTask(instance, () -> {
                        Map<Location, String> snapshot = new HashMap<>();
                        Queue<Map.Entry<Location, Material>> renderQueue = new LinkedList<>();

                        for (Map.Entry<Location, Material> entry : blockMap.entrySet()) {
                            Location loc = entry.getKey();

                            if (loc.getWorld().isChunkLoaded(loc.getBlockX() >> 4, loc.getBlockZ() >> 4)) {
                                if (loc.getBlock().getType() != Material.BEDROCK) {
                                    snapshot.put(loc, loc.getBlock().getBlockData().getAsString());
                                    renderQueue.add(entry);
                                }
                            }
                        }

                        Mine newMine = new Mine(
                                playerId,
                                mineType.getId(),
                                direction,
                                size,
                                center,
                                durationSecs * 1000L,
                                snapshot,
                                false
                        );

                        batchRenderer.renderCreationVaried(renderQueue, () -> {
                            centerLoc.getWorld().playSound(centerLoc, org.bukkit.Sound.ENTITY_GENERIC_EXPLODE, 1f, 1f);
                            effectService.playCuboidCreationEffect(centerLoc, size, direction);
                        });

                        futureMine.complete(newMine);
                    });
                    return futureMine;
                })
                .thenComposeAsync(mine -> {
                    mines.put(playerId, mine);
                    mineProtectionService.register(mine);
                    return persistenceHandler.saveMineAsync(mine);
                }, concurrencyHandler.getExecutor())
                .exceptionally(ex -> {
                    instance.getLogger().severe("Erro ao criar mina: " + ex.getMessage());
                    ex.printStackTrace();
                    return null;
                });
    }

    public void revertMine(UUID playerId) {
        Mine mine = mines.remove(playerId);
        if (mine == null) return;

        mineProtectionService.unregister(mine);
        CompletableFuture.runAsync(() -> persistenceHandler.deleteFileAsync(playerId), concurrencyHandler.getExecutor());

        Bukkit.getScheduler().runTask(instance, () -> {
            effectService.playExpirationEffect(mine.getCenter(), mine.getSize(), mine.getDirection());
            batchRenderer.renderRestoration(mine.getOriginalBlocks(), () -> {
                Player p = Bukkit.getPlayer(playerId);
                if (p != null) p.sendMessage("§eSua mina expirou.");
            });
        });
    }

    private void startExpirationTask() {
        Bukkit.getScheduler().runTaskTimerAsynchronously(instance, () -> {
            long now = System.currentTimeMillis();
            for (Mine mine : mines.values()) {
                if (now > mine.getExpirationTimestamp()) {
                    Bukkit.getScheduler().runTask(instance, () -> revertMine(mine.getOwnerId()));
                }
            }
        }, 20L, 20L);
    }
}
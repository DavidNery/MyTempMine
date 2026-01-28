package me.dery.mytempmine.renderers;

import me.dery.mytempmine.MyTempMine;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;

public class BlockBatchRenderer {

    private final MyTempMine instance;
    private final int BLOCKS_PER_TICK = 800;

    public BlockBatchRenderer(MyTempMine instance) {
        this.instance = instance;
    }

    public void renderCreationVaried(Queue<Map.Entry<Location, Material>> queue, Runnable onComplete) {
        new BukkitRunnable() {
            @Override
            public void run() {
                long start = System.nanoTime();

                while (!queue.isEmpty() && (System.nanoTime() - start) < 2000000) {
                    int processed = 0;
                    while (processed < BLOCKS_PER_TICK && !queue.isEmpty()) {
                        Map.Entry<Location, Material> entry = queue.poll();
                        if (entry != null) {
                            entry.getKey().getBlock().setType(entry.getValue());
                        }
                        processed++;
                    }
                }

                if (queue.isEmpty()) {
                    if (onComplete != null) onComplete.run();
                    this.cancel();
                }
            }
        }.runTaskTimer(instance, 1L, 1L);
    }

    public void renderRestoration(Map<Location, String> originalBlocks, Runnable onComplete) {
        Queue<Map.Entry<Location, String>> queue = new LinkedList<>(originalBlocks.entrySet());

        new BukkitRunnable() {
            @Override
            public void run() {
                int processed = 0;
                while (processed < BLOCKS_PER_TICK && !queue.isEmpty()) {
                    Map.Entry<Location, String> entry = queue.poll();
                    if (entry != null) {
                        Block block = entry.getKey().getBlock();
                        BlockData data = instance.getServer().createBlockData(entry.getValue());
                        block.setBlockData(data);
                    }
                    processed++;
                }

                if (queue.isEmpty()) {
                    if (onComplete != null) onComplete.run();
                    this.cancel();
                }
            }
        }.runTaskTimer(instance, 1L, 1L);
    }
}
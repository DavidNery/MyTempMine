package me.dery.mytempmine.services;

import me.dery.mytempmine.MyTempMine;
import me.dery.mytempmine.handlers.AsyncConcurrencyHandler;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.BlockFace;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CompletableFuture;

public class MineEffectService {

    private final MyTempMine instance;
    private final AsyncConcurrencyHandler concurrencyHandler;

    public MineEffectService(MyTempMine instance) {
        this.instance = instance;
        this.concurrencyHandler = instance.getConcurrencyHandler();
    }

    public void playCuboidCreationEffect(Location start, int size, BlockFace direction) {
        World world = start.getWorld();
        if (world == null) return;

        calculateCuboidEdgesAsync(start, size, direction).thenAccept(points -> {
            Bukkit.getScheduler().runTask(instance, () -> {
                runEdgeAnimation(world, points, Particle.VILLAGER_HAPPY);
            });
        });
    }

    public void playExpirationEffect(Location start, int size, BlockFace direction) {
        World world = start.getWorld();
        if (world == null) return;

        calculateCuboidEdgesAsync(start, size, direction).thenAccept(points -> {
            Bukkit.getScheduler().runTask(instance, () -> {
                runCollapseAnimation(world, points, Particle.SMOKE_LARGE);
            });
        });
    }

    private CompletableFuture<List<Location>> calculateCuboidEdgesAsync(Location start, int size, BlockFace direction) {
        return CompletableFuture.supplyAsync(() -> {
            List<Location> points = new ArrayList<>();
            double step = 0.5;

            int startX = start.getBlockX();
            int startY = start.getBlockY();
            int startZ = start.getBlockZ();

            int minX = 0, maxX = 0, minZ = 0, maxZ = 0;
            int minY = startY;
            int maxY = startY + size;
            int halfSize = size / 2;

            switch (direction) {
                case NORTH: // -Z
                    minZ = startZ - size + 1;
                    maxZ = startZ + 1;
                    minX = startX - halfSize;
                    maxX = startX + halfSize + 1;
                    break;
                case SOUTH: // +Z
                    minZ = startZ;
                    maxZ = startZ + size;
                    minX = startX - halfSize;
                    maxX = startX + halfSize + 1;
                    break;
                case WEST: // -X
                    minX = startX - size + 1;
                    maxX = startX + 1;
                    minZ = startZ - halfSize;
                    maxZ = startZ + halfSize + 1;
                    break;
                case EAST: // +X
                    minX = startX;
                    maxX = startX + size;
                    minZ = startZ - halfSize;
                    maxZ = startZ + halfSize + 1;
                    break;
            }

            // Gera os 4 pilares
            addLine(points, minX, minZ, minY, maxY, step, true);
            addLine(points, maxX, minZ, minY, maxY, step, true);
            addLine(points, minX, maxZ, minY, maxY, step, true);
            addLine(points, maxX, maxZ, minY, maxY, step, true);

            addLine(points, minX, minZ, maxX, minZ, maxY, step, false); // Frente
            addLine(points, maxX, minZ, maxX, maxZ, maxY, step, false); // Direita
            addLine(points, maxX, maxZ, minX, maxZ, maxY, step, false); // Fundo
            addLine(points, minX, maxZ, minX, minZ, maxY, step, false); // Esquerda

            return points;
        }, concurrencyHandler.getExecutor());
    }

    private void addLine(List<Location> points, double x1, double z1, double y1, double y2, double step, boolean isVertical) {
        if (isVertical) {
            for (double y = y1; y <= y2; y += step) {
                points.add(new Location(null, x1, y, z1));
            }
        }
    }

    private void addLine(List<Location> points, double x1, double z1, double x2, double z2, double y, double step, boolean ignored) {
        double dist = Math.sqrt(Math.pow(x2 - x1, 2) + Math.pow(z2 - z1, 2));
        for (double d = 0; d <= dist; d += step) {
            double progress = d / dist;
            double x = x1 + (x2 - x1) * progress;
            double z = z1 + (z2 - z1) * progress;
            points.add(new Location(null, x, y, z));
        }
    }

    private void runEdgeAnimation(World world, List<Location> points, Particle particle) {
        points.sort(Comparator.comparingDouble(Location::getY));

        new BukkitRunnable() {
            int index = 0;
            final int PARTICLES_PER_TICK = 40;

            @Override
            public void run() {
                if (world == null || index >= points.size()) {
                    this.cancel();
                    return;
                }

                int end = Math.min(index + PARTICLES_PER_TICK, points.size());
                for (int i = index; i < end; i++) {
                    Location loc = points.get(i);
                    world.spawnParticle(particle, loc.getX(), loc.getY(), loc.getZ(), 1, 0, 0, 0, 0);
                }
                index = end;
            }
        }.runTaskTimer(instance, 0L, 1L);
    }

    private void runCollapseAnimation(World world, List<Location> points, Particle particle) {
        Collections.shuffle(points);

        new BukkitRunnable() {
            int index = 0;
            final int PARTICLES_PER_TICK = 60;

            @Override
            public void run() {
                if (world == null || index >= points.size()) {
                    this.cancel();
                    return;
                }

                int end = Math.min(index + PARTICLES_PER_TICK, points.size());
                for (int i = index; i < end; i++) {
                    Location loc = points.get(i);

                    world.spawnParticle(
                            particle,
                            loc.getX(), loc.getY(), loc.getZ(),
                            1,
                            0.1, 0.1, 0.1,
                            0.02
                    );
                }
                index = end;
            }
        }.runTaskTimer(instance, 0L, 1L);
    }
}
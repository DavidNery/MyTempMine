package me.dery.mytempmine.handlers;

import me.dery.mytempmine.MyTempMine;
import me.dery.mytempmine.models.Mine;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.BlockFace;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.*;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;

public class MinePersistenceHandler {

    private final MyTempMine instance;
    private final Path storageDir;
    private static final String EXTENSION = ".mine";
    private static final String SEPARATOR = "\\|";

    public MinePersistenceHandler(MyTempMine instance) {
        this.instance = instance;
        this.storageDir = Paths.get(instance.getDataFolder().getAbsolutePath(), "mines");
        try {
            if (!Files.exists(storageDir)) Files.createDirectories(storageDir);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public CompletableFuture<Void> saveMineAsync(Mine mine) {
        return CompletableFuture.runAsync(() -> {
            String fileName = mine.getOwnerId().toString() + EXTENSION;
            Path finalPath = storageDir.resolve(fileName);
            Path tempPath = storageDir.resolve(fileName + ".tmp");

            Location center = mine.getCenter();
            int centerX = center.getBlockX();
            int centerY = center.getBlockY();
            int centerZ = center.getBlockZ();

            try (BufferedWriter writer = Files.newBufferedWriter(tempPath, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING)) {
                writer.write("OWNER:" + mine.getOwnerId().toString());
                writer.newLine();
                writer.write("TYPE:" + mine.getTypeId());
                writer.newLine();
                writer.write("SIZE:" + mine.getSize());
                writer.newLine();
                writer.write("DIRECTION:" + mine.getDirection().name());
                writer.newLine();
                writer.write("EXPIRY:" + mine.getExpirationTimestamp());
                writer.newLine();
                writer.write("WORLD:" + center.getWorld().getName());
                writer.newLine();
                writer.write("CENTER:" + centerX + "," + centerY + "," + centerZ);
                writer.newLine();

                for (Map.Entry<Location, String> entry : mine.getOriginalBlocks().entrySet()) {
                    Location loc = entry.getKey();
                    int dx = loc.getBlockX() - centerX;
                    int dy = loc.getBlockY() - centerY;
                    int dz = loc.getBlockZ() - centerZ;

                    writer.write(dx + "," + dy + "," + dz + "|" + entry.getValue());
                    writer.newLine();
                }

                writer.flush();
                Files.move(tempPath, finalPath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);

            } catch (IOException e) {
                instance.getLogger().log(Level.SEVERE, "Erro ao salvar mina " + mine.getOwnerId(), e);
            }
        });
    }

    private Mine loadSingleMine(Path path) throws IOException {
        try (BufferedReader reader = Files.newBufferedReader(path)) {
            String ownerIdStr = reader.readLine().split(":")[1];
            String typeId = reader.readLine().split(":")[1];
            int size = Integer.parseInt(reader.readLine().split(":")[1]);
            String dirName = reader.readLine().split(":")[1];
            BlockFace direction = BlockFace.valueOf(dirName);
            long expiryTime = Long.parseLong(reader.readLine().split(":")[1]);

            String worldName = reader.readLine().split(":")[1];
            World world = Bukkit.getWorld(worldName);
            if (world == null) return null;

            String[] centerCoords = reader.readLine().split(":")[1].split(",");
            int centerX = Integer.parseInt(centerCoords[0]);
            int centerY = Integer.parseInt(centerCoords[1]);
            int centerZ = Integer.parseInt(centerCoords[2]);

            Location centerLocation = new Location(world, centerX, centerY, centerZ);

            Map<Location, String> blocks = new HashMap<>();
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isEmpty()) continue;
                String[] parts = line.split(SEPARATOR, 2);
                if (parts.length < 2) continue;

                String[] coords = parts[0].split(",");
                int dx = Integer.parseInt(coords[0]);
                int dy = Integer.parseInt(coords[1]);
                int dz = Integer.parseInt(coords[2]);

                Location loc = new Location(world, centerX + dx, centerY + dy, centerZ + dz);
                blocks.put(loc, parts[1]);
            }

            return new Mine(
                    UUID.fromString(ownerIdStr),
                    typeId,
                    direction,
                    size,
                    centerLocation,
                    expiryTime,
                    blocks,
                    true
            );
        }
    }

    public Map<UUID, Mine> loadAllMines() {
        Map<UUID, Mine> loadedMines = new HashMap<>();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(storageDir, "*" + EXTENSION)) {
            for (Path entry : stream) {
                try {
                    Mine mine = loadSingleMine(entry);
                    if (mine != null) loadedMines.put(mine.getOwnerId(), mine);
                    else Files.deleteIfExists(entry);
                } catch (Exception e) {
                    instance.getLogger().warning("Erro ao carregar mina: " + entry.getFileName());
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return loadedMines;
    }

    public void deleteFileAsync(UUID ownerId) {
        CompletableFuture.runAsync(() -> {
            try {
                Files.deleteIfExists(storageDir.resolve(ownerId.toString() + EXTENSION));
            } catch (IOException e) {
                e.printStackTrace();
            }
        });
    }
}
package me.dery.mytempmine.models;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.NavigableMap;
import java.util.TreeMap;
import java.util.concurrent.ThreadLocalRandom;

public class MineType {

    private final String id;
    private final NavigableMap<Double, Material> weightedBlocks = new TreeMap<>();
    private final double totalWeight;

    public MineType(String id, ConfigurationSection section) {
        this.id = id;

        ConfigurationSection blocksSection = section.getConfigurationSection("blocks");
        double currentWeight = 0;

        if (blocksSection != null) {
            for (String matName : blocksSection.getKeys(false)) {
                Material mat = Material.getMaterial(matName);
                if (mat == null) continue;

                double weight = blocksSection.getDouble(matName);
                if (weight <= 0) continue;

                currentWeight += weight;
                weightedBlocks.put(currentWeight, mat);
            }
        }

        if (weightedBlocks.isEmpty()) {
            weightedBlocks.put(100.0, Material.STONE);
            currentWeight = 100.0;
        }

        this.totalWeight = currentWeight;
    }

    public Material pickRandomBlock() {
        double value = ThreadLocalRandom.current().nextDouble() * totalWeight;
        return weightedBlocks.higherEntry(value).getValue();
    }

    public String getId() {
        return id;
    }
}
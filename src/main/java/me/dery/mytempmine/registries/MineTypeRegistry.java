package me.dery.mytempmine.registries;

import me.dery.mytempmine.MyTempMine;
import me.dery.mytempmine.models.MineType;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public class MineTypeRegistry {

    private final MyTempMine instance;
    private final Map<String, MineType> types = new HashMap<>();

    public MineTypeRegistry(MyTempMine instance) {
        this.instance = instance;
    }

    public void reload() {
        types.clear();
        FileConfiguration config = instance.getConfig();
        if (config.isConfigurationSection("mines")) {
            for (String key : config.getConfigurationSection("mines").getKeys(false)) {
                types.put(key, new MineType(key, config.getConfigurationSection("mines." + key)));
            }
        }
        instance.getLogger().info("Carregados " + types.size() + " tipos de minas.");
    }

    public Set<String> getAllTypeIds() {
        return types.keySet();
    }

    public MineType getType(String id) {
        return types.get(id);
    }
}
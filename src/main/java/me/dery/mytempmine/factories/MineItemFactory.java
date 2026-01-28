package me.dery.mytempmine.factories;

import me.dery.mytempmine.MyTempMine;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MineItemFactory {

    private final NamespacedKey keyType;
    private final NamespacedKey keyRadius;
    private final NamespacedKey keyDuration;

    public MineItemFactory(MyTempMine instance) {
        this.keyType = new NamespacedKey(instance, "mine_type");
        this.keyRadius = new NamespacedKey(instance, "mine_radius");
        this.keyDuration = new NamespacedKey(instance, "mine_duration");
    }

    public ItemStack createMineItem(String typeId, int radius, int duration, int amount) {
        ItemStack item = new ItemStack(Material.PRISMARINE_SHARD, amount);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName("§a§lMina Portátil: §f" + typeId);

            PersistentDataContainer pdc = meta.getPersistentDataContainer();
            pdc.set(keyType, PersistentDataType.STRING, typeId);
            pdc.set(keyRadius, PersistentDataType.INTEGER, radius);
            pdc.set(keyDuration, PersistentDataType.INTEGER, duration);

            List<String> lore = new ArrayList<>();
            lore.add("§7Tipo: §f" + typeId);
            lore.add("§7Raio: §f" + radius + " blocos");
            lore.add("§7Duração: §f" + duration + "s");
            lore.add("");
            lore.add("§eClique direito no chão para ativar!");
            meta.setLore(lore);

            item.setItemMeta(meta);
        }
        return item;
    }

    public Optional<String> getMineType(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return Optional.empty();
        return Optional.ofNullable(item.getItemMeta().getPersistentDataContainer().get(keyType, PersistentDataType.STRING));
    }

    public Optional<Integer> getRadius(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return Optional.empty();
        return Optional.ofNullable(item.getItemMeta().getPersistentDataContainer().get(keyRadius, PersistentDataType.INTEGER));
    }

    public Optional<Integer> getDuration(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return Optional.empty();
        return Optional.ofNullable(item.getItemMeta().getPersistentDataContainer().get(keyDuration, PersistentDataType.INTEGER));
    }
}
package me.dery.mytempmine.listeners;

import me.dery.mytempmine.MyTempMine;
import me.dery.mytempmine.factories.MineItemFactory;
import me.dery.mytempmine.hooks.WorldGuardHook;
import me.dery.mytempmine.managers.CooldownManager;
import me.dery.mytempmine.managers.MineManager;
import me.dery.mytempmine.models.Mine;
import me.dery.mytempmine.models.MineType;
import me.dery.mytempmine.registries.MineTypeRegistry;
import me.dery.mytempmine.services.MineProtectionService;
import me.dery.mytempmine.utils.DirectionUtil;
import org.bukkit.Location;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class MineListener implements Listener {

    private final MyTempMine instance;

    private final MineManager mineManager;
    private final CooldownManager cooldownManager;
    private final MineTypeRegistry typeRegistry;
    private final MineItemFactory itemFactory;
    private final WorldGuardHook wgHook;

    private final MineProtectionService mineProtectionService;

    public MineListener(MyTempMine instance) {
        this.instance = instance;
        this.mineManager = instance.getMineManager();
        this.cooldownManager = instance.getCooldownManager();
        this.itemFactory = instance.getItemFactory();
        this.typeRegistry = instance.getTypeRegistry();
        this.wgHook = new WorldGuardHook();

        this.mineProtectionService = instance.getMineProtectionService();
    }

    @EventHandler
    public void onActivate(PlayerInteractEvent event) {
        if (!event.hasItem() || event.getClickedBlock() == null) return;
        ItemStack item = event.getItem();

        Optional<String> mineType = itemFactory.getMineType(item);
        if (mineType.isEmpty()) return;

        String typeId = mineType.get();
        MineType type = typeRegistry.getType(typeId);
        if (type == null) {
            event.getPlayer().sendMessage("§cEsta mina não existe mais no servidor");
            return;
        }

        if (cooldownManager.isOnCooldown(event.getPlayer().getUniqueId())) {
            double left = cooldownManager.getRemainingSeconds(event.getPlayer().getUniqueId());
            event.getPlayer().sendMessage(String.format("§cAguarde %.1fs para usar outra mina.", left));
            event.setCancelled(true);
            return;
        }

        int size = itemFactory.getRadius(item).orElse(10);
        int duration = itemFactory.getDuration(item).orElse(60);

        BlockFace direction = DirectionUtil.getCardinalDirection(event.getPlayer());
        if (!wgHook.canCreateDirectionalMine(event.getPlayer(), event.getClickedBlock().getLocation(), size, direction)) {
            event.getPlayer().sendMessage("§cLocal inválido para uma mina deste tamanho.");
            event.setCancelled(true);
            return;
        }

        cooldownManager.setCooldown(event.getPlayer().getUniqueId(), instance.getConfig().getInt("settings.global_cooldown"));
        mineManager.createMine(event.getPlayer().getUniqueId(), type, event.getClickedBlock().getLocation(), size, duration, direction);
        event.getItem().setAmount(event.getItem().getAmount() - 1);
        event.setCancelled(true);
    }

    @EventHandler(ignoreCancelled = true)
    public void onMineBlock(BlockBreakEvent event) {
        Player player = event.getPlayer();
        Location loc = event.getBlock().getLocation();

        Set<UUID> potentialOwners = mineProtectionService.getPotentialMines(loc);

        if (potentialOwners.isEmpty()) return;

        for (UUID ownerId : potentialOwners) {
            Mine mine = mineManager.getMine(ownerId);
            if (mine == null) continue; // a mina pode ter expirado milissegundos atrás

            if (mine.isInside(loc)) {
                if (!player.getUniqueId().equals(ownerId)) {
                    player.sendMessage("§cVocê não pode quebrar a mina de outro jogador!");
                    event.setCancelled(true);
                }
            }
        }
    }
}
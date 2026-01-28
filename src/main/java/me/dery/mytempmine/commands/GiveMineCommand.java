package me.dery.mytempmine.commands;

import me.dery.mytempmine.factories.MineItemFactory;
import me.dery.mytempmine.registries.MineTypeRegistry;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

public class GiveMineCommand extends Command {

    private final MineItemFactory itemFactory;
    private final MineTypeRegistry registry;

    public GiveMineCommand(String name, List<String> aliases, MineItemFactory itemFactory, MineTypeRegistry registry) {
        super(name);
        setAliases(aliases);

        this.itemFactory = itemFactory;
        this.registry = registry;
    }

    // /givemine <player> <tipo> <tamanho> <duracao> [quantidade]
    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        if (!sender.hasPermission("mines.admin")) {
            sender.sendMessage("§cSem permissão.");
            return true;
        }

        if (args.length < 4) {
            sender.sendMessage("§cUso: /givemine <player> <tipo> <tamanho> <duracao> [quantidade]");
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            sender.sendMessage("§cJogador offline.");
            return true;
        }

        String typeId = args[1];
        if (registry.getType(typeId) == null) {
            sender.sendMessage("§cTipo de mina '" + typeId + "' não existe.");
            return true;
        }

        int size;
        int duration;
        int amount = args.length > 4 ? parseInt(args[4], 1) : 1;

        try {
            size = Integer.parseInt(args[2]);
            duration = Integer.parseInt(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage("§cRaio e Duração devem ser números inteiros.");
            return true;
        }

        if (size > 50) {
            sender.sendMessage("§cErro: Raio máximo permitido é 50.");
            return true;
        }

        ItemStack item = itemFactory.createMineItem(typeId, size, duration, amount);
        target.getInventory().addItem(item);
        sender.sendMessage("§aMina entregue para " + target.getName());

        return true;
    }

    @Override
    public List<String> tabComplete(CommandSender sender, String alias, String[] args) throws IllegalArgumentException {
        if (args.length == 1) return super.tabComplete(sender, alias, args);
        else if (args.length == 2) return registry.getAllTypeIds().stream()
                .filter(id -> id.toLowerCase().startsWith(args[1].toLowerCase()))
                .collect(Collectors.toList());
        else if (args.length == 3) return Arrays.asList("3", "5", "10", "15"); // Sugestões de raio
        else if (args.length == 4) return Arrays.asList("60", "120", "300"); // Sugestões de duração

        return Collections.emptyList();
    }

    private int parseInt(String val, int def) {
        try {
            return Integer.parseInt(val);
        } catch (Exception e) {
            return def;
        }
    }
}
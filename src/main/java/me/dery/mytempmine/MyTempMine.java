package me.dery.mytempmine;

import me.dery.mytempmine.commands.GiveMineCommand;
import me.dery.mytempmine.factories.MineItemFactory;
import me.dery.mytempmine.handlers.AsyncConcurrencyHandler;
import me.dery.mytempmine.handlers.MinePersistenceHandler;
import me.dery.mytempmine.listeners.MineListener;
import me.dery.mytempmine.managers.CooldownManager;
import me.dery.mytempmine.managers.MineManager;
import me.dery.mytempmine.registries.MineTypeRegistry;
import me.dery.mytempmine.services.MineProtectionService;
import me.dery.mytempmine.utils.ReflectionUtils;
import org.bukkit.command.CommandMap;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

public class MyTempMine extends JavaPlugin {

    private AsyncConcurrencyHandler concurrencyHandler;
    private MinePersistenceHandler persistenceHandler;
    private MineTypeRegistry typeRegistry;
    private MineItemFactory itemFactory;
    private MineManager mineManager;
    private CooldownManager cooldownManager;

    private MineProtectionService mineProtectionService;

    @Override
    public void onEnable() {
        long start = System.currentTimeMillis();

        saveDefaultConfig();

        this.concurrencyHandler = new AsyncConcurrencyHandler();
        this.persistenceHandler = new MinePersistenceHandler(this);

        this.typeRegistry = new MineTypeRegistry(this);
        this.typeRegistry.reload();

        this.itemFactory = new MineItemFactory(this);

        this.mineProtectionService = new MineProtectionService();

        this.mineManager = new MineManager(this);

        this.cooldownManager = new CooldownManager();

        getLogger().info("Carregando minas ativas...");
        mineManager.loadState();

        registerCommands();

        registerListeners();

        getLogger().info("Plugin ativado com sucesso em " + (System.currentTimeMillis() - start) + "ms.");
    }

    @Override
    public void onDisable() {
        if (concurrencyHandler != null) concurrencyHandler.shutdown();

        getLogger().info("Plugin desativado. Estado das minas preservado em disco.");
    }

    public AsyncConcurrencyHandler getConcurrencyHandler() {
        return concurrencyHandler;
    }

    public MinePersistenceHandler getPersistenceHandler() {
        return persistenceHandler;
    }

    public MineTypeRegistry getTypeRegistry() {
        return typeRegistry;
    }

    public MineItemFactory getItemFactory() {
        return itemFactory;
    }

    public MineManager getMineManager() {
        return mineManager;
    }

    public CooldownManager getCooldownManager() {
        return cooldownManager;
    }

    public MineProtectionService getMineProtectionService() {
        return mineProtectionService;
    }

    private void registerCommands() {
        CommandMap commandMap = ReflectionUtils.getMethodInvocation(
                ReflectionUtils.getMethod(getServer().getClass(), "getCommandMap"),
                getServer()
        );

        commandMap.register("mytempmine", new GiveMineCommand(
                getConfig().getString("commands.givemine.name"),
                getConfig().getStringList("commands.givemine.aliases"),
                itemFactory, typeRegistry
        ));
    }

    private void registerListeners() {
        PluginManager pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(new MineListener(this), this);
    }
}
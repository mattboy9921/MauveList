package net.mattlabs.mauvelist.plugin;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.mattlabs.mauvelist.common.communication.ClientCommunicationManager;
import net.mattlabs.mauvelist.common.communication.ClientType;
import net.mattlabs.mauvelist.common.config.ConfigTools;
import net.mattlabs.mauvelist.common.config.ConfigurateManager;
import net.mattlabs.mauvelist.plugin.commands.ImportCommand;
import net.mattlabs.mauvelist.plugin.config.Config;
import net.mattlabs.mauvelist.plugin.listeners.JoinListener;
import net.mattlabs.mauvelist.plugin.listeners.LeaveListener;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;
import org.incendo.cloud.Command;
import org.incendo.cloud.execution.ExecutionCoordinator;
import org.incendo.cloud.paper.PaperCommandManager;

import java.util.logging.Level;
import java.util.logging.Logger;

public class MauveList extends JavaPlugin {

    private Logger logger;
    private ConfigurateManager configurateManager;
    private Config config;
    private static MauveList instance;
    private ClientCommunicationManager clientCommunicationManager;
    private PaperCommandManager<CommandSourceStack> commandManager;
    private Permission permission;
    private ImportManager importManager;

    public void onEnable() {
        instance = this;

        logger = getLogger();
        logger.info("Starting Mauvelist plugin...");

        try {
            initializeVault();
            initializeDiscordSRV();

            configurateManager = new ConfigurateManager(getDataFolder(), getLogger());
            config = ConfigTools.initializeConfig(
                    getDataPath(),
                    configurateManager,
                    "config.conf",
                    Config.class,
                    Config::new);

            String hostname = config.getConnection().getHostname();
            int port = config.getConnection().getPort();
            String baseURL = "http://" + hostname + ":" + port;
            String clientID = config.getConnection().getClientID();

            clientCommunicationManager = new ClientCommunicationManager(baseURL, clientID, ClientType.MINECRAFT, logger, configurateManager);

            importManager = new ImportManager();
            clientCommunicationManager.setImportHandler(importManager::handleImport);

            // Register listeners
            getServer().getPluginManager().registerEvents(new JoinListener(), this);
            getServer().getPluginManager().registerEvents(new LeaveListener(), this);

            initializeCommands();

            clientCommunicationManager.start();
        }
        catch (Exception e) {
            logger.log(Level.SEVERE, "MauveList plugin startup failed!", e);
            Bukkit.getPluginManager().disablePlugin(this);
        }

        logger.info("Mauvelist plugin started!");
    }

    public void onDisable() {
        logger.info("Disabling MauveList plugin...");

        if (clientCommunicationManager != null) clientCommunicationManager.shutdown();

        logger.info("MauveList plugin disabled!");
    }

    private void initializeVault() {
        logger.info("Initializing Vault...");

        if (Bukkit.getPluginManager().getPlugin("Vault") == null)
            throw new IllegalStateException("Vault dependency not found!");

        RegisteredServiceProvider<Permission> permissionProvider = getServer().getServicesManager().getRegistration(Permission.class);

        if (permissionProvider == null) {
            throw new IllegalStateException("Vault permissions provider not found!");
        }

        permission = permissionProvider.getProvider();

        logger.info("Vault initialized!");
    }

    private void initializeDiscordSRV() {
        logger.info("Initializing DiscordSRV...");

        if (Bukkit.getPluginManager().getPlugin("DiscordSRV") == null)
            throw new IllegalStateException("DiscordSRV dependency not found!");

        logger.info("DiscordSRV initialized!");
    }

    private void initializeCommands() {
        logger.info("Initializing commands...");

         commandManager = PaperCommandManager.builder()
                .executionCoordinator(ExecutionCoordinator.asyncCoordinator())
                .buildOnEnable(this);

        // Set up builder
        Command.Builder<CommandSourceStack> builder = commandManager.commandBuilder("mauvelist", "ml");

        // Initialize commands
        new ImportCommand(commandManager, builder);

         logger.info("Commands initialized!");
    }

    public static MauveList getInstance() {
        return instance;
    }

    public ClientCommunicationManager getCommunicationManager() {
        return clientCommunicationManager;
    }

    public ConfigurateManager getConfigurateManager() {
        return configurateManager;
    }

    public Permission getPermission() {
        return permission;
    }
}

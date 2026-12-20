package net.mattlabs.mauvelist.discord;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.interactions.commands.build.Commands;
import net.dv8tion.jda.api.requests.GatewayIntent;
import net.dv8tion.jda.api.requests.restaction.CommandListUpdateAction;
import net.mattlabs.mauvelist.common.communication.ClientCommunicationManager;
import net.mattlabs.mauvelist.common.communication.ClientType;
import net.mattlabs.mauvelist.common.config.ConfigTools;
import net.mattlabs.mauvelist.common.config.ConfigurateManager;
import net.mattlabs.mauvelist.common.logging.LoggingTools;
import net.mattlabs.mauvelist.discord.config.Config;
import net.mattlabs.mauvelist.discord.listeners.SlashCommandListener;
import net.mattlabs.mauvelist.discord.listeners.UserActivityListener;

import java.nio.file.Path;
import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

public class MauveListDiscord {

    private final Logger logger;
    private Config config;
    private final Path dataFolder;
    private ConfigurateManager configurateManager;
    private ClientCommunicationManager clientCommunicationManager;
    private JDA jda;
    private final AtomicBoolean stopping = new AtomicBoolean(false);
    private static MauveListDiscord instance;
    private ImportManager importManager;

    public MauveListDiscord() {
        instance = this;

        logger = LoggingTools.initializeLogging(MauveListDiscord.class.getName());

        this.dataFolder = Path.of("MauveListDiscord");
    }

    static void main(String[] args) {
        // Create and start Discord bot
        MauveListDiscord bot = new  MauveListDiscord();
        // Stop hook
        Runtime.getRuntime().addShutdownHook(new Thread(bot::stop));

        bot.start();
    }

    public void start() {
        logger.info("Starting MauveList Discord bot...");

        try {
            configurateManager = new ConfigurateManager(dataFolder.toFile(), logger);
            config = ConfigTools.initializeConfig(
                    dataFolder,
                    configurateManager,
                    "config.conf",
                    Config.class,
                    Config::new);

            String hostname = config.getConnection().getHostname();
            int port = config.getConnection().getPort();
            String baseURL = "http://" + hostname + ":" + port;
            String clientID = config.getConnection().getClientID();

            clientCommunicationManager = new ClientCommunicationManager(baseURL, clientID, ClientType.DISCORD, logger, configurateManager);

            importManager = new ImportManager();
            clientCommunicationManager.setImportHandler(importManager::handleImport);

            initializeDiscord();

            clientCommunicationManager.start();
        }
        catch (Exception e) {
            logger.log(Level.SEVERE, "MauveList Discord bot startup failed!", e);
            stop();
            return;
        }

        logger.info("MauveList Discord bot started!");
    }

    public void stop() {
        if (stopping.compareAndSet(false, true)) {
            logger.info("Stopping MauveList Discord bot...");

            if (clientCommunicationManager != null) clientCommunicationManager.shutdown();
            if (jda != null) jda.shutdown();

            logger.info("MauveList Discord bot stopped!");
        }
    }

    private void initializeDiscord() {
        logger.info("Initializing Discord connection...");

        try {
            jda = JDABuilder.createDefault(config.getBotToken(),
                            EnumSet.of(
                                    GatewayIntent.GUILD_MESSAGES,
                                    GatewayIntent.GUILD_MESSAGE_REACTIONS,
                                    GatewayIntent.GUILD_MESSAGE_POLLS,
                                    GatewayIntent.GUILD_MEMBERS
                            )
                    )
                    .addEventListeners(new UserActivityListener(), new SlashCommandListener())
                    .build()
                    .awaitReady();

            // Commands
            CommandListUpdateAction commands = jda.updateCommands();

            commands.addCommands(Commands.slash("import", "Triggers a user data import for MauveList")).queue();

            logger.info("Discord connection successful!");
        }
        catch (Exception e) {
            throw new IllegalStateException("Failed to initialize Discord connection!", e);
        }
    }

    public static MauveListDiscord getInstance() {
        return instance;
    }

    public ClientCommunicationManager getClientCommunicationManager() {
        return clientCommunicationManager;
    }

    public JDA getJda() {
        return jda;
    }

    public Config getConfig() {
        return config;
    }

    public Logger getLogger() {
        return logger;
    }
}

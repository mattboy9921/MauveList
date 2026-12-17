package net.mattlabs.mauvelist.api.communication;

import io.javalin.http.Context;
import net.mattlabs.mauvelist.api.ImportManager;
import net.mattlabs.mauvelist.api.MauveListAPI;
import net.mattlabs.mauvelist.api.UserManager;
import net.mattlabs.mauvelist.common.communication.ClientType;
import net.mattlabs.mauvelist.common.records.DiscordImportRequest;
import net.mattlabs.mauvelist.common.records.MinecraftImportRequest;

import java.util.UUID;
import java.util.logging.Logger;

public class ImportController {

    private final ImportManager importManager;
    private final Logger logger;

    public ImportController(UserManager userManager, NotificationManager notificationManager) {
        importManager = new ImportManager(userManager, notificationManager);
        logger = MauveListAPI.getInstance().getLogger();
    }

    public void initiateImport(Context context) {
        String clientID = context.header("X-Client-ID");

        logger.info("Received import initiation request from client: " + clientID);

        importManager.initiateImport();

        context.status(204);
    }

    public void importData(Context context) {
        String clientID = context.header("X-Client-ID");
        ClientType clientType = ClientType.valueOf(context.header("X-Client-Type"));
        UUID importID = context.pathParamAsClass("importID", UUID.class).get();

        logger.info("Received import data from client: " + clientID);

        switch (clientType) {
            case MINECRAFT:
                MinecraftImportRequest minecraftRequest = context.bodyAsClass(MinecraftImportRequest.class);
                importManager.receiveMinecraftData(importID, clientID, minecraftRequest.minecraftImportRecords());
                break;
            case DISCORD:
                DiscordImportRequest discordRequest = context.bodyAsClass(DiscordImportRequest.class);
                importManager.receiveDiscordData(importID, clientID, discordRequest.discordImportRecords());
                break;
        }

        context.status(204);
    }
}

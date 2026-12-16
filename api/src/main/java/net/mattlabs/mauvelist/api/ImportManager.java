package net.mattlabs.mauvelist.api;

import net.mattlabs.mauvelist.api.communication.NotificationManager;
import net.mattlabs.mauvelist.common.communication.ClientType;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.logging.Logger;

public class ImportManager {

    private final UserManager userManager;
    private final NotificationManager notificationManager;
    private final Logger logger;
    private ImportSession activeImport;

    public ImportManager(UserManager userManager, NotificationManager notificationManager) {
        this.userManager = userManager;
        this.notificationManager = notificationManager;
        logger = MauveListAPI.getInstance().getLogger();
    }

    public synchronized UUID initiateImport() {
        // Make sure we aren't already importing
        if (activeImport != null) {
            throw new IllegalStateException("An import is already in progress!");
        }

        Set<String> minecraftClients = notificationManager.getConnectedClientIDs(ClientType.MINECRAFT);
        Set<String> discordClients = notificationManager.getConnectedClientIDs(ClientType.DISCORD);

        activeImport = new ImportSession(minecraftClients, discordClients);

        Set<String> allCients = new HashSet<>();

        allCients.addAll(minecraftClients);
        allCients.addAll(discordClients);

        UUID importID = activeImport.getImportID();

        notificationManager.notifyImport(allCients, importID);

        return importID;
    }
}

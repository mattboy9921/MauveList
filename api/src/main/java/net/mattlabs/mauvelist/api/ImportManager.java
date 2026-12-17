package net.mattlabs.mauvelist.api;

import net.mattlabs.mauvelist.api.communication.NotificationManager;
import net.mattlabs.mauvelist.common.communication.ClientType;
import net.mattlabs.mauvelist.common.records.DiscordImportRecord;
import net.mattlabs.mauvelist.common.records.MinecraftImportRecord;

import java.util.HashSet;
import java.util.List;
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

    public synchronized void receiveMinecraftData(UUID importID, String clientID, List<MinecraftImportRecord> records) {
        validateImport(importID);

        activeImport.setMinecraftRecords(clientID, records);

        checkImportReady();
    }

    public synchronized void receiveDiscordData(UUID importID, String clientID, List<DiscordImportRecord> records) {
        validateImport(importID);

        activeImport.setDiscordRecords(clientID, records);

        checkImportReady();
    }

    private void validateImport(UUID importID) {
        if (activeImport == null) {
            throw new IllegalStateException("No active import!");
        }

        if (!activeImport.getImportID().equals(importID)) {
            throw new IllegalStateException("Import ID does not match active import!");
        }
    }

    private void checkImportReady() {
        if (activeImport.isReady()) {
            processImport(activeImport);
            activeImport = null;
        }
    }

    private void processImport(ImportSession importSession) {
        // Process import
        logger.info("Processing import ID: " + importSession.getImportID());
    }
}

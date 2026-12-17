package net.mattlabs.mauvelist.plugin;

import java.util.UUID;
import java.util.logging.Logger;

public class ImportManager {

    private final Logger logger;

    public ImportManager() {
        logger = MauveList.getInstance().getLogger();
    }

    public void handleImport(UUID importID){
        // Collect Minecraft account data
        logger.info("Minecraft user data collected...");

        // Submit records
        logger.info("Records submitted...");
    }
}

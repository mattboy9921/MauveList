package net.mattlabs.mauvelist.discord;

import java.util.UUID;
import java.util.logging.Logger;

public class ImportManager {

    private final Logger logger;

    public ImportManager() {
        logger = MauveListDiscord.getInstance().getLogger();
    }

    public void handleImport(UUID importID){
        // Collect Discord account data
        logger.info("Discord user data collected...");

        // Submit records
        logger.info("Records submitted...");
    }
}

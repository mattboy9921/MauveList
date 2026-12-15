package net.mattlabs.mauvelist.api.communication;

import io.javalin.http.Context;
import net.mattlabs.mauvelist.api.ImportManager;
import net.mattlabs.mauvelist.api.MauveListAPI;
import net.mattlabs.mauvelist.api.UserManager;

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
        String clientType = context.header("X-Client-Type");

        logger.info("Received import initiation request from client: " + clientID + " (" + clientType + ")");

        importManager.initiateImport();

        context.status(204);
    }
}

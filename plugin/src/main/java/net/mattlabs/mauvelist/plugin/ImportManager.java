package net.mattlabs.mauvelist.plugin;

import github.scarsz.discordsrv.DiscordSRV;
import net.mattlabs.mauvelist.common.communication.ClientCommunicationManager;
import net.mattlabs.mauvelist.common.communication.Endpoints;
import net.mattlabs.mauvelist.common.communication.RequestResult;
import net.mattlabs.mauvelist.common.records.ApiRequest;
import net.mattlabs.mauvelist.common.records.MinecraftImportRecord;
import net.mattlabs.mauvelist.common.records.MinecraftImportRequest;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

public class ImportManager {

    private final Logger logger;
    private final Permission permission;
    private final ClientCommunicationManager communicationManager;

    public ImportManager() {
        logger = MauveList.getInstance().getLogger();
        permission = MauveList.getInstance().getPermission();
        communicationManager = MauveList.getInstance().getCommunicationManager();
    }

    private record PlayerData(OfflinePlayer player, UUID uuid, String username) {}

    public void handleImport(UUID importID) {
        // Collect Minecraft data on main thread
        Bukkit.getScheduler().runTask(MauveList.getInstance(), () -> {
            logger.info("Starting user data collection...");

            String world = Bukkit.getWorlds().getFirst().getName();

            List<PlayerData> players = new ArrayList<>();

            for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
                UUID uuid = player.getUniqueId();
                String username = player.getName();

                // Filter out zero value UUIDs
                if (!player.getUniqueId().equals(new UUID(0L, 0L))) {
                    players.add(new PlayerData(player, uuid, username));
                }
            }

            // Collect permissions and Discord data asynchronously and send request
            Bukkit.getScheduler().runTaskAsynchronously(MauveList.getInstance(), () -> collectAndSubmitImport(importID, world, players));
        });
    }

    private void collectAndSubmitImport(UUID importID, String world, List<PlayerData> players) {
        // Build Minecraft account records
        List<MinecraftImportRecord> minecraftImportRecords = new ArrayList<>();

        for (PlayerData player : players) {
            UUID uuid = player.uuid();
            String username = player.username();

            // Get group permissions
            boolean isMember = permission.playerInGroup(world, player.player(), "member");

            // Get Discord account linking
            String discordUserIdString = DiscordSRV.getPlugin().getAccountLinkManager().getDiscordId(uuid);
            Long discordUserID = discordUserIdString == null ? null : Long.valueOf(discordUserIdString);

            MinecraftImportRecord record = new MinecraftImportRecord(uuid, username, isMember, discordUserID);

            minecraftImportRecords.add(record);
        }

        logger.info("User data collected successfully! Total records: " + minecraftImportRecords.size());

        // Submit records
        MinecraftImportRequest minecraftImportRequest = new MinecraftImportRequest(minecraftImportRecords);
        communicationManager.sendPostRequest(new ApiRequest<>(Endpoints.importData(importID), minecraftImportRequest), false)
                .thenAccept(result -> {
                    if (result == RequestResult.SUCCESS) {
                        logger.info("User data sent successfully!");
                    }
                    else {
                        logger.warning("Failed to send user data!");
                    }
                });
    }
}

package net.mattlabs.mauvelist.discord;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.entities.Guild;
import net.dv8tion.jda.api.entities.Member;
import net.dv8tion.jda.api.entities.Role;
import net.mattlabs.mauvelist.common.communication.ClientCommunicationManager;
import net.mattlabs.mauvelist.common.communication.Endpoints;
import net.mattlabs.mauvelist.common.records.ApiRequest;
import net.mattlabs.mauvelist.common.records.DiscordImportRecord;
import net.mattlabs.mauvelist.common.records.DiscordImportRequest;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

public class ImportManager {

    private final Logger logger;
    private final ClientCommunicationManager communicationManager;

    public ImportManager() {
        logger = MauveListDiscord.getInstance().getLogger();
        // Todo rename method to getCommunicationManager
        communicationManager = MauveListDiscord.getInstance().getClientCommunicationManager();
    }

    public void handleImport(UUID importID){
        // Collect Discord account data
        logger.info("Starting user data collection...");
        List<DiscordImportRecord> discordImportRecords = new ArrayList<>();

        JDA jda = MauveListDiscord.getInstance().getJda();

        long guildID = MauveListDiscord.getInstance().getConfig().getGuildID();
        Guild guild = jda.getGuildById(guildID);

        long memberRoleID = MauveListDiscord.getInstance().getConfig().getMemberRoleID();
        Role memberRole = guild.getRoleById(memberRoleID);

        guild.loadMembers().onSuccess(members -> {
            for (Member member : members) {
                long discordUserID = member.getUser().getIdLong();
                String discordUsername = member.getUser().getName();
                boolean isMember = member.getRoles().contains(memberRole);

                discordImportRecords.add(new DiscordImportRecord(discordUserID, discordUsername, isMember));
            }
        }).onError(error -> {
            logger.warning("Failed to load guild members.");
        });

        // Submit records
        DiscordImportRequest discordImportRequest = new DiscordImportRequest(discordImportRecords);
        communicationManager.sendPostRequest(new ApiRequest<>(Endpoints.importData(importID), discordImportRequest))
                .thenAccept(success -> {
                    if (success) {
                        logger.info("User data sent successfully!");
                    }
                    else {
                        logger.warning("Failed to send user data!");
                    }
                });
    }
}

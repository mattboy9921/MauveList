package net.mattlabs.mauvelist.discord.listeners;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.mattlabs.mauvelist.common.communication.ClientCommunicationManager;
import net.mattlabs.mauvelist.common.communication.Endpoints;
import net.mattlabs.mauvelist.common.records.ApiRequest;
import net.mattlabs.mauvelist.discord.MauveListDiscord;

public class SlashCommandListener extends ListenerAdapter {

    private final ClientCommunicationManager clientCommunicationManager;

    public SlashCommandListener() {
        clientCommunicationManager = MauveListDiscord.getInstance().getClientCommunicationManager();
    }

    @Override
    public void onSlashCommandInteraction(SlashCommandInteractionEvent event) {
        switch(event.getName()) {
            case "import":
                event.deferReply(true).queue(hook -> {
                    clientCommunicationManager.sendPostRequest(new ApiRequest<Void>(Endpoints.initiateImport()));

                    hook.sendMessage("MauveList user data import requested.").queue();
                });
//                List<DiscordImportRecord> discordImportRecords = new ArrayList<>();
//
//                JDA jda = MauveListDiscord.getInstance().getJda();
//
//                long guildID = MauveListDiscord.getInstance().getConfig().getGuildID();
//                Guild guild = jda.getGuildById(guildID);
//
//                long memberRoleID = MauveListDiscord.getInstance().getConfig().getMemberRoleID();
//                Role memberRole = guild.getRoleById(memberRoleID);
//
//                if (guild != null) {
//                    event.deferReply(true).queue(hook -> {
//                        guild.loadMembers().onSuccess(members -> {
//                            for (Member member : members) {
//                                long discordUserID = member.getUser().getIdLong();
//                                String discordUsername = member.getUser().getName();
//                                boolean isMember = member.getRoles().contains(memberRole);
//
//                                discordImportRecords.add(new DiscordImportRecord(discordUserID, discordUsername, isMember));
//                            }
//
//                            hook.sendMessage("MauveList user data import requested." +
//                                    "\nTotal count: " + discordImportRecords.size()).queue();
//                        }).onError(error -> {
//                            hook.sendMessage("Failed to load guild members.").queue();
//                        });
//                    });
//                }
        }
    }
}

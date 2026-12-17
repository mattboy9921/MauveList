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
        }
    }
}

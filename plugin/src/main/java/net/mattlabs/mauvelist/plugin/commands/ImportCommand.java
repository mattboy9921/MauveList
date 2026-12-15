package net.mattlabs.mauvelist.plugin.commands;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.mattlabs.mauvelist.common.communication.ClientCommunicationManager;
import net.mattlabs.mauvelist.common.communication.Endpoints;
import net.mattlabs.mauvelist.common.records.ApiRequest;
import net.mattlabs.mauvelist.plugin.MauveList;
import net.milkbowl.vault.permission.Permission;
import org.bukkit.command.CommandSender;
import org.incendo.cloud.Command;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.description.CommandDescription;
import org.incendo.cloud.paper.PaperCommandManager;

public class ImportCommand {

    PaperCommandManager<CommandSourceStack> commandManager;
    Command.Builder<CommandSourceStack> builder;
    Permission permission;
    ClientCommunicationManager clientCommunicationManager;

    public ImportCommand(PaperCommandManager<CommandSourceStack> commandManager, Command.Builder<CommandSourceStack> builder) {
        this.commandManager = commandManager;
        this.builder = builder;
        permission = MauveList.getInstance().getPermission();

        clientCommunicationManager = MauveList.getInstance().getCommunicationManager();

        commands();
    }

    private void commands() {
        commandManager.command(builder
                .literal("import")
                .commandDescription(CommandDescription.commandDescription("Initiates a data import for all MauveList API clients."))
                .handler(this::importCommand)
        );
    }

    private void importCommand(CommandContext<CommandSourceStack> context) {
        CommandSender sender = context.sender().getSender();

        clientCommunicationManager.sendPostRequest(new ApiRequest<Void>(Endpoints.initiateImport()));

        sender.sendMessage("MauveList user data import requested.");
//        List<MinecraftImportRecord> minecraftImportRecords = new ArrayList<>();
//
//        String world = Bukkit.getWorlds().getFirst().getName();
//
//        for (OfflinePlayer player : Bukkit.getOfflinePlayers()) {
//            // Filter out null UUIDs
//            if (!player.getUniqueId().equals(new UUID(0L, 0L))) {
//                UUID uuid = player.getUniqueId();
//                String name = player.getName();
//                boolean isMember = permission.playerInGroup(world, player, "member");
//
//                String discordUserIdString = DiscordSRV.getPlugin().getAccountLinkManager().getDiscordId(uuid);
//                Long discordUserID = discordUserIdString == null ? null : Long.valueOf(discordUserIdString);
//
//                MinecraftImportRecord record = new MinecraftImportRecord(uuid, name, isMember, discordUserID);
//
//                minecraftImportRecords.add(record);
//
//                sender.sendMessage(name + ", " + uuid + ", " + isMember + ", " + discordUserID);
//            }
//        }
//
//        sender.sendMessage("Total Players: " + minecraftImportRecords.size());
    }
}

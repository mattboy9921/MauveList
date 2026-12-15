package net.mattlabs.mauvelist.common.records;

public record DiscordImportRecord(
        long discordUserID,
        String discordUsername,
        boolean isMember
) {
}

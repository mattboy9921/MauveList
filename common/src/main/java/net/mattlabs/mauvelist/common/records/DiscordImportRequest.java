package net.mattlabs.mauvelist.common.records;

import java.util.List;

public record DiscordImportRequest(
        List<DiscordImportRecord> discordImportRecords
) {
}

package net.mattlabs.mauvelist.common.records;

import java.util.UUID;

public record MinecraftImportRecord(
        UUID minecraftUUID,
        String minecraftUsername,
        boolean isMember,
        Long discordUserId
) {}

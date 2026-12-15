package net.mattlabs.mauvelist.common.records;

import java.util.List;

public record MinecraftImportRequest(
        List<MinecraftImportRecord> minecraftImportRecords
) {}

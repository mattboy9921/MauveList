package net.mattlabs.mauvelist.api;

import net.mattlabs.mauvelist.common.records.DiscordImportRecord;
import net.mattlabs.mauvelist.common.records.MinecraftImportRecord;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class ImportSession {

    private final UUID importID;
    private final Instant createdAt;

    private final Set<String> minecraftClients, discordClients;

    private List<MinecraftImportRecord> minecraftRecords;
    private List<DiscordImportRecord> discordRecords;

    public ImportSession(Set<String> minecraftClients, Set<String> discordClients) {
        this.importID = UUID.randomUUID();
        this.createdAt = Instant.now();
        this.minecraftClients = minecraftClients;
        this.discordClients = discordClients;
    }

    public UUID getImportID() {
        return importID;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<MinecraftImportRecord> getMinecraftRecords() {
        return minecraftRecords;
    }

    public List<DiscordImportRecord> getDiscordRecords() {
        return discordRecords;
    }

    public void setMinecraftRecords(List<MinecraftImportRecord> minecraftRecords) {
        this.minecraftRecords = minecraftRecords;
    }

    public void setDiscordRecords(List<DiscordImportRecord> discordRecords) {
        this.discordRecords = discordRecords;
    }
}

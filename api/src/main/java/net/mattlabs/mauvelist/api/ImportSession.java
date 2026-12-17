package net.mattlabs.mauvelist.api;

import net.mattlabs.mauvelist.common.records.DiscordImportRecord;
import net.mattlabs.mauvelist.common.records.MinecraftImportRecord;

import java.time.Instant;
import java.util.*;

public class ImportSession {

    private final UUID importID;
    private final Instant createdAt;

    private final Set<String> minecraftClients, discordClients;

    private Map<String, List<MinecraftImportRecord>> minecraftRecords;
    private Map<String, List<DiscordImportRecord>> discordRecords;

    public ImportSession(Set<String> minecraftClients, Set<String> discordClients) {
        importID = UUID.randomUUID();
        createdAt = Instant.now();
        this.minecraftClients = minecraftClients;
        this.discordClients = discordClients;
        minecraftRecords = new HashMap<>();
        discordRecords = new HashMap<>();
    }

    public UUID getImportID() {
        return importID;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Map<String, List<MinecraftImportRecord>> getMinecraftRecords() {
        return minecraftRecords;
    }

    public Map<String, List<DiscordImportRecord>> getDiscordRecords() {
        return discordRecords;
    }

    public void setMinecraftRecords(String clientID, List<MinecraftImportRecord> records) {
        if (!minecraftClients.contains(clientID)) {
            throw new IllegalArgumentException("Unexpected Minecraft client: " + clientID);
        }

        minecraftRecords.put(clientID, records);
    }

    public void setDiscordRecords(String clientID, List<DiscordImportRecord> records) {
        if (!discordClients.contains(clientID)) {
            throw new IllegalArgumentException("Unexpected Discord client: " + clientID);
        }

        discordRecords.put(clientID, records);
    }

    public boolean isReady() {
        return minecraftRecords.keySet().containsAll(minecraftClients) && discordRecords.keySet().containsAll(discordClients);
    }
}

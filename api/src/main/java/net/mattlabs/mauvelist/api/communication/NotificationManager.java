package net.mattlabs.mauvelist.api.communication;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.javalin.websocket.WsContext;
import io.javalin.websocket.WsErrorContext;
import net.mattlabs.mauvelist.api.MauveListAPI;
import net.mattlabs.mauvelist.common.communication.ClientType;
import net.mattlabs.mauvelist.common.records.NotificationType;
import net.mattlabs.mauvelist.common.records.WebSocketNotification;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import java.util.stream.Collectors;

public class NotificationManager {

    private final Logger logger;
    private final Map<String, ConnectedClient> connections;

    public NotificationManager() {
        logger = MauveListAPI.getInstance().getLogger();
        connections = new ConcurrentHashMap<>();
    }

    public void connect(WsContext context) {
        // Check client identification headers
        String clientID = context.header("X-Client-ID");
        String clientTypeString = context.header("X-Client-Type");

        if (clientID == null || clientID.isBlank() || clientTypeString == null) {
            context.closeSession(1008, "Missing client identification");
            return;
        }

        ClientType clientType;
        try {
            clientType = ClientType.valueOf(clientTypeString);
        }
        catch (IllegalArgumentException e) {
            context.closeSession(1008, "Unknown client type");
            return;
        }

        // Store connection, replacing existing
        ConnectedClient client = new ConnectedClient(clientID, clientType, context);
        ConnectedClient previousClient = connections.put(clientID, client);

        if  (previousClient != null) {
            previousClient.context().closeSession(1008, "Connection replaced");
        }

        logger.info("WebSocket connection connected: " + clientID + " (" + clientType + ")");
    }

    public void disconnect(WsContext context) {
        String clientID = context.header("X-Client-ID");

        if (clientID == null) return;

        connections.computeIfPresent(clientID, (id, client) -> {
            if (client.context().equals(context)) {
                logger.info("WebSocket connection disconnected: " + clientID);
                return null;
            }

            return client;
        });
    }

    public void error(WsErrorContext context) {
        logger.info("WebSocket connection error: " + context.error().getMessage());
        disconnect(context);
    }

    public void notifyChangesAvailable() {
        logger.info("Notifying " + connections.size() + " WebSocket client" + (connections.size() != 1 ? "s" : "") + " changes available...");

        ObjectMapper mapper = new ObjectMapper();

        try {
            String json = mapper.writeValueAsString(new WebSocketNotification<Void>(NotificationType.CHANGES_AVAILABLE));
            for (ConnectedClient client : connections.values()) {
                client.context().send(json);
            }
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Error parsing notification JSON", e);
        }
    }

    public void notifyImport(Set<String> clientsToNotify, UUID importID) {
        logger.info("Notifying " + clientsToNotify.size() + " WebSocket client" + (clientsToNotify.size() != 1 ? "s" : "") + " import initiated...");

        ObjectMapper mapper = new ObjectMapper();

        try {
            String json = mapper.writeValueAsString(new WebSocketNotification<UUID>(NotificationType.IMPORT, importID));
            for (String clientID : clientsToNotify) {
                ConnectedClient client = connections.get(clientID);
                client.context().send(json);
            }
        }
        catch (JsonProcessingException e) {
            throw new RuntimeException("Error parsing notification JSON", e);
        }
    }

    public Set<String> getConnectedClientIDs(ClientType clientType) {
        return connections.values().stream()
                .filter(client -> client.clientType() == clientType)
                .map(ConnectedClient::clientID)
                .collect(Collectors.toUnmodifiableSet());
    }
}

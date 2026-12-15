package net.mattlabs.mauvelist.api.communication;

import io.javalin.websocket.WsContext;
import net.mattlabs.mauvelist.common.communication.ClientType;

public record ConnectedClient(
        String clientID,
        ClientType clientType,
        WsContext context
) {}

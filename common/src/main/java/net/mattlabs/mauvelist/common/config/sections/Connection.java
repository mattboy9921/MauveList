package net.mattlabs.mauvelist.common.config.sections;

import org.spongepowered.configurate.objectmapping.ConfigSerializable;
import org.spongepowered.configurate.objectmapping.meta.Comment;
import org.spongepowered.configurate.objectmapping.meta.Setting;

import java.util.concurrent.ThreadLocalRandom;

@ConfigSerializable
public class Connection {

    public Connection() {}

    @Comment("\nThe hostname or IP address of the MauveList server.")
    private String hostname = "localhost";

    public String getHostname() {
        return hostname;
    }

    @Comment("\nThe port for the Mauvelist server.")
    private int port = 8080;

    public int getPort() {
        return port;
    }

    @Setting(value = "client-id")
    @Comment("\nThe client ID to be used with the API (must be unique for each client)")
    private String clientID = "client-" + String.format("%06d", ThreadLocalRandom.current().nextInt(1000000));

    public String getClientID() {
        return clientID;
    }
}

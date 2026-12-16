package net.mattlabs.mauvelist.common.records;

public record WebSocketNotification<T>(NotificationType notificationType, T body) {

    public WebSocketNotification(NotificationType notificationType) {
        this(notificationType, null);
    }
}

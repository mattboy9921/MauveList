package net.mattlabs.mauvelist.common.communication;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import io.leangen.geantyref.TypeToken;
import net.mattlabs.mauvelist.common.config.ConfigurateFormat;
import net.mattlabs.mauvelist.common.config.ConfigurateManager;
import net.mattlabs.mauvelist.common.records.ApiRequest;
import net.mattlabs.mauvelist.common.records.WebSocketNotification;

import java.lang.reflect.ParameterizedType;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ClientCommunicationManager {

    private final HttpClient httpClient;
    private final String baseUrl, clientID;
    private final ObjectMapper mapper;
    private final Logger logger;
    private final ConfigurateManager configurateManager;
    private CommunicationQueue queue;
    private volatile HealthStatus healthStatus;
    private final ScheduledExecutorService scheduler;
    private ScheduledFuture<?> healthCheck;
    private volatile WebSocket webSocket;
    private volatile Instant lastWebSocketPing, lastWebSocketResponse;
    private final AtomicBoolean webSocketConnecting, synchronizing;
    private final ClientType clientType;
    private volatile Consumer<UUID> importHandler;

    public ClientCommunicationManager(String baseUrl, String clientID, ClientType clientType,
                                      Logger logger, ConfigurateManager configurateManager) {
        this.logger = logger;
        logger.info("Initializing communication...");

        this.configurateManager = configurateManager;

        scheduler = Executors.newSingleThreadScheduledExecutor();

        // HTTP
        this.baseUrl = baseUrl;
        this.httpClient = HttpClient.newHttpClient();
        this.clientID = clientID;
        this.clientType = clientType;

        // JSON mapping with ISO time format
        mapper = new ObjectMapper();
        mapper.registerModule(new JavaTimeModule());
        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        // Ensure methods only run one instance at a time
        webSocketConnecting = new AtomicBoolean(false);
        synchronizing = new AtomicBoolean(false);

        // Communication Queue
        initializeQueue();

        logger.info("Communication initialized!");
    }

    public void start() {
        // Health check
        initializeHealthCheck();
    }

    private void initializeQueue() {

        // Add JSON file with concurrent linked queue serializer
        configurateManager.add(
                "communication_queue.json",
                TypeToken.get(CommunicationQueue.class),
                new CommunicationQueue(),
                CommunicationQueue::new,
                ConfigurateFormat.JSON,
                opts -> opts.serializers(build -> build.register(
                        type -> type instanceof ParameterizedType parameterizedType
                                && parameterizedType.getRawType() == ConcurrentLinkedQueue.class,
                        ConcurrentLinkedQueueSerializer.INSTANCE)
                )
        );

        // Try to save default values
        if (!configurateManager.saveDefaults("communication_queue.json")) throw new IllegalStateException("Failed to save default communication queue");

        // Load file
        configurateManager.load("communication_queue.json");

        // Save/update file
        configurateManager.save("communication_queue.json");

        queue = configurateManager.get("communication_queue.json");
    }

    private void addRequestToQueue(String url, RequestType requestType, String body) {
        queue.getQueuedRequests().add(new QueuedRequest(url, requestType, body));
        saveQueue();
    }

    private void saveQueue() {
        configurateManager.save("communication_queue.json");
    }

    private void initializeHealthCheck() {
        healthStatus = HealthStatus.UNKNOWN;

        healthCheck = scheduler.scheduleAtFixedRate(() -> {
            sendHealthCheckRequest()
                    .thenAccept(result -> {
                        if (result == RequestResult.SUCCESS && webSocketPing()) {
                            if (healthStatus != HealthStatus.HEALTHY) {
                                healthStatus = HealthStatus.HEALTHY;
                                logger.info("Connection Health - Successfully connected to MauveList API");
                                synchronize();
                            }
                        }
                        // Bad response
                        else {
                            if (healthStatus != HealthStatus.UNHEALTHY) {
                                healthStatus = HealthStatus.UNHEALTHY;
                                logger.warning("Connection Health - Failed to communicate with MauveList API");
                            }
                        }
                    });
        }, 0, 1, TimeUnit.SECONDS);
    }

    private void synchronize() {
        if (synchronizing.compareAndSet(false, true)) {
            logger.info("Initializing API sync...");

            if (!queue.getQueuedRequests().isEmpty()) {
                logger.info("Processing " + queue.getQueuedRequests().size() + " queued requests...");
            }

            // Recursively process requests
            processNextQueuedRequest()
                    .whenComplete((result, error) -> {
                        try {
                            if (error != null) {
                                logger.warning("API sync failed: " + error.getMessage());
                            }
                            else if (!queue.getQueuedRequests().isEmpty()) {
                                logger.info("API sync incomplete. Pending requests remain.");
                            }
                            else {
                                logger.info("API sync completed!");
                            }
                        }
                        finally {
                            synchronizing.set(false);
                        }
                    });
        }
    }

    private CompletableFuture<Void> processNextQueuedRequest() {
        // Grab next request from queue
        QueuedRequest request = queue.getQueuedRequests().peek();

        if (request != null) {
            return sendQueuedRequest(request.url(), request.requestType(), request.body())
                    .thenCompose(result -> {
                        // Request failed but can retry
                        if (result == RequestResult.RETRYABLE_FAILURE) return CompletableFuture.completedFuture(null);

                        // Request failed permanently
                        if (result == RequestResult.PERMANENT_FAILURE) logger.warning("Discarding permanently failed queued request: " + request.url());

                        // Request succeeded, remove it from the queue
                        queue.getQueuedRequests().poll();
                        saveQueue();

                        return processNextQueuedRequest();
                    });
        }
        else {
            return CompletableFuture.completedFuture(null);
        }
    }

    private <T> CompletableFuture<RequestResult> sendGetRequest(ApiRequest<T> request) {
        String url = baseUrl + request.endpoint();

        return sendRequest(url, RequestType.GET, null, true);
    }

    public <T> CompletableFuture<RequestResult> sendPostRequest(ApiRequest<T> request) {
        return sendPostRequest(request, true);
    }

    public <T> CompletableFuture<RequestResult> sendPostRequest(ApiRequest<T> request, boolean queueOnFailure) {
        try {
            String url = baseUrl + request.endpoint();
            String body = request.body() == null ? null : mapper.writeValueAsString(request.body());

            return sendRequest(url, RequestType.POST, body, queueOnFailure);
        }
        catch (JsonProcessingException e) {
            logger.severe("Error processing JSON for request: " + e.getMessage());
            return CompletableFuture.completedFuture(RequestResult.PERMANENT_FAILURE);
        }
    }

    private CompletableFuture<RequestResult> sendHealthCheckRequest() {
        String url = baseUrl + "/api/v1/health";

        return sendRequest(url, RequestType.GET, null, false);
    }

    private CompletableFuture<RequestResult> sendQueuedRequest(String url, RequestType requestType, String body) {
        return sendRequest(url, requestType, body, false);
    }

    private CompletableFuture<RequestResult> sendRequest(String url, RequestType requestType, String body, boolean queueOnFailure) {
        // Build request
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("X-Client-ID", clientID)
                .header("X-Client-Type", clientType.name());

        HttpRequest request = switch (requestType) {
            case GET -> builder
                    .GET()
                    .build();
            case POST -> builder
                    .header("Content-Type", "application/json")
                    .POST(body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body))
                    .build();
        };

        // Check API health status, only notify failure when API healthy
        boolean healthy = healthStatus == HealthStatus.HEALTHY;

        // Try to send the request and return the result
        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    int statusCode = response.statusCode();
                    if (statusCode >= 200 && statusCode < 300) return RequestResult.SUCCESS;

                    if (healthy) logger.warning("Received response from MauveList API: " + response.body());

                    if (isRetryable(statusCode)) {
                        if (queueOnFailure && requestType == RequestType.POST) {
                            addRequestToQueue(url, requestType, body);
                        }

                        return RequestResult.RETRYABLE_FAILURE;
                    }

                    return RequestResult.PERMANENT_FAILURE;

                })
                .exceptionally(throwable -> {
                    if (healthy) logger.warning("Failed to communicate with MauveList API: " + throwable.getMessage());

                    if (queueOnFailure && requestType == RequestType.POST) addRequestToQueue(url, requestType, body);

                    return RequestResult.RETRYABLE_FAILURE;
                });
    }

    private boolean isRetryable(int statusCode) {
        return switch (statusCode) {
            case 502, 503, 504 -> true;
            default -> false;
        };
    }

    public void shutdown() {
        logger.info("Shutting down communications...");

        if (webSocket != null && !webSocket.isInputClosed() && !webSocket.isOutputClosed())
            webSocket.sendClose(1000, "MauveList plugin shutting down");
        if (healthCheck != null) healthCheck.cancel(false);
        scheduler.shutdown();
        saveQueue();

        logger.info("Communications shutdown complete!");
    }

    private void connectWebSocket() {
        if (webSocketConnecting.compareAndSet(false, true)) {
            String url = baseUrl.replaceFirst("^http", "ws") + "/api/v1/notifications";

            // Check API health status, only notify failure when API healthy
            boolean healthy = healthStatus == HealthStatus.HEALTHY;

            WebSocket.Listener listener = new WebSocket.Listener() {

                private final StringBuilder textBuffer = new StringBuilder();

                @Override
                public void onOpen(WebSocket webSocket) {
                    ClientCommunicationManager.this.webSocket = webSocket;
                    lastWebSocketPing = Instant.now();
                    lastWebSocketResponse = Instant.now();

                    logger.info("Connected to MauveList API WebSocket!");

                    webSocket.request(1);
                }

                @Override
                public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                    lastWebSocketResponse = Instant.now();

                    // Build message
                    textBuffer.append(data);

                    // Process complete message
                    if (last) {
                        try {
                            WebSocketNotification notification = mapper.readValue(textBuffer.toString(), WebSocketNotification.class);

                            switch (notification.notificationType()) {
                                case CHANGES_AVAILABLE:
                                    logger.info("MauveList API notified changes are available!");
                                    synchronize();
                                    break;

                                case IMPORT:
                                    UUID importID = mapper.convertValue(notification.body(), UUID.class);

                                    if (importID == null) {
                                        logger.warning("Import notification is missing an import ID!");
                                        break;
                                    }

                                    logger.info("MauveList API notified import initialized! Import ID: " + importID);

                                    if (importHandler != null) {
                                        try {
                                            importHandler.accept(importID);
                                        }
                                        catch (RuntimeException e) {
                                            logger.log(Level.WARNING, "Failed to handle import: " + importID, e);
                                        }
                                    }

                                    break;
                            }
                        }
                        catch (JsonProcessingException e) {
                            logger.warning("Error parsing WebSocket JSON: " + e.getMessage());
                        }
                        finally {
                            textBuffer.setLength(0);
                        }
                    }

                    webSocket.request(1);

                    return null;
                }

                @Override
                public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                    logger.warning("MauveList API WebSocket disconnected: " + statusCode + " " + reason);

                    if (ClientCommunicationManager.this.webSocket == webSocket) {
                        ClientCommunicationManager.this.webSocket = null;
                    }

                    return null;
                }

                @Override
                public void onError(WebSocket webSocket, Throwable error) {
                    if (healthy) logger.warning("MauveList API WebSocket error: " + error.getMessage());

                    if (ClientCommunicationManager.this.webSocket == webSocket) {
                        ClientCommunicationManager.this.webSocket = null;
                    }
                }

                @Override
                public CompletionStage<?> onPong(WebSocket webSocket, ByteBuffer data) {
                    lastWebSocketResponse = Instant.now();

                    webSocket.request(1);

                    return null;
                }
            };

            httpClient.newWebSocketBuilder()
                    .header("X-Client-ID", clientID)
                    .header("X-Client-Type", clientType.name())
                    .buildAsync(URI.create(url), listener)
                    .whenComplete((result, error) -> {
                        webSocketConnecting.set(false);

                        if (error != null && healthy) {
                            logger.warning("MauveList API WebSocket error: " + error.getMessage());
                        }
                    });
        }
    }

    public boolean webSocketPing() {
        // No connected WebSocket
        if (webSocket == null || webSocket.isInputClosed() || webSocket.isOutputClosed()) {
            connectWebSocket();
            return false;
        }

        // Only ping every 15 seconds
        if (Duration.between(lastWebSocketPing, Instant.now()).getSeconds() >= 15) {
            lastWebSocketPing = Instant.now();

            webSocket.sendPing(ByteBuffer.wrap(new byte[]{1}));
        }

        return Duration.between(lastWebSocketResponse, Instant.now()).getSeconds() < 30;
    }

    public void setImportHandler(Consumer<UUID> importHandler) {
        this.importHandler = importHandler;
    }
}

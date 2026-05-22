package com.stress.stress_monitor.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stress.stress_monitor.model.SensorReading;
import com.stress.stress_monitor.model.Session;
import com.stress.stress_monitor.model.User;
import com.stress.stress_monitor.service.SensorService;
import jakarta.annotation.PreDestroy;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.WebSocketConnectionManager;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.*;

@Component
@EnableScheduling
public class ArduinoWebSocketClient extends TextWebSocketHandler {

    private final SensorService sensorService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String ARDUINO_WS_URL = "ws://172.20.10.10:81";
    private WebSocketConnectionManager manager;
    private boolean isConnected = false;

    // Sliding windows for IQR filtering
    private final List<Integer> bpmWindow = new LinkedList<>();
    private final List<Integer> gsrWindow = new LinkedList<>();
    private static final int WINDOW_SIZE = 10;

    // Global static state (set by controller)
    private static int currentLabel = -1;
    private static boolean recording = false;
    private static User currentUser = null;
    private static Session currentSession = null;

    public ArduinoWebSocketClient(SensorService sensorService) {
        this.sensorService = sensorService;
    }

    // Static setters
    public static void setLabel(int label) { currentLabel = label; }
    public static void setRecording(boolean rec) { recording = rec; }
    public static void setCurrentUser(User user) { currentUser = user; }
    public static void setCurrentSession(Session session) { currentSession = session; }

    @EventListener(ApplicationReadyEvent.class)
    public void onStartup() {
        connect();
    }

    private void connect() {
        try {
            StandardWebSocketClient client = new StandardWebSocketClient();
            manager = new WebSocketConnectionManager(client, this, ARDUINO_WS_URL);
            manager.setAutoStartup(true);
            manager.start();
            isConnected = true;
            System.out.println("[WS] Connected to Arduino: " + ARDUINO_WS_URL);
        } catch (Exception e) {
            isConnected = false;
            System.err.println("[WS] Connection failed: " + e.getMessage());
        }
    }

    @PreDestroy
    public void onShutdown() {
        if (manager != null) {
            manager.stop();
        }
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        isConnected = true;
        System.out.println("[WS] Connection established");
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) {
        System.err.println("[WS] Transport error: " + exception.getMessage());
        isConnected = false;
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, org.springframework.web.socket.CloseStatus status) {
        System.out.println("[WS] Connection closed: " + status);
        isConnected = false;
    }

    // Auto-reconnect every 10 seconds if connection lost
    @Scheduled(fixedDelay = 10000)
    public void reconnectIfNeeded() {
        if (!isConnected) {
            System.out.println("[WS] Attempting reconnect...");
            connect();
        }
    }
    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            JsonNode json = objectMapper.readTree(message.getPayload());

            int rawBpm = json.get("bpm").asInt();
            int ibi    = json.has("ibi") ? json.get("ibi").asInt() : 0;
            int rawGsr = json.get("gsr").asInt();
            float temp = (float) json.get("temp").asDouble();
            boolean finger = json.get("finger").asBoolean();

            System.out.printf("[WS] BPM:%d GSR:%d Finger:%s Recording:%s%n",
                    rawBpm, rawGsr, finger, recording);

            // Procesare ferestre doar când există date valide (pentru eventuale statistici)
            if (finger && rawBpm > 0) {
                updateWindow(bpmWindow, rawBpm);
                updateWindow(gsrWindow, rawGsr);

                // Log explicit că datele sunt pregătite pentru frontend
                System.out.printf("[WS-DATA] Valid - BPM:%d GSR:%d Temp:%.1f - ready for frontend capture%n",
                        rawBpm, rawGsr, temp);
            }
        } catch (Exception e) {
            System.err.println("[WS] Error processing message: " + e.getMessage());
        }
    }

    private void updateWindow(List<Integer> window, int val) {
        window.add(val);
        if (window.size() > WINDOW_SIZE) {
            window.remove(0);
        }
    }

    private int calculateIQRMean(List<Integer> window) {
        if (window.size() < 4) {
            return window.get(window.size() - 1);
        }
        List<Integer> sorted = new ArrayList<>(window);
        Collections.sort(sorted);
        int n = sorted.size();
        int q1 = sorted.get(n / 4);
        int q3 = sorted.get((3 * n) / 4);
        int iqr = q3 - q1;
        double lower = q1 - 1.5 * iqr;
        double upper = q3 + 1.5 * iqr;
        return (int) window.stream()
                .filter(v -> v >= lower && v <= upper)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(window.get(window.size() - 1));
    }
}
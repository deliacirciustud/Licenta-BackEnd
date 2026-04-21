package com.stress.stress_monitor.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.stress.stress_monitor.model.SensorReading;
import com.stress.stress_monitor.model.Session;
import com.stress.stress_monitor.model.User;
import com.stress.stress_monitor.service.SensorService;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.WebSocketConnectionManager;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.util.*;

@Component
public class ArduinoWebSocketClient extends TextWebSocketHandler {

    private final SensorService sensorService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String ARDUINO_WS_URL = "ws://172.20.10.10:81";

    private final List<Integer> bpmWindow = new LinkedList<>();
    private final List<Integer> gsrWindow = new LinkedList<>();
    private static final int WINDOW_SIZE = 10;

    private static int currentLabel = -1;
    private static boolean recording = false;
    private static User currentUser = null;
    private static Session currentSession = null;

    public ArduinoWebSocketClient(SensorService sensorService) {
        this.sensorService = sensorService;
    }

    public static void setLabel(int label) { currentLabel = label; }
    public static void setRecording(boolean rec) { recording = rec; }
    public static void setCurrentUser(User user) { currentUser = user; }
    public static void setCurrentSession(Session session) { currentSession = session; }

    @EventListener(ApplicationReadyEvent.class)
    public void connect() {
        try {
            StandardWebSocketClient client = new StandardWebSocketClient();
            WebSocketConnectionManager manager = new WebSocketConnectionManager(
                    client, this, ARDUINO_WS_URL
            );
            manager.setAutoStartup(true);
            manager.start();
            System.out.println("[WS] Conectat la Arduino: " + ARDUINO_WS_URL);
        } catch (Exception e) {
            System.out.println("[WS] Eroare conexiune: " + e.getMessage());
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            JsonNode json = objectMapper.readTree(message.getPayload());

            int rawBpm     = json.get("bpm").asInt();
            int ibi        = json.has("ibi") ? json.get("ibi").asInt() : 0;
            int rawGsr     = json.get("gsr").asInt();
            float temp     = (float) json.get("temp").asDouble();
            boolean finger = json.get("finger").asBoolean();

            if (recording && finger && rawBpm > 0) {

                updateWindow(bpmWindow, rawBpm);
                updateWindow(gsrWindow, rawGsr);

                int filteredBpm = calculateIQRMean(bpmWindow);
                int filteredGsr = calculateIQRMean(gsrWindow);

                SensorReading reading = new SensorReading();
                reading.setBpm(filteredBpm);
                reading.setIbi(ibi);
                reading.setGsr(filteredGsr);
                reading.setTemp(temp);
                reading.setFinger(finger);
                reading.setLabel(currentLabel);
                reading.setUser(currentUser);
                reading.setSession(currentSession);

                sensorService.save(reading);

                System.out.println("[DB-SAVE] BPM:" + filteredBpm +
                        " GSR:" + filteredGsr +
                        " User:" + (currentUser != null ? currentUser.getUsername() : "null") +
                        " Label:" + currentLabel);
            }

        } catch (Exception e) {
            System.out.println("[WS] Eroare: " + e.getMessage());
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

        double lowerBound = q1 - 1.5 * iqr;
        double upperBound = q3 + 1.5 * iqr;

        return (int) window.stream()
                .filter(v -> v >= lowerBound && v <= upperBound)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(window.get(window.size() - 1));
    }
}
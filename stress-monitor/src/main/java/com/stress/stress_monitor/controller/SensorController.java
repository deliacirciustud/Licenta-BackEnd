package com.stress.stress_monitor.controller;

import com.stress.stress_monitor.model.SensorReadingRequest;
import com.stress.stress_monitor.model.SensorReading;
import com.stress.stress_monitor.model.Session;
import com.stress.stress_monitor.model.User;
import com.stress.stress_monitor.service.SensorService;
import com.stress.stress_monitor.service.SessionService;
import com.stress.stress_monitor.service.StressScoreCalculatorService;
import com.stress.stress_monitor.service.UserService;
import com.stress.stress_monitor.service.MlPredictionService;
import com.stress.stress_monitor.websocket.ArduinoWebSocketClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sensor")
@CrossOrigin(origins = "*")
public class SensorController {

    private final SensorService sensorService;
    private final UserService userService;
    private final SessionService sessionService;
    private final StressScoreCalculatorService stressScoreCalculatorService;
    private final MlPredictionService mlPredictionService;

    public SensorController(SensorService sensorService,
                            UserService userService,
                            SessionService sessionService,
                            StressScoreCalculatorService stressScoreCalculatorService,
                            MlPredictionService mlPredictionService) {
        this.sensorService = sensorService;
        this.userService = userService;
        this.sessionService = sessionService;
        this.stressScoreCalculatorService = stressScoreCalculatorService;
        this.mlPredictionService = mlPredictionService;
    }

    @PostMapping("/save")
    public ResponseEntity<?> saveReading(@RequestBody SensorReadingRequest request) {
        User user = userService.findById(request.getUserId())
                .orElseThrow(() -> new RuntimeException("User not found"));
        Session session = sessionService.getSessionById(request.getSessionId())
                .orElseThrow(() -> new RuntimeException("Session not found"));

        SensorReading reading = new SensorReading();
        reading.setBpm(request.getBpm());
        reading.setIbi(request.getIbi());
        reading.setGsr(request.getGsr());
        reading.setTemp(request.getTemp());
        reading.setFinger(request.isFinger());
        reading.setLabel(request.getLabel());
        reading.setUser(user);
        reading.setSession(session);
        reading.setTimestamp(LocalDateTime.now());

        // ----- Obține scorul ML (0-100) -----
        if (request.getStressScore() != null) {
            reading.setStressScore(request.getStressScore());
        } else {
            List<Number> features = List.of(request.getBpm(), request.getIbi(), request.getGsr(), request.getTemp());
            Integer mlScore = mlPredictionService.getStressScore(user.getId(), features);
            int finalStressScore;
            if (mlScore != null) {
                finalStressScore = mlScore;
            } else {
                double raw = stressScoreCalculatorService.computeRawStressScore(request.getBpm(), request.getGsr());
                finalStressScore = stressScoreCalculatorService.computeSmoothedStressScore(user.getId(), raw);
            }
            reading.setStressScore(finalStressScore);
        }
        // -----------------------------------

        sensorService.save(reading);
        return ResponseEntity.ok().build();
    }
    @GetMapping("/all")
    public ResponseEntity<List<SensorReading>> getAll() {
        return ResponseEntity.ok(sensorService.getAll());
    }

    @GetMapping("/export")
    public ResponseEntity<String> exportCsv() {
        List<SensorReading> all = sensorService.getAll();
        StringBuilder csv = new StringBuilder("timestamp,bpm,ibi,gsr,temp,finger,label\n");
        for (SensorReading r : all) {
            csv.append(r.getTimestamp()).append(",")
                    .append(r.getBpm()).append(",")
                    .append(r.getIbi()).append(",")
                    .append(r.getGsr()).append(",")
                    .append(r.getTemp()).append(",")
                    .append(r.isFinger()).append(",")
                    .append(r.getLabel()).append("\n");
        }
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=date_senzori.csv")
                .body(csv.toString());
    }

    @PostMapping("/sesiune/start")
    public ResponseEntity<String> startSesiune(
            @RequestParam int label,
            @RequestParam Long userId) {

        User user = userService.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Session session = sessionService.startSession(user, "COLECTARE", label);

        // Set static state for the WebSocket client
        ArduinoWebSocketClient.setLabel(label);
        ArduinoWebSocketClient.setCurrentUser(user);
        ArduinoWebSocketClient.setCurrentSession(session);
        ArduinoWebSocketClient.setRecording(true);

        String tip = label == 0 ? "RELAXAT" : (label == 1 ? "STRESAT" : "LIBER");
        // Return format that includes SessionId (frontend will extract the first number)
        return ResponseEntity.ok("Sesiune pornita: " + tip +
                " | User: " + user.getUsername() +
                " | SessionId: " + session.getId());
    }

    @PostMapping("/sesiune/stop")
    public ResponseEntity<String> stopSesiune(@RequestParam Long sessionId) {
        sessionService.stopSession(sessionId);
        ArduinoWebSocketClient.setRecording(false);
        return ResponseEntity.ok("Sesiune oprita");
    }@PostMapping("/predict/stress")
    public ResponseEntity<?> predictStress(@RequestBody Map<String, Object> body) {
        Long userId = Long.valueOf(body.get("userId").toString());
        List<Number> features = (List<Number>) body.get("features");

        RestTemplate restTemplate = new RestTemplate();
        Map<String, Object> pythonRequest = Map.of(
                "userId", userId,
                "features", features
        );

        Map<String, Object> pythonResponse = restTemplate.postForObject(
                "http://localhost:5000/predict", pythonRequest, Map.class
        );

        // 🔥 Asigură-te că răspunsul conține stress_score
        if (pythonResponse != null && pythonResponse.containsKey("stress_probability")) {
            double proba = ((Number) pythonResponse.get("stress_probability")).doubleValue();
            int stressScore = (int) Math.round(proba * 100);
            pythonResponse.put("stress_score", stressScore);
        } else if (pythonResponse == null) {
            pythonResponse = new HashMap<>();
        }

        return ResponseEntity.ok(pythonResponse);
    }
    @GetMapping("/history")
    public ResponseEntity<?> getHistory(@RequestParam Long userId) {
        User user = userService.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<SensorReading> readings = sensorService.getLastReadings(user, 10);

        List<Map<String, Object>> result = readings.stream().map(r -> {
            Map<String, Object> map = new HashMap<>();
            map.put("timestamp", r.getTimestamp());
            map.put("bpm", r.getBpm());
            map.put("ibi", r.getIbi());
            map.put("gsr", r.getGsr());
            map.put("temp", r.getTemp());
            map.put("stressScore", r.getStressScore());
            return map;
        }).collect(java.util.stream.Collectors.toList());

        return ResponseEntity.ok(result);
    }

}
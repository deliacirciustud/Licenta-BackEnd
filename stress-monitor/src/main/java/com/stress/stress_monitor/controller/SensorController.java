package com.stress.stress_monitor.controller;

import com.stress.stress_monitor.model.SensorReading;
import com.stress.stress_monitor.model.Session;
import com.stress.stress_monitor.model.User;
import com.stress.stress_monitor.service.SensorService;
import com.stress.stress_monitor.service.SessionService;
import com.stress.stress_monitor.service.UserService;
import com.stress.stress_monitor.websocket.ArduinoWebSocketClient;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sensor")
@CrossOrigin(origins = "*")
public class SensorController {

    private final SensorService sensorService;
    private final UserService userService;
    private final SessionService sessionService;

    public SensorController(SensorService sensorService,
                            UserService userService,
                            SessionService sessionService) {
        this.sensorService = sensorService;
        this.userService = userService;
        this.sessionService = sessionService;
    }

    @PostMapping("/save")
    public ResponseEntity<SensorReading> save(@RequestBody SensorReading reading) {
        return ResponseEntity.ok(sensorService.save(reading));
    }

    @GetMapping("/all")
    public ResponseEntity<List<SensorReading>> getAll() {
        return ResponseEntity.ok(sensorService.getAll());
    }

    @GetMapping("/export")
    public ResponseEntity<String> exportCsv() {
        List<SensorReading> all = sensorService.getAll();
        StringBuilder csv = new StringBuilder();
        csv.append("timestamp,bpm,ibi,gsr,temp,finger,label\n");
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
                .orElseThrow(() -> new RuntimeException("User negasit"));

        Session session = sessionService.startSession(user, "COLECTARE", label);

        ArduinoWebSocketClient.setLabel(label);
        ArduinoWebSocketClient.setCurrentUser(user);
        ArduinoWebSocketClient.setCurrentSession(session);
        ArduinoWebSocketClient.setRecording(true);

        String tip = label == 0 ? "RELAXAT" : "STRESAT";
        return ResponseEntity.ok("Sesiune pornita: " + tip +
                " | User: " + user.getUsername() +
                " | SessionId: " + session.getId());
    }

    @PostMapping("/sesiune/stop")
    public ResponseEntity<String> stopSesiune(@RequestParam Long sessionId) {
        sessionService.stopSession(sessionId);
        ArduinoWebSocketClient.setRecording(false);
        return ResponseEntity.ok("Sesiune oprita");
    }
}
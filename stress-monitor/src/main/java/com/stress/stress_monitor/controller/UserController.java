package com.stress.stress_monitor.controller;

import com.stress.stress_monitor.model.User;
import com.stress.stress_monitor.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
@CrossOrigin(origins = "*")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        try {
            User user = userService.register(body.get("username"), body.get("password"));
            return ResponseEntity.ok(Map.of(
                    "id", user.getId(),
                    "username", user.getUsername()
            ));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body) {
        Optional<User> user = userService.login(body.get("username"), body.get("password"));
        if (user.isPresent()) {
            return ResponseEntity.ok(Map.of(
                    "id", user.get().getId(),
                    "username", user.get().getUsername()
            ));
        }
        return ResponseEntity.status(401).body("Username sau parola gresita");
    }
}
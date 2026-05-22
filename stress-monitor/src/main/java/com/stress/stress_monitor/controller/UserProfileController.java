package com.stress.stress_monitor.controller;

import com.stress.stress_monitor.dto.ProfileUpdateRequest;
import com.stress.stress_monitor.model.User;
import com.stress.stress_monitor.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
@CrossOrigin(origins = "*")
public class UserProfileController {

    private final UserService userService;

    public UserProfileController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<?> getProfile(@PathVariable Long userId) {
        try {
            User user = userService.getUserById(userId);

            // Map.of() nu acceptă null — folosim HashMap
            Map<String, Object> response = new HashMap<>();
            response.put("id", user.getId());
            response.put("username", user.getUsername());
            response.put("name", user.getName() != null ? user.getName() : user.getUsername());
            response.put("email", user.getEmail() != null ? user.getEmail() : "");
            response.put("age", user.getAge());
            response.put("weight", user.getWeight());
            response.put("height", user.getHeight());
            response.put("gender", user.getGender());
            response.put("avatarUrl", user.getAvatarUrl());

            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/{userId}/profile")
    public ResponseEntity<?> updateProfile(@PathVariable Long userId,
                                           @RequestBody ProfileUpdateRequest request) {
        try {
            userService.updateProfile(userId, request);
            return ResponseEntity.ok(Map.of("message", "Profile updated successfully"));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/{userId}/avatar")
    public ResponseEntity<?> updateAvatar(@PathVariable Long userId,
                                          @RequestBody Map<String, String> body) {
        try {
            String avatarUrl = body.get("avatarUrl");
            if (avatarUrl == null || avatarUrl.isBlank()) {
                return ResponseEntity.badRequest().body(Map.of("error", "avatarUrl is required"));
            }
            User user = userService.getUserById(userId);
            user.setAvatarUrl(avatarUrl);
            userService.save(user);

            Map<String, Object> response = new HashMap<>();
            response.put("avatarUrl", user.getAvatarUrl());
            return ResponseEntity.ok(response);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }
}
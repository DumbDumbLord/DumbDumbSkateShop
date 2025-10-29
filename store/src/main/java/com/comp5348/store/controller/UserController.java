package com.comp5348.store.controller;

import com.comp5348.store.dto.UserRequest;
import com.comp5348.store.service.UserService;
import lombok.AllArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
@AllArgsConstructor
public class UserController {

    private UserService userService;

    @PostMapping("/register")
    public ResponseEntity<Void> Register(@RequestBody UserRequest request) {
        userService.register(request);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> Login(@RequestBody UserRequest request) {
        return ResponseEntity.ok(userService.login(request));
    }

    @GetMapping("/information")
    public ResponseEntity<Map<String, String>> getUserInformation() {
        return ResponseEntity.ok(userService.getUserInformation());
    }
}

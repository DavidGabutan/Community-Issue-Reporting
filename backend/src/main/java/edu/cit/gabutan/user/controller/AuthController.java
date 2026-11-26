package edu.cit.gabutan.user.controller;

import edu.cit.gabutan.user.dto.AuthResponse;
import edu.cit.gabutan.user.dto.LoginRequest;
import edu.cit.gabutan.user.dto.LoginResponse;
import edu.cit.gabutan.user.dto.RegisterRequest;
import edu.cit.gabutan.user.service.UserService;

import jakarta.validation.Valid;
import edu.cit.gabutan.user.dto.UserProfileResponse;
import java.security.Principal;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;

    public AuthController(UserService userService) {
        this.userService = userService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request) {

        AuthResponse response = userService.register(request);

        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> login(
            @Valid @RequestBody LoginRequest request) {

        LoginResponse response = userService.login(request);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getProfile(Principal principal) {
    return ResponseEntity.ok(userService.getProfile(principal.getName()));
    }
}
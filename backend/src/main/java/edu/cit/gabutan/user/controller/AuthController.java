package edu.cit.gabutan.user.controller;

import edu.cit.gabutan.user.dto.AuthResponse;
import edu.cit.gabutan.user.dto.LoginRequest;
import edu.cit.gabutan.user.dto.LoginResponse;
import edu.cit.gabutan.user.dto.RegisterRequest;
import edu.cit.gabutan.user.service.UserService;
import edu.cit.gabutan.user.dto.UpdateProfileRequest;
import edu.cit.gabutan.user.dto.ChangePasswordRequest;
import edu.cit.gabutan.user.dto.ForgotPasswordRequest;
import edu.cit.gabutan.user.dto.ResetPasswordRequest;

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

    @PutMapping("/me")
    public ResponseEntity<UserProfileResponse> updateProfile(
        Principal principal,
        @Valid @RequestBody UpdateProfileRequest request) {
    return ResponseEntity.ok(
        userService.updateProfile(principal.getName(), request));
    }

    @PutMapping("/change-password")
    public ResponseEntity<String> changePassword(
        Principal principal,
        @Valid @RequestBody ChangePasswordRequest request) {
    userService.changePassword(principal.getName(), request);

        return ResponseEntity.ok("Password changed successfully.");
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(
        @Valid @RequestBody ForgotPasswordRequest request) {
    userService.forgotPassword(request);

    return ResponseEntity.ok("If an account exists for that email, a password reset link will be sent.");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(
        @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(request);

    return ResponseEntity.ok("Password reset successfully. You may now log in.");
    }



}
package edu.cit.gabutan.user.service;

import edu.cit.gabutan.common.error.ResourceNotFoundException;
import edu.cit.gabutan.common.error.ConflictException;
import org.springframework.security.authentication.BadCredentialsException;
import edu.cit.gabutan.user.dto.AuthResponse;
import edu.cit.gabutan.user.dto.LoginRequest;
import edu.cit.gabutan.user.dto.LoginResponse;
import edu.cit.gabutan.user.dto.RegisterRequest;
import edu.cit.gabutan.user.entity.User;
import edu.cit.gabutan.user.entity.UserRole;
import edu.cit.gabutan.user.repository.UserRepository;
import edu.cit.gabutan.user.dto.UserProfileResponse;
import edu.cit.gabutan.user.dto.UpdateProfileRequest;
import edu.cit.gabutan.user.dto.ChangePasswordRequest;

import edu.cit.gabutan.user.dto.ForgotPasswordRequest;
import edu.cit.gabutan.user.dto.ResetPasswordRequest;
import edu.cit.gabutan.user.entity.PasswordResetToken;
import edu.cit.gabutan.user.repository.PasswordResetTokenRepository;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;

    private final SecureRandom secureRandom = new SecureRandom();

    @Value("${app.frontend-url:http://localhost:5173}")
    private String frontendUrl;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public UserService(
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        JwtService jwtService,
        PasswordResetTokenRepository passwordResetTokenRepository,
        EmailService emailService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailService = emailService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {

        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw new ConflictException(
                "An account with this email already exists."
            );
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRole(UserRole.RESIDENT);

        User savedUser = userRepository.save(user);

        return new AuthResponse(
            savedUser.getId(),
            savedUser.getFullName(),
            savedUser.getEmail(),
            savedUser.getRole(),
            "Account created successfully."
        );
    }

    public LoginResponse login(LoginRequest request) {

        String email = request.email().trim().toLowerCase();

        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new BadCredentialsException("Invalid email or password."));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            throw new BadCredentialsException("Invalid email or password.");
        }

        String token = jwtService.generateToken(
            user.getEmail(),
            user.getRole().name()
        );

        return new LoginResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            token,
            "Login successful."
        );
    }

    public UserProfileResponse getProfile(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        return new UserProfileResponse(
            user.getId(),
            user.getFullName(),
            user.getEmail(),
            user.getRole()
        );
    }


    @Transactional
    public UserProfileResponse updateProfile(
        String email,
        UpdateProfileRequest request) {
        User user = userRepository.findByEmail(email)
        .orElseThrow(() ->
            new ResourceNotFoundException("User not found.")
        );

        user.setFullName(request.fullName().trim());

        User updatedUser = userRepository.save(user);

        return new UserProfileResponse(
            updatedUser.getId(),
            updatedUser.getFullName(),
            updatedUser.getEmail(),
            updatedUser.getRole()
        );
    }

    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {

        User user = userRepository.findByEmail(email)
        .orElseThrow(() -> new ResourceNotFoundException("User not found."));

    if (!passwordEncoder.matches(request.currentPassword(), user.getPassword())) {
        throw new IllegalArgumentException("Current password is incorrect.");
    }

    if (!request.newPassword().equals(request.confirmPassword())) {
        throw new IllegalArgumentException("New passwords do not match.");
    }

    if (passwordEncoder.matches(request.newPassword(), user.getPassword())) {
        throw new IllegalArgumentException("New password must be different from current password.");
    }

        user.setPassword(passwordEncoder.encode(request.newPassword()));

        userRepository.save(user);
    }

    @Transactional
    public void forgotPassword(ForgotPasswordRequest request) {

        String email = request.email().trim().toLowerCase();

    // Always return a generic response to avoid revealing registered emails.
        User user = userRepository.findByEmail(email).orElse(null);

    if (user == null) {
        return;
    }

    // Remove previous reset tokens for this account.
    passwordResetTokenRepository.deleteByEmail(email);

    // Generate a cryptographically secure random token.
    byte[] randomBytes = new byte[32];
    secureRandom.nextBytes(randomBytes);

    String rawToken = Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(randomBytes);

    // Store only the SHA-256 hash.
    String tokenHash = hashResetToken(rawToken);

    PasswordResetToken resetToken = new PasswordResetToken();
    resetToken.setTokenHash(tokenHash);
    resetToken.setEmail(email);
    resetToken.setExpiryDate(LocalDateTime.now().plusMinutes(15));
    resetToken.setUsed(false);

    passwordResetTokenRepository.save(resetToken);

    String resetLink = frontendUrl
        + "/reset-password?token=" + rawToken;

    try {
        emailService.sendPasswordResetEmail(email, resetLink);
    } catch (RuntimeException exception) {
        // Keep the public response generic and remove a token that cannot be delivered.
        log.warn("Password reset email could not be delivered; request was not activated.");
        passwordResetTokenRepository.deleteByEmail(email);
    }
}

    private String hashResetToken(String token) {

    try {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");

        byte[] hash = digest.digest(
            token.getBytes(StandardCharsets.UTF_8)
        );

        return HexFormat.of().formatHex(hash);

    } catch (NoSuchAlgorithmException exception) {
        throw new IllegalStateException(
            "Unable to process password reset token.",
            exception
        );
    }

    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {

    // Check password confirmation.
    if (!request.newPassword().equals(request.confirmPassword())) {
        throw new IllegalArgumentException(
            "New passwords do not match."
        );
    }

    // Hash the submitted token to find its database record.
    String tokenHash = hashResetToken(request.token());

    PasswordResetToken resetToken = passwordResetTokenRepository
        .findByTokenHash(tokenHash)
        .orElseThrow(() -> new IllegalArgumentException(
            "Invalid or expired password reset link."
        ));

    // Reject previously used tokens.
    if (resetToken.isUsed()) {
        throw new IllegalArgumentException(
            "This password reset link has already been used."
        );
    }

    // Reject expired tokens.
    if (!resetToken.getExpiryDate().isAfter(LocalDateTime.now())) {
        throw new IllegalArgumentException(
            "This password reset link has expired."
        );
    }

    // Find the account associated with the reset token.
        User user = userRepository.findByEmail(resetToken.getEmail())
        .orElseThrow(() -> new IllegalArgumentException(
            "Invalid or expired password reset link."
        ));

    // Hash and save the new password.
        user.setPassword(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);

    // Mark the reset token as used.
        resetToken.setUsed(true);
        passwordResetTokenRepository.save(resetToken);
    }


}
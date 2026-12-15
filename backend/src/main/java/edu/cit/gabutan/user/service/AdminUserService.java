package edu.cit.gabutan.user.service;

import edu.cit.gabutan.common.error.ResourceNotFoundException;
import edu.cit.gabutan.user.dto.AdminUserResponse;
import edu.cit.gabutan.user.entity.User;
import edu.cit.gabutan.user.entity.UserRole;
import edu.cit.gabutan.user.repository.UserRepository;
import edu.cit.gabutan.user.dto.UpdateUserRoleRequest;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AdminUserService {

    private final UserRepository userRepository;

    public AdminUserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> getAllUsers(String email) {

        User admin = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found."));

        if (admin.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException(
                    "Only administrators can view user accounts.");
        }

        return userRepository.findAll()
                .stream()
                .map(user -> new AdminUserResponse(
                        user.getId(),
                        user.getFullName(),
                        user.getEmail(),
                        user.getRole(),
                        user.getCreatedAt()
                ))
                .toList();
    }
    @Transactional
    public AdminUserResponse updateUserRole(
        String email,
        Long userId,
        UpdateUserRoleRequest request) {

    User admin = userRepository.findByEmail(email)
            .orElseThrow(() ->
                    new ResourceNotFoundException("User not found."));

    if (admin.getRole() != UserRole.ADMIN) {
        throw new AccessDeniedException(
                "Only administrators can manage user roles.");
    }

    User targetUser = userRepository.findById(userId)
            .orElseThrow(() ->
                    new IllegalArgumentException(
                            "Target user not found."));

    targetUser.setRole(request.role());

    User updatedUser = userRepository.save(targetUser);

    return new AdminUserResponse(
            updatedUser.getId(),
            updatedUser.getFullName(),
            updatedUser.getEmail(),
            updatedUser.getRole(),
            updatedUser.getCreatedAt()
        );
    }
}
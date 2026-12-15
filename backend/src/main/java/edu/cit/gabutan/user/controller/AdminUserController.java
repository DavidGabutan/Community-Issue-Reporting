package edu.cit.gabutan.user.controller;

import edu.cit.gabutan.user.dto.AdminUserResponse;
import edu.cit.gabutan.user.service.AdminUserService;
import edu.cit.gabutan.user.dto.UpdateUserRoleRequest;
import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
public class AdminUserController {

    private final AdminUserService adminUserService;

    public AdminUserController(AdminUserService adminUserService) {
        this.adminUserService = adminUserService;
    }

    @GetMapping
    public ResponseEntity<List<AdminUserResponse>> getAllUsers(
            Principal principal) {

        return ResponseEntity.ok(
                adminUserService.getAllUsers(principal.getName())
        );
    }
    @PutMapping("/{userId}/role")
    public ResponseEntity<AdminUserResponse> updateUserRole(
        @PathVariable Long userId,
        @Valid @RequestBody UpdateUserRoleRequest request,
        Principal principal) {

        AdminUserResponse response =
            adminUserService.updateUserRole(
                    principal.getName(),
                    userId,
                    request
                );

        return ResponseEntity.ok(response);
    }
}
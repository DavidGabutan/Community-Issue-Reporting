package edu.cit.gabutan.category.controller;

import edu.cit.gabutan.category.dto.CategoryRequest;
import edu.cit.gabutan.category.dto.CategoryResponse;
import edu.cit.gabutan.category.dto.CategoryStatusRequest;
import edu.cit.gabutan.category.entity.IssueCategory;
import edu.cit.gabutan.category.service.IssueCategoryService;

import jakarta.validation.Valid;

import java.security.Principal;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/categories")
public class IssueCategoryController {

    private final IssueCategoryService categoryService;

    public IssueCategoryController(IssueCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    // Available categories for report submission
    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getActiveCategories() {
        return ResponseEntity.ok(categoryService.getActiveCategories().stream()
                .map(this::toResponse).toList());
    }

    // Admin: retrieve all categories, including inactive ones
    @GetMapping("/admin")
    public ResponseEntity<List<CategoryResponse>> getAllCategories(
            Principal principal) {

        return ResponseEntity.ok(categoryService.getAllCategories(principal.getName())
                .stream().map(this::toResponse).toList());
    }

    // Admin: create a category
    @PostMapping
    public ResponseEntity<CategoryResponse> createCategory(
            @Valid @RequestBody CategoryRequest request,
            Principal principal) {

        IssueCategory category = categoryService.createCategory(
                principal.getName(),
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(toResponse(category));
    }

    // Admin: edit category details
    @PutMapping("/{categoryId}")
    public ResponseEntity<CategoryResponse> updateCategory(
            @PathVariable Long categoryId,
            @Valid @RequestBody CategoryRequest request,
            Principal principal) {

        return ResponseEntity.ok(toResponse(categoryService.updateCategory(
                principal.getName(), categoryId, request)));
    }

    // Admin: activate or deactivate a category
    @PatchMapping("/{categoryId}/status")
    public ResponseEntity<CategoryResponse> updateCategoryStatus(
            @PathVariable Long categoryId,
            @RequestBody CategoryStatusRequest request,
            Principal principal) {

        return ResponseEntity.ok(toResponse(categoryService.updateCategoryStatus(
                principal.getName(), categoryId, request)));
    }

    private CategoryResponse toResponse(IssueCategory category) {
        return new CategoryResponse(category.getId(), category.getCategoryName(),
                category.getDescription(), category.isActive(), category.getCreatedAt());
    }
}
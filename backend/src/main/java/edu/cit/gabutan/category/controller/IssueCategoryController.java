package edu.cit.gabutan.category.controller;

import edu.cit.gabutan.category.dto.CategoryRequest;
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
    public ResponseEntity<List<IssueCategory>> getActiveCategories() {
        return ResponseEntity.ok(
                categoryService.getActiveCategories()
        );
    }

    // Admin: retrieve all categories, including inactive ones
    @GetMapping("/admin")
    public ResponseEntity<List<IssueCategory>> getAllCategories(
            Principal principal) {

        return ResponseEntity.ok(
                categoryService.getAllCategories(principal.getName())
        );
    }

    // Admin: create a category
    @PostMapping
    public ResponseEntity<IssueCategory> createCategory(
            @Valid @RequestBody CategoryRequest request,
            Principal principal) {

        IssueCategory category = categoryService.createCategory(
                principal.getName(),
                request
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(category);
    }

    // Admin: edit category details
    @PutMapping("/{categoryId}")
    public ResponseEntity<IssueCategory> updateCategory(
            @PathVariable Long categoryId,
            @Valid @RequestBody CategoryRequest request,
            Principal principal) {

        return ResponseEntity.ok(
                categoryService.updateCategory(
                        principal.getName(),
                        categoryId,
                        request
                )
        );
    }

    // Admin: activate or deactivate a category
    @PatchMapping("/{categoryId}/status")
    public ResponseEntity<IssueCategory> updateCategoryStatus(
            @PathVariable Long categoryId,
            @RequestBody CategoryStatusRequest request,
            Principal principal) {

        return ResponseEntity.ok(
                categoryService.updateCategoryStatus(
                        principal.getName(),
                        categoryId,
                        request
                )
        );
    }
}
package edu.cit.gabutan.category.service;

import edu.cit.gabutan.common.error.ResourceNotFoundException;
import edu.cit.gabutan.common.error.ConflictException;
import edu.cit.gabutan.category.dto.CategoryRequest;
import edu.cit.gabutan.category.entity.IssueCategory;
import edu.cit.gabutan.category.repository.IssueCategoryRepository;
import edu.cit.gabutan.category.dto.CategoryStatusRequest;

import edu.cit.gabutan.user.entity.User;
import edu.cit.gabutan.user.entity.UserRole;
import edu.cit.gabutan.user.repository.UserRepository;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class IssueCategoryService {

    private final IssueCategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public IssueCategoryService(
            IssueCategoryRepository categoryRepository,
            UserRepository userRepository) {

        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    // Existing endpoint: active categories only
    @Transactional(readOnly = true)
    public List<IssueCategory> getActiveCategories() {
        return categoryRepository.findByActiveTrueOrderByCategoryNameAsc();
    }

    // Admin: view all categories
    @Transactional(readOnly = true)
    public List<IssueCategory> getAllCategories(String email) {

        requireAdmin(email);

        return categoryRepository.findAllByOrderByCategoryNameAsc();
    }

    // Admin: create a category
    @Transactional
    public IssueCategory createCategory(
            String email,
            CategoryRequest request) {

        requireAdmin(email);

        String categoryName = request.categoryName().trim();

        if (categoryRepository.existsByCategoryNameIgnoreCase(categoryName)) {
            throw new ConflictException(
                    "A category with this name already exists."
            );
        }

        IssueCategory category = new IssueCategory();

        category.setCategoryName(categoryName);
        category.setDescription(
                request.description() == null
                        ? null
                        : request.description().trim()
        );
        category.setActive(true);

        return categoryRepository.save(category);
    }

    // Admin: edit category details
    @Transactional
    public IssueCategory updateCategory(
            String email,
            Long categoryId,
            CategoryRequest request) {

        requireAdmin(email);

        IssueCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found."));

        String categoryName = request.categoryName().trim();

        if (categoryRepository
                .existsByCategoryNameIgnoreCaseAndIdNot(
                        categoryName,
                        categoryId)) {

            throw new ConflictException(
                    "Another category already uses this name."
            );
        }

        category.setCategoryName(categoryName);
        category.setDescription(
                request.description() == null
                        ? null
                        : request.description().trim()
        );

        return categoryRepository.save(category);
    }

    // Admin: activate or deactivate category
    @Transactional
    public IssueCategory updateCategoryStatus(
            String email,
            Long categoryId,
            CategoryStatusRequest request) {

        requireAdmin(email);

        IssueCategory category = categoryRepository.findById(categoryId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found."));

        category.setActive(request.active());

        return categoryRepository.save(category);
    }

    // Check whether the authenticated account is an administrator
    private void requireAdmin(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found."));

        if (user.getRole() != UserRole.ADMIN) {
            throw new AccessDeniedException(
                    "Only administrators can manage issue categories."
            );
        }
    }
}
package edu.cit.gabutan.category.repository;

import edu.cit.gabutan.category.entity.IssueCategory;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface IssueCategoryRepository
        extends JpaRepository<IssueCategory, Long> {

    List<IssueCategory> findByActiveTrueOrderByCategoryNameAsc();

    List<IssueCategory> findAllByOrderByCategoryNameAsc();

    boolean existsByCategoryNameIgnoreCase(String categoryName);

    boolean existsByCategoryNameIgnoreCaseAndIdNot(
            String categoryName,
            Long id
    );
}
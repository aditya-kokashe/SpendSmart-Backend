package com.spendsmart.category.repository;

import com.spendsmart.category.entity.Category;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByUserId(Long userId);

    List<Category> findByUserIdAndIsDeletedFalse(Long userId);

    List<Category> findByUserIdAndType(Long userId, String type);

    List<Category> findByUserIdAndTypeAndIsDeletedFalse(Long userId, String type);

    Optional<Category> findByUserIdAndName(Long userId, String name);

    Optional<Category> findByUserIdAndNameIgnoreCaseAndIsDeletedFalse(Long userId, String name);

    @Query("SELECT c FROM Category c WHERE c.id = :categoryId AND c.isDeleted = false")
    Optional<Category> findByIdAndIsDeletedFalse(@Param("categoryId") Long categoryId);

    boolean existsByUserIdAndNameIgnoreCaseAndIsDeletedFalse(Long userId, String name);
}
package com.MrSurenK.SpendCentsBackend.repository;

import com.MrSurenK.SpendCentsBackend.model.Category;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CategoryRepo extends JpaRepository<Category,Long> {
    //JPQL to ensure user only has access to default cats and user created cats
    @Query(value = "Select c from Category c where c.id = :catId and (c.userAccount.id = :userId or c.userAccount is null) and c.isDeleted = false")
    Optional<Category> getValidCat(@Param("userId")Integer userId, @Param("catId")Long catId);

    @Query(value="Select c from Category c where (c.userAccount.id = :userId or c.userAccount is null) and c.isDeleted = false")
    List<Category> getAllValidCats(@Param("userId")Integer userId);

    List<Category> findByUserAccountIdAndNameIgnoreCaseOrderById(Integer userId, String name);
}

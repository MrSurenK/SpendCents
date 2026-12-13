package com.MrSurenK.SpendCentsBackend.service;

import com.MrSurenK.SpendCentsBackend.CustomExceptions.ConflictException;
import com.MrSurenK.SpendCentsBackend.dto.requestDto.EditCatDto;
import com.MrSurenK.SpendCentsBackend.dto.requestDto.NewCatDto;
import com.MrSurenK.SpendCentsBackend.model.Category;
import com.MrSurenK.SpendCentsBackend.model.UserAccount;
import com.MrSurenK.SpendCentsBackend.repository.CategoryRepo;
import com.MrSurenK.SpendCentsBackend.repository.UserAccountRepo;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Objects;

@Service
public class CategoryService {

    private final CategoryRepo categoryRepo;
    private final UserAccountRepo userAccountRepo;

    public CategoryService(CategoryRepo categoryRepo, UserAccountRepo userAccountRepo) {
        this.categoryRepo = categoryRepo;
        this.userAccountRepo = userAccountRepo;
    }

    @Transactional
    public Category createCat(NewCatDto dto, Integer userId) {
        UserAccount owner = lockOwner(userId);
        String name = dto.getName().strip();
        List<Category> matching = categoryRepo.findByUserAccountIdAndNameIgnoreCaseOrderById(userId, name);
        rejectDuplicate(matching, null);

        // Reuse a deleted category only when its historical transaction type matches.
        Category category = matching.stream()
                .filter(cat -> !cat.isSystem() && cat.getTransactionType() == dto.getTransactionType())
                .findFirst()
                .orElseGet(Category::new);
        category.setName(name);
        category.setTransactionType(dto.getTransactionType());
        category.setUserAccount(owner);
        category.setDeleted(false);
        categoryRepo.save(category);
        return category;
    }

    public List<Category> getAllCats(int userId) {
        return categoryRepo.getAllValidCats(userId);
    }

    public Category getCat(int userId, Long catId) {
        return categoryRepo.getValidCat(userId, catId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Category not found."));
    }

    @Transactional
    public Category editCat(EditCatDto dto, int userId, Long catId) {
        lockOwner(userId);
        Category category = getEditableCat(userId, catId);
        if (dto.getName() == null && dto.getTransactionType() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Provide a category name or type.");
        }
        if (dto.getName() != null) {
            String name = dto.getName().strip();
            if (name.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Category name is required.");
            }
            if (!category.getName().equalsIgnoreCase(name)) {
                rejectDuplicate(categoryRepo.findByUserAccountIdAndNameIgnoreCaseOrderById(userId, name), catId);
            }
            category.setName(name);
        }
        if (dto.getTransactionType() != null) {
            category.setTransactionType(dto.getTransactionType());
        }
        return category;
    }

    @Transactional
    public Category softDeleteCat(int userId, Long catId) {
        lockOwner(userId);
        Category category = getEditableCat(userId, catId);
        category.setDeleted(true);
        return category;
    }

    private Category getEditableCat(int userId, Long catId) {
        Category category = getCat(userId, catId);
        if (category.isSystem() || category.getUserAccount() == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "System categories are read-only.");
        }
        return category;
    }

    // Serialize mutations for one account so concurrent requests cannot create duplicates or undo a delete.
    private UserAccount lockOwner(int userId) {
        return userAccountRepo.findForCategoryMutation(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User account not found."));
    }

    private void rejectDuplicate(List<Category> matching, Long currentId) {
        if (matching.stream().anyMatch(cat -> !cat.isDeleted() && !Objects.equals(cat.getId(), currentId))) {
            throw new ConflictException("You already have a category with this name.");
        }
    }
}

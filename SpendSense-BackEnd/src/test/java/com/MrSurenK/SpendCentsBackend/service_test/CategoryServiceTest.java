package com.MrSurenK.SpendCentsBackend.service_test;

import com.MrSurenK.SpendCentsBackend.dto.requestDto.EditCatDto;
import com.MrSurenK.SpendCentsBackend.dto.requestDto.NewCatDto;
import com.MrSurenK.SpendCentsBackend.model.Category;
import com.MrSurenK.SpendCentsBackend.model.TransactionType;
import com.MrSurenK.SpendCentsBackend.model.UserAccount;
import com.MrSurenK.SpendCentsBackend.repository.CategoryRepo;
import com.MrSurenK.SpendCentsBackend.repository.UserAccountRepo;
import com.MrSurenK.SpendCentsBackend.service.CategoryService;
import lombok.extern.slf4j.Slf4j;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@Slf4j
@ExtendWith(MockitoExtension.class)
@DisplayName("Test funcionality of custom category feature")
public class CategoryServiceTest {

    @Mock
    private CategoryRepo categoryRepo;

    @Mock
    private UserAccountRepo userAccountRepo;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    @DisplayName("Test for category creation")
    void addCategory(){
        //Arrange a dto
        NewCatDto dto = new NewCatDto();

        dto.setName("Test_Category");
        dto.setTransactionType(TransactionType.EXPENSE);

        UserAccount user = new UserAccount();
        user.setId(1);

        //Act
        when(userAccountRepo.findForCategoryMutation(user.getId())).thenReturn(Optional.of(user));
        Category newCat = categoryService.createCat(dto, user.getId());

        //Assert
        assertEquals(dto.getName(),newCat.getName());
        assertEquals(dto.getTransactionType(),newCat.getTransactionType());
        assertFalse(newCat.isSystem());
        assertFalse(newCat.isDeleted());
        assertEquals(user, newCat.getUserAccount());


    }

    @Test
    @DisplayName("Edit an existing category")
    void editCategory(){
        EditCatDto dto = new EditCatDto();

        dto.setName("New_Category");
        dto.setTransactionType(TransactionType.EXPENSE);

        int userId = 1;

        Category oldCat = new Category();
        oldCat.setId(100L);
        oldCat.setName("Old_Category");
        oldCat.setTransactionType(TransactionType.INCOME);

        UserAccount owner = new UserAccount();
        owner.setId(userId);
        oldCat.setUserAccount(owner);
        when(userAccountRepo.findForCategoryMutation(userId)).thenReturn(Optional.of(owner));
        when(categoryRepo.getValidCat(userId, oldCat.getId())).thenReturn(Optional.of(oldCat));
        categoryService.editCat(dto, userId, oldCat.getId());

        assertEquals(dto.getName(),oldCat.getName());
        assertEquals(dto.getTransactionType(),oldCat.getTransactionType());
    }

    @Test
    @DisplayName("Delete a user created category")
    void deleteCategory() {

        //Arrange
        Category cat = new Category();
        cat.setDeleted(false);
        cat.setId(1L);

        int userId = 2;


        //Act
        UserAccount owner = new UserAccount();
        owner.setId(userId);
        cat.setUserAccount(owner);
        when(userAccountRepo.findForCategoryMutation(userId)).thenReturn(Optional.of(owner));
        when(categoryRepo.getValidCat(userId, cat.getId())).thenReturn(Optional.of(cat));
        categoryService.softDeleteCat(userId, cat.getId());


        //Assert
        assertTrue(cat.isDeleted());

    }


    @Test
    void refusesToEditOrDeleteSystemCategories() {
        int userId = 2;
        Category system = new Category();
        system.setId(10L);
        system.setName("Salary");
        system.setSystem(true);
        when(userAccountRepo.findForCategoryMutation(userId)).thenReturn(Optional.of(new UserAccount()));
        when(categoryRepo.getValidCat(userId, system.getId())).thenReturn(Optional.of(system));

        EditCatDto dto = new EditCatDto();
        dto.setName("Renamed");
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> categoryService.editCat(dto, userId, system.getId())).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, assertThrows(ResponseStatusException.class,
                () -> categoryService.softDeleteCat(userId, system.getId())).getStatusCode());
        assertEquals("Salary", system.getName());
        assertFalse(system.isDeleted());
    }

    @Test
    void creatingSameNameWithDifferentTypePreservesDeletedCategory() {
        int userId = 2;
        UserAccount owner = new UserAccount();
        owner.setId(userId);
        Category archived = new Category();
        archived.setName("Custom");
        archived.setDeleted(true);
        archived.setTransactionType(TransactionType.INCOME);
        when(userAccountRepo.findForCategoryMutation(userId)).thenReturn(Optional.of(owner));
        when(categoryRepo.findByUserAccountIdAndNameIgnoreCaseOrderById(userId, "Custom"))
                .thenReturn(List.of(archived));

        NewCatDto dto = new NewCatDto();
        dto.setName(" Custom ");
        dto.setTransactionType(TransactionType.EXPENSE);

        Category created = categoryService.createCat(dto, userId);
        assertEquals("Custom", created.getName());
        assertEquals(TransactionType.EXPENSE, created.getTransactionType());
        assertTrue(archived.isDeleted());
        assertEquals(TransactionType.INCOME, archived.getTransactionType());
    }
}

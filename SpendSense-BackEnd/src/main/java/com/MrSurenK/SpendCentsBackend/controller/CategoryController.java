package com.MrSurenK.SpendCentsBackend.controller;

import com.MrSurenK.SpendCentsBackend.dto.requestDto.EditCatDto;
import com.MrSurenK.SpendCentsBackend.dto.requestDto.NewCatDto;
import com.MrSurenK.SpendCentsBackend.dto.responseDto.ApiResponse;
import com.MrSurenK.SpendCentsBackend.dto.responseDto.CategoryResponse;
import com.MrSurenK.SpendCentsBackend.model.Category;
import com.MrSurenK.SpendCentsBackend.model.UserAccount;
import com.MrSurenK.SpendCentsBackend.service.CategoryService;
import com.MrSurenK.SpendCentsBackend.service.SecurityContextService;
import com.MrSurenK.SpendCentsBackend.util.EntityToDtoMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/cat")
public class CategoryController {

    private final CategoryService categoryService;

    private final SecurityContextService securityContextService;


    public CategoryController(CategoryService categoryService, SecurityContextService securityContextService){
        this.categoryService = categoryService;
        this.securityContextService = securityContextService;
    }


    //POST new category
    @PostMapping("/createCat")
    public ResponseEntity<ApiResponse<CategoryResponse>> createCatApi(@Valid @RequestBody NewCatDto dto){
        UserAccount user = securityContextService.getUserFromSecurityContext();
        int userId = user.getId();

        Category newCat = categoryService.createCat(dto, userId);

        CategoryResponse res = EntityToDtoMapper.mapEntityToCatResponseDto(newCat);


        //Send the response to API response
        ApiResponse<CategoryResponse> apiRes = new ApiResponse<>();
        apiRes.setSuccess(true);
        apiRes.setMessage("Successfully created new category");
        apiRes.setData(res);

        return ResponseEntity.ok(apiRes);
    }

    //GET all category created by user and is not deleted
    @GetMapping("/allCategories")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<List<CategoryResponse>>> getAllCatsApi(){
        UserAccount user = securityContextService.getUserFromSecurityContext();
        int userId = user.getId();
        List<Category> allCat= categoryService.getAllCats(userId); //all non deleted cats
        List<CategoryResponse> catRes = new ArrayList<>();
        for (Category category : allCat) {
            catRes.add(EntityToDtoMapper.mapEntityToCatResponseDto(category));
        }

        ApiResponse<List<CategoryResponse>> res = new ApiResponse<>();
        res.setSuccess(true);
        res.setMessage("Retrieved all categories");
        res.setData(catRes);

        return  ResponseEntity.ok(res);
    }


    @GetMapping("/{catId}")
    public ResponseEntity<ApiResponse<CategoryResponse>> getCatApi(@PathVariable Long catId) {
        int userId = securityContextService.getUserFromSecurityContext().getId();
        Category category = categoryService.getCat(userId, catId);
        ApiResponse<CategoryResponse> response = new ApiResponse<>();
        response.setSuccess(true);
        response.setMessage("Retrieved category");
        response.setData(EntityToDtoMapper.mapEntityToCatResponseDto(category));
        return ResponseEntity.ok(response);
    }

    //PATCH category
    @PatchMapping("/editCat/{catId}")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CategoryResponse>> editCatApi(@Valid @RequestBody EditCatDto dto, @PathVariable Long catId){
        UserAccount user = securityContextService.getUserFromSecurityContext();
        int userId = user.getId();

        Category editedCat = categoryService.editCat(dto,userId,catId);

        CategoryResponse res = EntityToDtoMapper.mapEntityToCatResponseDto(editedCat);

        ApiResponse<CategoryResponse> apiRes = new ApiResponse<>();

        apiRes.setSuccess(true);
        apiRes.setMessage("Category changes saved");
        apiRes.setData(res);

        return ResponseEntity.ok(apiRes);
    }

    //Soft delete
    @RequestMapping(path = "/deleteCat/{catId}", method = {RequestMethod.DELETE, RequestMethod.PATCH})
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<ApiResponse<CategoryResponse>> deleteCatApi(@PathVariable Long catId) {
        UserAccount user = securityContextService.getUserFromSecurityContext();
        int userId = user.getId();

        Category deleteThisCat = categoryService.softDeleteCat(userId, catId);

        CategoryResponse res = EntityToDtoMapper.mapEntityToCatResponseDto(deleteThisCat);

        ApiResponse<CategoryResponse> apiResponse = new ApiResponse<>();

        apiResponse.setSuccess(true);
        apiResponse.setMessage("Category deleted");
        apiResponse.setData(res);

        return ResponseEntity.ok(apiResponse);
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, String>> handleCategoryStatus(ResponseStatusException exception) {
        return ResponseEntity.status(exception.getStatusCode()).body(Map.of("message", exception.getReason()));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> handleInvalidCategoryBody() {
        return ResponseEntity.badRequest().body(Map.of("message", "Provide valid category details. Type must be income or expense."));
    }
}

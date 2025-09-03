package com.phegon.category.service;

import com.phegon.category.dto.CategoryDTO;
import com.phegon.category.entity.Category;
import com.phegon.category.repo.CategoryRepository;
import com.phegon.exceptions.NotFoundException;
import com.phegon.response.Response;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final ModelMapper modelMapper;




    // Inside your CategoryServiceImpl class

    @Override
    public Response<?> createCategory(CategoryDTO categoryDTO) {

        System.out.println("Inside creatre cateory");
        System.out.println(String.valueOf(categoryDTO));
        // Check if a category with the same name already exists
        if (categoryRepository.findByName(categoryDTO.getName()).isPresent()) {
            throw new NotFoundException("Category with name " + categoryDTO.getName() + " already exists");
        }

        // Convert DTO to entity
        Category category = modelMapper.map(categoryDTO, Category.class);

        // If a parentId is provided, find the parent category and set it
        if (categoryDTO.getParentId() != null) {
            Category parent = categoryRepository.findById(categoryDTO.getParentId())
                    .orElseThrow(() -> new NotFoundException("Parent category not found with ID: " + categoryDTO.getParentId()));
            category.setParent(parent);
        }

        // Save the category
        categoryRepository.save(category);

        return Response.<CategoryDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Category created successfully")
                .build();
    }

    @Override
    public Response<?> updateCategory(CategoryDTO categoryDTO) {
        // Find the category by ID
        Category category = categoryRepository.findById(categoryDTO.getId())
                .orElseThrow(() -> new NotFoundException("Category not found"));

        // Update the category name and description only if they are not null
        if (categoryDTO.getName() != null) {
            category.setName(categoryDTO.getName());
        }

        if (categoryDTO.getDescription() != null) {
            category.setDescription(categoryDTO.getDescription());
        }

        // Save the updated category
        categoryRepository.save(category);

        // Convert the updated entity back to DTO
        return Response.<CategoryDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Category updated successfully")
                .build();
    }


    @Override
    public Response<CategoryDTO> getCategoryById(Long id) {
        // Find the category by ID
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found with ID: " + id));

        // Convert the entity to DTO
        return Response.<CategoryDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Category retrieved successfully")
                .data(modelMapper.map(category, CategoryDTO.class))
                .build();
    }

    @Override
    public Response<List<CategoryDTO>> getAllCategories() {
        // Fetch all categories
        List<Category> categories = categoryRepository.findAll();

        // Convert entities to DTOs
        List<CategoryDTO> categoryDTOs = categories.stream()
                .map(category -> modelMapper.map(category, CategoryDTO.class))
                .collect(Collectors.toList());

        return Response.<List<CategoryDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Categories retrieved successfully")
                .data(categoryDTOs)
                .build();
    }

    @Override
    public Response<List<CategoryDTO>> getLeafCategories() {
        List<Category> leafCategories = categoryRepository.findLeafCategories();

        List<CategoryDTO> categoryDTOs = leafCategories.stream()
                .map(category -> modelMapper.map(category, CategoryDTO.class))
                .collect(Collectors.toList());

        return Response.<List<CategoryDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Leaf categories retrieved successfully")
                .data(categoryDTOs)
                .build();
    }


    private Map<String, Serializable> createPaginationMeta(Page<?> page, int currentPage, int pageSize) {
        return Map.of(
                "totalItems", page.getTotalElements(),
                "totalPages", page.getTotalPages(),
                "currentPage", currentPage,
                "pageSize", pageSize,
                "hasNext", page.hasNext(),
                "hasPrevious", page.hasPrevious()
        );
    }

    @Override
    public Response<?> deleteCategory(Long id) {
        // Check if the category exists
        if (!categoryRepository.existsById(id)) {
            throw new NotFoundException("Category not found with ID: " + id);
        }

        // Delete the category
        categoryRepository.deleteById(id);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Category deleted successfully")
                .build();
    }



    @Override
    public List<Long> getParentCategoryIdsWithSubcategories(Long parentCategoryId) {
        // 1. Find the parent category
        Category parentCategory = categoryRepository.findById(parentCategoryId)
                .orElseThrow(() -> new NotFoundException("Parent category not found with ID: " + parentCategoryId));

        // 2. Recursively find all child IDs and collect them, starting with the parent's ID
        List<Long> allIds = new ArrayList<>();
        allIds.add(parentCategory.getId());
        findChildIds(parentCategory, allIds);

        return allIds;
    }

    private void findChildIds(Category category, List<Long> idList) {
        // Check if the current category has any subcategories
        if (category.getSubcategories() != null && !category.getSubcategories().isEmpty()) {
            // Iterate through each subcategory
            for (Category subcategory : category.getSubcategories()) {
                // Add the subcategory's ID to the list
                idList.add(subcategory.getId());
                // Recursively call the method for the subcategory
                findChildIds(subcategory, idList);
            }
        }
    }
}
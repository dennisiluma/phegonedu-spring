package com.phegon.category.service;

import com.phegon.category.dto.CategoryDTO;
import com.phegon.response.Response;

import java.util.List;

public interface CategoryService {

    Response<?> createCategory(CategoryDTO categoryDTO);

    Response<?> updateCategory(CategoryDTO categoryDTO);

    Response<CategoryDTO> getCategoryById(Long id);

    Response<List<CategoryDTO>> getAllCategories();

    Response<List<CategoryDTO>> getLeafCategories();

    Response<?> deleteCategory(Long id);

    List<Long> getParentCategoryIdsWithSubcategories(Long parentCategoryId);
}
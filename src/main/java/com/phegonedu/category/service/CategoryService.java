package com.phegonedu.category.service;

import com.phegonedu.category.dto.CategoryDTO;
import com.phegonedu.response.Response;

import java.util.List;

public interface CategoryService {

    Response<?> createCategory(CategoryDTO categoryDTO);

    Response<?> updateCategory(CategoryDTO categoryDTO);

    Response<CategoryDTO> getCategoryById(Long id);

    Response<List<CategoryDTO>> getAllCategories();

    Response<?> deleteCategory(Long id);
}
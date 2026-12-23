package com.example.eventplatform.services;

import com.example.eventplatform.dao.CategoryDAO;
import com.example.eventplatform.dao.EventDAO;
import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.dto.CategoryDTO;
import com.example.eventplatform.model.dto.PageDTO;
import com.example.eventplatform.model.entity.Category;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
@Transactional
public class CategoryService {
    @Inject
    CategoryDAO categoryDAO;
    @Inject
    EventDAO eventDAO;

    public PageDTO<CategoryDTO> getCategories(int page, int size) {
        return new PageDTO<>(categoryDAO.getAll(page, size).stream().map(CategoryDTO::fromEntity).toList(),
                categoryDAO.count(), page, size);
    }

    public CategoryDTO getCategory(Long id) {
        return CategoryDTO.fromEntity(find(id));
    }

    public CategoryDTO createCategory(CategoryDTO request) {
        Category category = new Category();
        apply(request, category);
        return CategoryDTO.fromEntity(categoryDAO.insert(category));
    }

    public CategoryDTO updateCategory(Long id, CategoryDTO request) {
        Category category = find(id);
        apply(request, category);
        return CategoryDTO.fromEntity(category);
    }

    public void deleteCategory(Long id) {
        Category category = find(id);
        if (eventDAO.existsInCategory(id)) {
            throw new ApiException(ErrorCode.CATEGORY_IN_USE);
        }
        categoryDAO.delete(category);
    }

    private void apply(CategoryDTO request, Category category) {
        String name = request.name().strip();
        if (categoryDAO.isNameTaken(name, category.getId())) {
            throw new ApiException(ErrorCode.CATEGORY_NAME_TAKEN);
        }
        category.setName(name);
        category.setDescription(request.description().strip());
    }

    private Category find(Long id) {
        return categoryDAO.findById(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }
}

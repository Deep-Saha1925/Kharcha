package com.kharcha.kharcha.category;

import com.kharcha.kharcha.category.dto.*;
import com.kharcha.kharcha.common.ConflictException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categories;

    public CategoryService(CategoryRepository categories) {
        this.categories = categories;
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> list(Long userId) {
        return categories.findAccessible(userId).stream().map(CategoryResponse::from).toList();
    }

    @Transactional
    public CategoryResponse create(Long userId, CategoryRequest req) {
        String name = req.name().trim();
        if (name.isEmpty()) throw new com.kharcha.kharcha.common.BadRequestException("name must not be blank");
        if (categories.nameTaken(name, userId)) {
            throw new ConflictException("Category already exists: " + name);
        }
        return CategoryResponse.from(categories.save(new Category(userId, name)));
    }
}
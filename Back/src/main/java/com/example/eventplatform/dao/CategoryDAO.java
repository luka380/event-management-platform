package com.example.eventplatform.dao;

import com.example.eventplatform.model.entity.Category;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class CategoryDAO extends SimpleAbstractDAO<Category, Long> {
    public CategoryDAO() {
        super(Category.class);
    }

    public List<Category> getAll(int page, int size) {
        return page(em.createQuery("SELECT c FROM Category c ORDER BY LOWER(c.name)", Category.class), page, size);
    }

    public long count() {
        return em.createQuery("SELECT COUNT(c) FROM Category c", Long.class).getSingleResult();
    }

    /** @param exceptId the category being renamed, or null for a new one */
    public boolean isNameTaken(String name, Long exceptId) {
        return em.createQuery("SELECT COUNT(c) FROM Category c WHERE LOWER(c.name) = LOWER(:name) AND c.id <> :id",
                        Long.class)
                .setParameter("name", name)
                .setParameter("id", exceptId == null ? -1L : exceptId)
                .getSingleResult() > 0;
    }
}

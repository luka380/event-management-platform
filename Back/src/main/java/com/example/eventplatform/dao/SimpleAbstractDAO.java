package com.example.eventplatform.dao;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

import java.util.List;
import java.util.Optional;

public abstract class SimpleAbstractDAO<E, K> {
    private final Class<E> entityClass;

    @PersistenceContext(unitName = "myPU")
    protected EntityManager em;

    protected SimpleAbstractDAO(Class<E> entityClass) {
        this.entityClass = entityClass;
    }

    public E insert(E entity) {
        em.persist(entity);
        return entity;
    }

    public void delete(E entity) {
        em.remove(entity);
    }

    public Optional<E> findById(K id) {
        return Optional.ofNullable(em.find(entityClass, id));
    }

    protected static <T> List<T> page(TypedQuery<T> query, int page, int size) {
        return query.setFirstResult(Math.multiplyExact(page, size)).setMaxResults(size).getResultList();
    }
}

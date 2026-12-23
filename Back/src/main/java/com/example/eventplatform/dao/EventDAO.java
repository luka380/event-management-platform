package com.example.eventplatform.dao;

import com.example.eventplatform.model.entity.Event;
import com.example.eventplatform.model.entity.Tags;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;
import jakarta.persistence.TypedQuery;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

@ApplicationScoped
public class EventDAO extends SimpleAbstractDAO<Event, Long> {
    public EventDAO() {
        super(Event.class);
    }

    /** What to look for. Fields that are null or blank do not restrict the result. */
    public record Filter(String text, Long categoryId, String tag) {
    }

    /** Newest first. */
    public List<Event> search(Filter filter, int page, int size) {
        return findByIds(page(filtered("SELECT e.id FROM Event e", " ORDER BY e.id DESC", filter), page, size));
    }

    public long count(Filter filter) {
        return filtered("SELECT COUNT(e) FROM Event e", "", filter).getSingleResult();
    }

    /** Loads events with everything the lists show, in the order of the ids and with a single query. */
    public List<Event> findByIds(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        Map<Long, Event> events = em.createQuery("SELECT DISTINCT e FROM Event e JOIN FETCH e.author "
                        + "JOIN FETCH e.category LEFT JOIN FETCH e.tags WHERE e.id IN :ids", Event.class)
                .setParameter("ids", ids)
                .getResultList().stream()
                .collect(Collectors.toMap(Event::getId, Function.identity()));
        return ids.stream().map(events::get).filter(Objects::nonNull).toList();
    }

    /** Makes other changes and sign-ups for this event wait until the transaction ends. */
    public Optional<Event> findAndLock(Long id) {
        return em.createQuery("SELECT e FROM Event e WHERE e.id = :id", Event.class)
                .setParameter("id", id)
                .setLockMode(LockModeType.PESSIMISTIC_WRITE)
                .getResultStream().findFirst();
    }

    /** Other events that share a tag with this one, those with the most shared tags first. */
    public List<Event> findSimilar(Long id, int limit) {
        List<Long> ids = em.createQuery("SELECT e.id FROM Event e JOIN e.tags t WHERE e.id <> :id "
                        + "AND t IN (SELECT own FROM Event o JOIN o.tags own WHERE o.id = :id) "
                        + "GROUP BY e.id ORDER BY COUNT(t) DESC, e.id DESC", Long.class)
                .setParameter("id", id)
                .setMaxResults(limit)
                .getResultList();
        return findByIds(ids);
    }

    public boolean existsInCategory(Long categoryId) {
        return count(new Filter(null, categoryId, null)) > 0;
    }

    public boolean existsByAuthor(Long authorId) {
        return em.createQuery("SELECT COUNT(e) FROM Event e WHERE e.author.id = :id", Long.class)
                .setParameter("id", authorId)
                .getSingleResult() > 0;
    }

    private TypedQuery<Long> filtered(String select, String order, Filter filter) {
        List<String> conditions = new ArrayList<>();
        Map<String, Object> parameters = new HashMap<>();
        if (filter.text() != null && !filter.text().isBlank()) {
            conditions.add("(LOWER(e.title) LIKE LOWER(:text) ESCAPE '!' "
                    + "OR LOWER(e.description) LIKE LOWER(:text) ESCAPE '!')");
            parameters.put("text", "%" + filter.text().strip().replaceAll("([!%_])", "!$1") + "%");
        }
        if (filter.categoryId() != null) {
            conditions.add("e.category.id = :categoryId");
            parameters.put("categoryId", filter.categoryId());
        }
        if (filter.tag() != null && !filter.tag().isBlank()) {
            conditions.add(":tag MEMBER OF e.tags");
            parameters.put("tag", Tags.normalize(filter.tag()));
        }
        String where = conditions.isEmpty() ? "" : " WHERE " + String.join(" AND ", conditions);
        TypedQuery<Long> query = em.createQuery(select + where + order, Long.class);
        parameters.forEach(query::setParameter);
        return query;
    }
}

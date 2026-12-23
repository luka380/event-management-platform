package com.example.eventplatform.services;

import com.example.eventplatform.config.AppConfig;
import com.example.eventplatform.dao.CategoryDAO;
import com.example.eventplatform.dao.EventDAO;
import com.example.eventplatform.dao.RSVPDAO;
import com.example.eventplatform.dao.RedisDAO;
import com.example.eventplatform.dao.UserEventTrackingDAO;
import com.example.eventplatform.dao.UsersDAO;
import com.example.eventplatform.errors.ApiException;
import com.example.eventplatform.errors.ErrorCode;
import com.example.eventplatform.model.dto.EventDTO;
import com.example.eventplatform.model.dto.EventDetailsDTO;
import com.example.eventplatform.model.dto.EventRequestDTO;
import com.example.eventplatform.model.dto.PageDTO;
import com.example.eventplatform.model.dto.RankedEventDTO;
import com.example.eventplatform.model.entity.Category;
import com.example.eventplatform.model.entity.Event;
import com.example.eventplatform.model.entity.Tags;
import com.example.eventplatform.model.entity.UserReaction;
import com.example.eventplatform.security.CurrentUser;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@ApplicationScoped
@Transactional
public class EventService {
    private static final int MOST_VIEWED = 10;
    private static final int MOST_REACTED = 3;
    private static final int SIMILAR = 3;

    @Inject
    EventDAO eventDAO;
    @Inject
    CategoryDAO categoryDAO;
    @Inject
    UsersDAO usersDAO;
    @Inject
    RSVPDAO rsvpDAO;
    @Inject
    UserEventTrackingDAO trackingDAO;
    @Inject
    RedisDAO redisDAO;
    @Inject
    EventAccess access;
    @Inject
    CurrentUser currentUser;
    @Inject
    AppConfig config;
    @Inject
    jakarta.enterprise.event.Event<RedisDAO.EventChanged> changes;

    public PageDTO<EventDTO> getEvents(EventDAO.Filter filter, int page, int size) {
        return new PageDTO<>(toDTOs(eventDAO.search(filter, page, size)), eventDAO.count(filter), page, size);
    }

    public PageDTO<EventDTO> getCategoryEvents(Long categoryId, int page, int size) {
        requireCategory(categoryId);
        return getEvents(new EventDAO.Filter(null, categoryId, null), page, size);
    }

    public EventDetailsDTO getEvent(Long id) {
        Event event = access.find(id);
        Long userId = currentUser.getId();
        return new EventDetailsDTO(EventDTO.fromEntity(event),
                redisDAO.getStats(id, () -> trackingDAO.getStats(id)),
                rsvpDAO.countByEvent(id),
                hasStarted(event),
                userId == null ? UserReaction.NO_ACTION : trackingDAO.getReaction(id, userId));
    }

    public EventDTO createEvent(EventRequestDTO request) {
        requireFuture(request.startsAt());
        Event event = new Event();
        event.setCreatedAt(Instant.now());
        event.setAuthor(usersDAO.findRegistered(currentUser.requireRegistered().getId())
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED)));
        apply(request, event);
        return EventDTO.fromEntity(eventDAO.insert(event));
    }

    /** The author stays the same when an administrator edits somebody else's event. */
    public EventDTO updateEvent(Long id, EventRequestDTO request) {
        Event event = access.requireManager(access.findAndLock(id));
        if (!event.getStartsAt().equals(request.startsAt())) {
            requireFuture(request.startsAt());
        }
        if (request.maxCapacity() != null && request.maxCapacity() < rsvpDAO.countByEvent(id)) {
            throw new ApiException(ErrorCode.CAPACITY_TOO_LOW);
        }
        apply(request, event);
        return EventDTO.fromEntity(event);
    }

    /** Also deletes the comments, sign-ups, views and reactions. */
    public void deleteEvent(Long id) {
        eventDAO.delete(access.requireManager(access.find(id)));
        changes.fire(new RedisDAO.EventChanged(id));
    }

    public List<RankedEventDTO> getMostViewed(int days) {
        return ranked(redisDAO.getRanking("most-viewed:" + days,
                () -> trackingDAO.getMostViewed(Instant.now().minus(Duration.ofDays(days)), MOST_VIEWED)));
    }

    public List<RankedEventDTO> getMostReacted() {
        return ranked(redisDAO.getRanking("most-reacted", () -> trackingDAO.getMostReacted(MOST_REACTED)));
    }

    public List<EventDTO> getSimilar(Long id) {
        access.find(id);
        return toDTOs(eventDAO.findSimilar(id, SIMILAR));
    }

    boolean hasStarted(Event event) {
        return !event.getStartsAt().isAfter(now());
    }

    private LocalDateTime now() {
        return LocalDateTime.now(config.getEventTimeZone());
    }

    private void requireFuture(LocalDateTime startsAt) {
        if (!startsAt.isAfter(now())) {
            throw new ApiException(ErrorCode.START_IN_PAST, Map.of("startsAt", "must be in the future"));
        }
    }

    private void apply(EventRequestDTO request, Event event) {
        event.setTitle(request.title().strip());
        event.setDescription(request.description().strip());
        event.setStartsAt(request.startsAt());
        event.setLocation(request.location().strip());
        event.setMaxOccupants(request.maxCapacity());
        event.setCategory(requireCategory(request.categoryId()));
        event.setTags(Tags.normalize(request.tags()));
    }

    private Category requireCategory(Long id) {
        return categoryDAO.findById(id).orElseThrow(() -> new ApiException(ErrorCode.NOT_FOUND));
    }

    private List<RankedEventDTO> ranked(Map<Long, Long> ranking) {
        return eventDAO.findByIds(List.copyOf(ranking.keySet())).stream()
                .map(event -> new RankedEventDTO(EventDTO.fromEntity(event), ranking.get(event.getId())))
                .toList();
    }

    private static List<EventDTO> toDTOs(List<Event> events) {
        return events.stream().map(EventDTO::fromEntity).toList();
    }
}

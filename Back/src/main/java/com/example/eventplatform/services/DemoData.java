package com.example.eventplatform.services;

import com.example.eventplatform.config.AppConfig;
import com.example.eventplatform.dao.*;
import com.example.eventplatform.model.entity.*;
import com.example.eventplatform.security.PasswordHasher;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.logging.Logger;

/** Invented content for trying the application out. It stays in English when the interface is in Serbian. */
@ApplicationScoped
public class DemoData {
    private static final Logger LOG = Logger.getLogger(DemoData.class.getName());
    private static final int VISITORS = 14;

    @Inject
    AppConfig config;
    @Inject
    CategoryDAO categoryDAO;
    @Inject
    EventDAO eventDAO;
    @Inject
    CommentDAO commentDAO;
    @Inject
    RSVPDAO rsvpDAO;
    @Inject
    UsersDAO usersDAO;
    @Inject
    UserEventTrackingDAO eventTrackingDAO;
    @Inject
    UserCommentTrackingDAO commentTrackingDAO;

    /** Does nothing when there are already categories or events, so real data is never mixed with invented data. */
    @Transactional
    public void createIfEmpty() {
        if (categoryDAO.count() > 0 || eventDAO.count(new EventDAO.Filter(null, null, null)) > 0) {
            return;
        }
        if (!PasswordHasher.isAcceptable(config.getDemoPassword())) {
            throw new IllegalStateException("DEMO_PASSWORD " + PasswordHasher.RULES);
        }
        String passwordHash = PasswordHasher.hash(config.getDemoPassword());
        RegisteredUser ana = user("ana@example.com", "Ana", "Example", UserStatus.ACTIVE, passwordHash);
        RegisteredUser marko = user("marko@example.com", "Marko", "Sample", UserStatus.ACTIVE, passwordHash);
        user("inactive@example.com", "Nikola", "Inactive", UserStatus.INACTIVE, passwordHash);

        Category technology = category("Technology", "Talks, workshops and hackathons");
        Category music = category("Music", "Concerts and listening sessions");
        Category sport = category("Sport", "Tournaments and recreation");
        Category culture = category("Culture", "Exhibitions, film and literature");

        List<Event> events = List.of(
                event("Introduction to Jakarta EE", "From an empty project to a REST service with a database.\n"
                                + "Bring a laptop, we write the examples together.",
                        12, 18, "Imaginary Center, room 1", 30, ana, technology, "java", "web", "workshop"),
                event("React without tears", "Components, state and routing in one small example.",
                        15, 18, "Imaginary Center, room 2", 25, ana, technology, "web", "javascript", "workshop"),
                event("Rooftop jazz evening", "An invented quartet plays standards and a few tunes of its own.",
                        6, 20, "Roof of the imaginary library", 60, marko, music, "jazz", "concert"),
                event("3x3 basketball tournament", "Sign up alone, we make the teams on the spot.",
                        9, 10, "Court in a street that does not exist", 3, marko, sport, "basketball", "recreation"),
                event("Photo exhibition: The city at night", "Free entry, no need to sign up.",
                        3, 19, "Example Gallery", null, ana, culture, "photography", "exhibition"),
                event("Hackathon for beginners", "Twenty-four hours, small teams, and mentors who help.",
                        25, 9, "Imaginary Center, main hall", 80, marko, technology, "java", "javascript", "hackathon"),
                event("Morning run by the river", "Five easy kilometers, for everybody who would like company.",
                        2, 7, "Quay, by the test sign", null, marko, sport, "running", "recreation"),
                event("Film night: silent classics", "A screening with live piano, and a talk after the film.",
                        18, 20, "Cinema Imagination", 40, ana, culture, "film"),
                event("Open listening session", "Bring a record you love and tell us why.",
                        -4, 19, "Example Club", 20, marko, music, "records", "social"));

        List<Comment> comments = List.of(
                comment(events.get(0), null, "Jelena", "Do I need to know Java already?", 30),
                comment(events.get(0), ana, null, "It is enough to have written any program at all.", 28),
                comment(events.get(2), null, "Petar", "Last year was great, I am coming again.", 20),
                comment(events.get(3), null, "Mina", "Is there room for an audience?", 9),
                comment(events.get(8), null, "Teodora", "Thank you for a wonderful evening!", 2));

        signUps(events.get(0), 11);
        signUps(events.get(1), 7);
        signUps(events.get(2), 24);
        signUps(events.get(3), 3);
        signUps(events.get(5), 16);
        viewsAndReactions(events, comments);
        LOG.info("Created the demo data");
    }

    private RegisteredUser user(String email, String first, String last, UserStatus status, String passwordHash) {
        RegisteredUser user = new RegisteredUser();
        user.setEmail(email);
        user.setFirstname(first);
        user.setLastname(last);
        user.setUserType(UserType.EVENT_CREATOR);
        user.setUserStatus(status);
        user.setPasswordHash(passwordHash);
        return (RegisteredUser) usersDAO.insert(user);
    }

    private Category category(String name, String description) {
        Category category = new Category();
        category.setName(name);
        category.setDescription(description);
        return categoryDAO.insert(category);
    }

    private Event event(String title, String description, int inDays, int hour, String location, Integer capacity,
                        RegisteredUser author, Category category, String... tags) {
        Event event = new Event();
        event.setTitle(title);
        event.setDescription(description);
        event.setCreatedAt(Instant.now().minus(Duration.ofDays(7)));
        event.setStartsAt(LocalDateTime.now(config.getEventTimeZone()).truncatedTo(ChronoUnit.DAYS)
                .plusDays(inDays).plusHours(hour));
        event.setLocation(location);
        event.setMaxOccupants(capacity);
        event.setAuthor(author);
        event.setCategory(category);
        event.setTags(Set.of(tags));
        return eventDAO.insert(event);
    }

    /** @param user the logged-in author, or null for a visitor called guestName */
    private Comment comment(Event event, RegisteredUser user, String guestName, String text, int hoursAgo) {
        Comment comment = new Comment();
        comment.setEvent(event);
        comment.setAuthor(user == null ? guestName : user.getFirstname() + " " + user.getLastname());
        comment.setAuthorType(CommentAuthor.of(user, event));
        comment.setContent(text);
        comment.setCreatedAt(Instant.now().minus(Duration.ofHours(hoursAgo)));
        return commentDAO.insert(comment);
    }

    private void signUps(Event event, int count) {
        for (int i = 1; i <= count; i++) {
            rsvpDAO.insert(new RSVP(event, "guest" + i + "@example.com", Instant.now().minus(Duration.ofHours(i))));
        }
    }

    /** Spreads views unevenly, so that the rankings have something to rank. */
    private void viewsAndReactions(List<Event> events, List<Comment> comments) {
        List<Long> visitors = new ArrayList<>();
        for (int i = 0; i < VISITORS; i++) {
            visitors.add(usersDAO.insert(new AnonymousUser()).getId());
        }
        for (int e = 0; e < events.size(); e++) {
            for (int v = 0; v < VISITORS - e; v++) {
                UserReaction reaction = (v + e) % 3 == 0 ? UserReaction.LIKE
                        : (v + e) % 7 == 1 ? UserReaction.DISLIKE : UserReaction.NO_ACTION;
                eventTrackingDAO.setReaction(events.get(e).getId(), visitors.get(v), reaction);
            }
        }
        for (int c = 0; c < comments.size(); c++) {
            for (int v = 0; v <= c; v++) {
                commentTrackingDAO.setReaction(comments.get(c).getId(), visitors.get(v), UserReaction.LIKE);
            }
        }
    }
}

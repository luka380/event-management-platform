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

/** Invented content for trying the application out. Texts are in Serbian, like the rest of the interface. */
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
        RegisteredUser ana = user("ana@example.com", "Ana", "Primer", UserStatus.ACTIVE, passwordHash);
        RegisteredUser marko = user("marko@example.com", "Marko", "Probni", UserStatus.ACTIVE, passwordHash);
        user("neaktivan@example.com", "Nikola", "Neaktivni", UserStatus.INACTIVE, passwordHash);

        Category technology = category("Tehnologija", "Predavanja, radionice i hakatoni");
        Category music = category("Muzika", "Koncerti i slušaonice");
        Category sport = category("Sport", "Turniri i rekreacija");
        Category culture = category("Kultura", "Izložbe, film i književnost");

        List<Event> events = List.of(
                event("Uvod u Jakarta EE", "Kako od praznog projekta stići do REST servisa sa bazom.\n"
                                + "Ponesite laptop, primere pišemo zajedno.",
                        12, 18, "Izmišljeni centar, sala 1", 30, ana, technology, "java", "web", "radionica"),
                event("React bez muke", "Komponente, stanje i rutiranje na jednom malom primeru.",
                        15, 18, "Izmišljeni centar, sala 2", 25, ana, technology, "web", "javascript", "radionica"),
                event("Veče džeza na krovu", "Izmišljeni kvartet svira standarde i nekoliko svojih numera.",
                        6, 20, "Krov zamišljene biblioteke", 60, marko, music, "džez", "koncert"),
                event("Turnir u basketu 3x3", "Prijavljuju se pojedinci, ekipe pravimo na licu mesta.",
                        9, 10, "Teren u ulici koja ne postoji", 3, marko, sport, "basket", "rekreacija"),
                event("Izložba fotografija: Grad noću", "Slobodan ulaz, nije potrebna prijava.",
                        3, 19, "Galerija Primer", null, ana, culture, "fotografija", "izložba"),
                event("Hakaton za početnike", "Dvadeset četiri sata, mali timovi i mentori koji pomažu.",
                        25, 9, "Izmišljeni centar, velika sala", 80, marko, technology, "java", "javascript", "hakaton"),
                event("Jutarnje trčanje pored reke", "Pet kilometara laganim tempom, za sve koji žele društvo.",
                        2, 7, "Kej, kod probne table", null, marko, sport, "trčanje", "rekreacija"),
                event("Filmsko veče: nemi klasici", "Projekcija uz klavir uživo i razgovor posle filma.",
                        18, 20, "Bioskop Zamisao", 40, ana, culture, "film"),
                event("Otvorena slušaonica", "Donesite ploču koju volite i ispričajte zašto.",
                        -4, 19, "Klub Primer", 20, marko, music, "ploče", "druženje"));

        List<Comment> comments = List.of(
                comment(events.get(0), "Jelena", "Da li je potrebno predznanje iz Jave?", 30),
                comment(events.get(0), "Ana Primer", "Dovoljno je da ste pisali bilo kakav program.", 28),
                comment(events.get(2), "Petar", "Prošle godine je bilo odlično, dolazim opet.", 20),
                comment(events.get(3), "Mina", "Ima li mesta za publiku?", 9),
                comment(events.get(8), "Luka", "Hvala na divnoj večeri!", 2));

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

    private Comment comment(Event event, String author, String text, int hoursAgo) {
        Comment comment = new Comment();
        comment.setEvent(event);
        comment.setAuthor(author);
        comment.setContent(text);
        comment.setCreatedAt(Instant.now().minus(Duration.ofHours(hoursAgo)));
        return commentDAO.insert(comment);
    }

    private void signUps(Event event, int count) {
        for (int i = 1; i <= count; i++) {
            rsvpDAO.insert(new RSVP(event, "gost" + i + "@example.com", Instant.now().minus(Duration.ofHours(i))));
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

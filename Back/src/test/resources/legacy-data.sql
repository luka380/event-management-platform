-- What the first version of the application wrote, with invented content.
-- The password of the administrator is old-password-1.
INSERT INTO baseuser (disc_type, id, userstatus, usertype) VALUES
    ('REGISTERED', 1, 'ACTIVE', 'ADMIN'),
    ('ANONYMOUS', 2, 'ACTIVE', 'ANONYMOUS');
INSERT INTO registereduser (id, email, firstname, lastname, password)
    VALUES (1, 'Old.Admin@example.com', 'Old', 'Admin', -3185500522030618664);
INSERT INTO anonimoususer (id) VALUES (2);
INSERT INTO category (id, name, description) VALUES (1, 'Music', NULL);
INSERT INTO event (id, createdat, description, location, maxoccupants, startsat, title, author_id, category_id)
    VALUES (1, '2026-01-10 12:00', 'Old event', 'Nowhere', 5, '2026-02-01 18:00', 'Old event', 1, 1);
INSERT INTO event_tag (event_id, tag) VALUES (1, 'Java'), (1, 'java'), (1, 'web');
INSERT INTO comment (id, author, content, createdat, event_id) VALUES (1, 'Mina', 'Old comment', '2026-01-11 12:00', 1);
INSERT INTO rsvp (email, event_id) VALUES ('{"email":"Visitor@example.com"}', 1), ('{"email":"visitor@example.com"}', 1);
INSERT INTO usercommenttracking (reaction, user_id, comment_id) VALUES ('LIKE', 2, 1);
INSERT INTO usereventtracking (reaction, user_id, event_id) VALUES ('LIKE', 2, 1);
SELECT setval('baseuser_id_seq', 2), setval('category_id_seq', 1), setval('event_id_seq', 1), setval('comment_id_seq', 1);

-- Accounts --------------------------------------------------------------------------------------

-- Visitors never had a name or an email address, the columns were always empty.
ALTER TABLE anonimoususer RENAME TO anonymoususer;
ALTER TABLE anonymoususer DROP COLUMN email, DROP COLUMN name;
ALTER TABLE baseuser DROP CONSTRAINT baseuser_disc_type_check;
ALTER TABLE baseuser ADD CONSTRAINT baseuser_disc_type_check CHECK (disc_type IN ('REGISTERED', 'ANONYMOUS'));

-- "Ana@example.com" and "ana@example.com" are now the same address. When several accounts share one, the oldest that
-- can be used keeps it. The others get an address like "duplicate-7-ana@example.com" and stay as they are otherwise.
-- StartupTasks reports them until an administrator gives them another address.
ALTER TABLE registereduser DROP CONSTRAINT ukaf817kgwqp6qfaqp4yf1b4nf4;
UPDATE registereduser u
SET email = CASE WHEN ranked.place = 1 THEN ranked.address
                 ELSE 'duplicate-' || u.id || '-' || right(ranked.address, 200) END
FROM (SELECT r.id, lower(trim(r.email)) AS address,
             row_number() OVER (PARTITION BY lower(trim(r.email))
                                -- 123 is not a password but a mark, see V3.
                                ORDER BY b.userstatus = 'ACTIVE' AND r.password <> 123 DESC, r.id) AS place
      FROM registereduser r JOIN baseuser b ON b.id = r.id) ranked
WHERE ranked.id = u.id;
ALTER TABLE registereduser ADD CONSTRAINT registereduser_email_key UNIQUE (email);
ALTER TABLE registereduser ADD COLUMN tokenversion integer NOT NULL DEFAULT 0;
-- Filled by V3, which also removes the old weak hash.
ALTER TABLE registereduser ADD COLUMN passwordhash varchar(255);

-- Categories ------------------------------------------------------------------------------------

-- "Music" and "music" become one category: the oldest, with the events of all and the first description there is.
CREATE TEMPORARY TABLE merged_category ON COMMIT DROP AS
    SELECT id, first_value(id) OVER same_name AS kept_id,
           first_value(description) OVER (PARTITION BY lower(trim(name))
                                          ORDER BY coalesce(trim(description), '') = '', id) AS kept_description
    FROM category
    WINDOW same_name AS (PARTITION BY lower(trim(name)) ORDER BY id);
UPDATE event e SET category_id = m.kept_id FROM merged_category m WHERE m.id = e.category_id;
DELETE FROM category c USING merged_category m WHERE m.id = c.id AND m.id <> m.kept_id;
UPDATE category c SET name = trim(c.name), description = coalesce(m.kept_description, '')
    FROM merged_category m WHERE m.id = c.id;
ALTER TABLE category ALTER COLUMN description TYPE varchar(1000), ALTER COLUMN description SET NOT NULL;
ALTER TABLE category DROP CONSTRAINT ukfoei036ov74bv692o5lh5oi66;
CREATE UNIQUE INDEX category_name_key ON category (lower(name));

-- Events ----------------------------------------------------------------------------------------

-- The old times have no time zone and are read in that of the backend, UTC unless its container sets TZ.
ALTER TABLE event ALTER COLUMN createdat TYPE timestamptz;
ALTER TABLE event ALTER COLUMN description TYPE varchar(5000);
ALTER TABLE event ALTER COLUMN maxoccupants DROP NOT NULL;
UPDATE event SET maxoccupants = NULL WHERE maxoccupants <= 0;
ALTER TABLE event ADD CONSTRAINT event_maxoccupants_check CHECK (maxoccupants > 0);
CREATE INDEX event_category_idx ON event (category_id);
CREATE INDEX event_author_idx ON event (author_id);
CREATE INDEX event_tag_tag_idx ON event_tag (tag);

-- Comments --------------------------------------------------------------------------------------

DELETE FROM comment WHERE event_id IS NULL;
ALTER TABLE comment ALTER COLUMN event_id SET NOT NULL;
ALTER TABLE comment ALTER COLUMN createdat TYPE timestamptz;
ALTER TABLE comment ALTER COLUMN content TYPE varchar(2000);
-- Nobody recorded who wrote the old comments, so none of them can claim to be from the organizer.
ALTER TABLE comment ADD COLUMN authortype varchar(255) NOT NULL DEFAULT 'GUEST'
    CONSTRAINT comment_authortype_check CHECK (authortype IN ('ORGANIZER', 'STAFF', 'GUEST'));
ALTER TABLE comment ALTER COLUMN authortype DROP DEFAULT;
-- Deleting an event used to fail when it had comments or sign-ups.
ALTER TABLE comment DROP CONSTRAINT fk93bn2hblqaq82eq15oel0oo4u;
ALTER TABLE comment ADD CONSTRAINT comment_event_fk FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE;
CREATE INDEX comment_event_idx ON comment (event_id, id);

-- Sign-ups --------------------------------------------------------------------------------------

ALTER TABLE rsvp DROP CONSTRAINT fkt6xv40m475hn0aqbkwaqygcuk;
ALTER TABLE rsvp ADD CONSTRAINT rsvp_event_fk FOREIGN KEY (event_id) REFERENCES event (id) ON DELETE CASCADE;
ALTER TABLE rsvp ADD COLUMN createdat timestamptz NOT NULL DEFAULT now();
-- The first version stored the whole request, {"email":"..."}, instead of the address in it. Requests without a
-- readable address cannot be kept. Those with half a character (such as \ud800) or a NUL would even stop the upgrade.
CREATE TEMPORARY TABLE clean_rsvp ON COMMIT DROP AS
    SELECT DISTINCT event_id,
           lower(trim(CASE WHEN email NOT LIKE '{%' THEN email
                           WHEN email IS JSON OBJECT AND email !~* '\\u(0000|d[89a-f])' THEN email::json ->> 'email' END)) AS email
    FROM rsvp;
DELETE FROM rsvp;
INSERT INTO rsvp (event_id, email) SELECT event_id, email FROM clean_rsvp WHERE email <> '';
CREATE INDEX rsvp_event_idx ON rsvp (event_id);

-- Views and reactions ---------------------------------------------------------------------------

UPDATE usereventtracking SET reaction = 'NO_ACTION' WHERE reaction IS NULL;
UPDATE usercommenttracking SET reaction = 'NO_ACTION' WHERE reaction IS NULL;
ALTER TABLE usereventtracking ALTER COLUMN reaction SET NOT NULL;
ALTER TABLE usercommenttracking ALTER COLUMN reaction SET NOT NULL;
-- The time of older views is unknown, so they count from the day the event was published.
ALTER TABLE usereventtracking ADD COLUMN viewedat timestamptz NOT NULL DEFAULT now();
UPDATE usereventtracking t SET viewedat = e.createdat FROM event e WHERE e.id = t.event_id;
CREATE INDEX usereventtracking_viewedat_idx ON usereventtracking (viewedat);
CREATE INDEX usereventtracking_user_idx ON usereventtracking (user_id);
CREATE INDEX usercommenttracking_user_idx ON usercommenttracking (user_id);

-- Tags are now stored in lower case.
CREATE TEMPORARY TABLE clean_tag ON COMMIT DROP AS SELECT DISTINCT event_id, lower(trim(tag)) AS tag FROM event_tag;
DELETE FROM event_tag;
INSERT INTO event_tag (event_id, tag) SELECT event_id, tag FROM clean_tag WHERE tag <> '';

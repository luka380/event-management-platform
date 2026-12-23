package com.example.eventplatform.dao;

import com.example.eventplatform.model.entity.AnonymousUser;
import com.example.eventplatform.model.entity.BaseUser;
import com.example.eventplatform.model.entity.RegisteredUser;
import com.example.eventplatform.model.entity.UserStatus;
import com.example.eventplatform.model.entity.UserType;
import com.example.eventplatform.security.PasswordHasher;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class UsersDAO extends SimpleAbstractDAO<BaseUser, Long> {
    public UsersDAO() {
        super(BaseUser.class);
    }

    public Optional<RegisteredUser> findRegistered(Long id) {
        return Optional.ofNullable(em.find(RegisteredUser.class, id));
    }

    public Optional<AnonymousUser> findVisitor(Long id) {
        return Optional.ofNullable(em.find(AnonymousUser.class, id));
    }

    public Optional<RegisteredUser> findByEmail(String email) {
        return em.createQuery("SELECT u FROM RegisteredUser u WHERE u.email = :email", RegisteredUser.class)
                .setParameter("email", RegisteredUser.normalizeEmail(email))
                .getResultStream().findFirst();
    }

    public List<RegisteredUser> getRegistered(int page, int size) {
        return page(em.createQuery("SELECT u FROM RegisteredUser u ORDER BY u.id", RegisteredUser.class), page, size);
    }

    /** Accounts that lost their address to an older one when the database was upgraded, see migration V2. */
    public List<RegisteredUser> findRenamedDuplicates() {
        return em.createQuery("SELECT u FROM RegisteredUser u "
                        + "WHERE u.email LIKE CONCAT('duplicate-', CAST(u.id AS String), '-%') ORDER BY u.id",
                        RegisteredUser.class)
                .getResultList();
    }

    public long countRegistered() {
        return em.createQuery("SELECT COUNT(u) FROM RegisteredUser u", Long.class).getSingleResult();
    }

    public boolean anAdminCanLogIn() {
        return em.createQuery("SELECT COUNT(u) FROM RegisteredUser u WHERE u.userType = :type "
                        + "AND u.userStatus = :status AND u.passwordHash <> :none", Long.class)
                .setParameter("type", UserType.ADMIN)
                .setParameter("status", UserStatus.ACTIVE)
                .setParameter("none", PasswordHasher.NO_PASSWORD)
                .getSingleResult() > 0;
    }
}

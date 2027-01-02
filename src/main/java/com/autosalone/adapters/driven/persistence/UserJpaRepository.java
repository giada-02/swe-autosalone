package com.autosalone.adapters.driven.persistence;

import java.util.Optional;
import java.util.UUID;

import com.autosalone.application.ports.driven.ForStoringUsers;
import com.autosalone.domain.models.User;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

@ApplicationScoped
public class UserJpaRepository implements ForStoringUsers {

    @PersistenceContext
    protected EntityManager em;

    @Override
    public Optional<User> findById(UUID id) {
        User user = em.find(User.class, id);
        return Optional.ofNullable(user);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        return em.createQuery("SELECT u FROM User u WHERE u.email = :email", User.class)
                .setParameter("email", User.normalizeEmail(email))
                .getResultStream()
                .findFirst();
    }

    @Override
    public long countActiveOwners() {
        return em.createQuery("SELECT COUNT(o) FROM Owner o WHERE o.isActive = true", Long.class).getSingleResult();
    }

    @Override
    public User save(User user) {
        if (user.getId() == null) {
            em.persist(user);
            return user;
        } else {
            return em.merge(user);
        }
    }

    @Override
    public void delete(User user) {
        if (em.contains(user)) {
            em.remove(user);
        } else {
            em.remove(em.merge(user));
        }
    }
}

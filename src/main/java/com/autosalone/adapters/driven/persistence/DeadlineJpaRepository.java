package com.autosalone.adapters.driven.persistence;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import com.autosalone.application.ports.driven.ForStoringDeadlines;
import com.autosalone.domain.models.Deadline;

@ApplicationScoped
public class DeadlineJpaRepository implements ForStoringDeadlines {

    @PersistenceContext
    protected EntityManager em;

    @Override
    public Optional<Deadline> findById(UUID id) {
        Deadline deadline = em.find(Deadline.class, id);
        return Optional.ofNullable(deadline);
    }

    // trova le scadenze non ancora completate per un veicolo
    @Override
    public List<Deadline> findPendingByVehicleId(UUID vehicleId) {
        return em.createQuery(
                "SELECT d FROM Deadline d WHERE d.vehicle.id = :vehicleId AND d.isCompleted = false ORDER BY d.dueDate ASC",
                Deadline.class)
                .setParameter("vehicleId", vehicleId)
                .getResultList();
    }

    // trova lo storico delle manutenzioni completate del veicolo
    @Override
    public List<Deadline> findHistoryByVehicleId(UUID vehicleId) {
        return em.createQuery(
                "SELECT d FROM Deadline d WHERE d.vehicle.id = :vehicleId AND d.isCompleted = true ORDER BY d.completionDate DESC",
                Deadline.class)
                .setParameter("vehicleId", vehicleId)
                .getResultList();
    }

    // trova tutte le scadenze imminenti o già passate delle auto in salone
    @Override
    public List<Deadline> findUrgentDeadlines(LocalDate upToDate) {
        return em.createQuery(
                "SELECT d FROM Deadline d WHERE d.isCompleted = false AND d.dueDate <= :upToDate AND d.vehicle.isInShowroom = true ORDER BY d.dueDate ASC",
                Deadline.class)
                .setParameter("upToDate", upToDate)
                .getResultList();
    }

    @Override
    public Deadline save(Deadline deadline) {
        if (deadline.getId() == null) {
            em.persist(deadline);
            return deadline;
        } else {
            return em.merge(deadline);
        }
    }

    @Override
    public void delete(Deadline deadline) {
        if (em.contains(deadline)) {
            em.remove(deadline);
        } else {
            em.remove(em.merge(deadline));
        }
    }
}
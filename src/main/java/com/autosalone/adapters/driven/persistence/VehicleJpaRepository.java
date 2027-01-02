package com.autosalone.adapters.driven.persistence;

import com.autosalone.application.ports.driven.ForStoringVehicles;
import com.autosalone.domain.enums.VehicleCondition;
import com.autosalone.domain.enums.VehicleStatus;
import com.autosalone.domain.models.Vehicle;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
public class VehicleJpaRepository implements ForStoringVehicles {

    @PersistenceContext
    protected EntityManager em;

    @Override
    public Optional<Vehicle> findById(UUID id) {
        Vehicle vehicle = em.find(Vehicle.class, id);
        return Optional.ofNullable(vehicle);
    }

    @Override
    public List<Vehicle> findVehicles(
            String keyword,
            String brand,
            VehicleCondition condition,
            BigDecimal maxPrice,
            Boolean isInShowroom,
            List<VehicleStatus> statusList) {

        StringBuilder jpql = new StringBuilder("SELECT v FROM Vehicle v WHERE 1=1");
        Map<String, Object> parameters = new HashMap<>();

        String pattern = KeywordSearch.pattern(keyword);
        if (pattern != null) {
            jpql.append(" AND ").append(KeywordSearch.matchesAnyField("keyword",
                    "v.brand", "v.model", "v.licensePlate"));
            parameters.put("keyword", pattern);
        }

        if (brand != null && !brand.isBlank()) {
            jpql.append(" AND v.brand = :brand");
            parameters.put("brand", brand);
        }
        if (condition != null) {
            jpql.append(" AND v.condition = :condition");
            parameters.put("condition", condition);
        }
        if (maxPrice != null) {
            jpql.append(" AND v.sellingPrice <= :maxPrice");
            parameters.put("maxPrice", maxPrice);
        }
        if (isInShowroom != null) {
            jpql.append(" AND v.isInShowroom = :isInShowroom");
            parameters.put("isInShowroom", isInShowroom);
        }
        if (statusList != null && !statusList.isEmpty()) {
            jpql.append(" AND v.status IN :statusList");
            parameters.put("statusList", statusList);
        }

        jpql.append(" ORDER BY v.createdAt DESC");

        TypedQuery<Vehicle> query = em.createQuery(jpql.toString(), Vehicle.class);
        parameters.forEach(query::setParameter);

        return query.getResultList();
    }

    @Override
    public List<String> findAllBrands() {
        return em.createQuery("SELECT DISTINCT v.brand FROM Vehicle v ORDER BY v.brand ASC", String.class)
                .getResultList();
    }

    @Override
    public Vehicle save(Vehicle vehicle) {
        if (vehicle.getId() == null) {
            em.persist(vehicle);
            return vehicle;
        } else {
            return em.merge(vehicle);
        }
    }

    @Override
    public void delete(Vehicle vehicle) {
        if (em.contains(vehicle)) {
            em.remove(vehicle);
        } else {
            em.remove(em.merge(vehicle));
        }
    }
}
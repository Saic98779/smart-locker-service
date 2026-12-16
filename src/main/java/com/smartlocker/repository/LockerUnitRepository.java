package com.smartlocker.repository;

import com.smartlocker.domain.entity.LockerUnit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LockerUnitRepository extends JpaRepository<LockerUnit, Long> {

    /** Fetch a locker by name, eagerly loading its slots to avoid N+1 queries. */
    @EntityGraph(attributePaths = {"slots"})
    Optional<LockerUnit> findByName(String name);

    boolean existsByName(String name);

    /** Fetch all lockers with their slots in a single query. */
    @Override
    @EntityGraph(attributePaths = {"slots"})
    List<LockerUnit> findAll();
}

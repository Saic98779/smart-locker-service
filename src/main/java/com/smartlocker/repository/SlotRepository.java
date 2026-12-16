package com.smartlocker.repository;

import com.smartlocker.domain.entity.Slot;
import com.smartlocker.domain.enums.SlotStatus;
import com.smartlocker.domain.enums.TemperatureZone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SlotRepository extends JpaRepository<Slot, Long> {

    /**
     * Finds a slot by its locker name and grid coordinates.
     * Uses JOIN FETCH to load the locker unit in the same query.
     */
    @Query("""
            SELECT s FROM Slot s
            JOIN FETCH s.lockerUnit lu
            WHERE lu.name = :lockerName
              AND s.column = :column
              AND s.row = :row
            """)
    Optional<Slot> findByLockerUnitNameAndColumnAndRow(
            @Param("lockerName") String lockerName,
            @Param("column") int column,
            @Param("row") int row
    );

    /**
     * Finds all slots that are available, in a compatible temperature zone,
     * and physically large enough to hold the package dimensions.
     * Results are used to pick the best-fit (smallest volume) slot.
     *
     * NOTE: In a high-concurrency environment, this query should use
     * pessimistic locking (SELECT FOR UPDATE) to prevent double-allocation.
     */
    @Query("""
            SELECT s FROM Slot s
            JOIN FETCH s.lockerUnit lu
            WHERE s.status = :status
              AND lu.temperatureZone = :zone
              AND s.widthMm >= :width
              AND s.heightMm >= :height
              AND s.depthMm >= :depth
            """)
    List<Slot> findAvailableCompatibleSlots(
            @Param("status") SlotStatus status,
            @Param("zone") TemperatureZone zone,
            @Param("width") int width,
            @Param("height") int height,
            @Param("depth") int depth
    );
}

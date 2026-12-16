package com.smartlocker.repository;

import com.smartlocker.domain.entity.SlotOccupancy;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface SlotOccupancyRepository extends JpaRepository<SlotOccupancy, Long> {

    /**
     * Finds an occupancy record by tracking number, loading slot and locker eagerly.
     * Returns both active and historical (picked-up) occupancies.
     */
    @Query("""
            SELECT so FROM SlotOccupancy so
            JOIN FETCH so.slot s
            JOIN FETCH s.lockerUnit
            WHERE so.trackingNumber = :trackingNumber
            """)
    Optional<SlotOccupancy> findByTrackingNumber(@Param("trackingNumber") String trackingNumber);

    boolean existsByTrackingNumber(String trackingNumber);

    /**
     * Finds the currently active (not yet picked up) occupancy for a given slot.
     */
    @Query("""
            SELECT so FROM SlotOccupancy so
            JOIN FETCH so.slot s
            JOIN FETCH s.lockerUnit
            WHERE s.id = :slotId
              AND so.pickedUpAt IS NULL
            """)
    Optional<SlotOccupancy> findActiveBySlotId(@Param("slotId") Long slotId);

    /**
     * Finds an active occupancy matching a pickup code entered at a specific locker.
     * Used to validate keypad entry and release the corresponding slot.
     */
    @Query("""
            SELECT so FROM SlotOccupancy so
            JOIN FETCH so.slot s
            JOIN FETCH s.lockerUnit lu
            WHERE so.pickupCode = :code
              AND so.pickedUpAt IS NULL
              AND lu.name = :lockerName
            """)
    Optional<SlotOccupancy> findActiveOccupancyByPickupCodeAndLockerName(
            @Param("code") String code,
            @Param("lockerName") String lockerName
    );
}

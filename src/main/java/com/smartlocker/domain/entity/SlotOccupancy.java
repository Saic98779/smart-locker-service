package com.smartlocker.domain.entity;

import com.smartlocker.domain.enums.TemperatureZone;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Records the assignment of a package to a locker slot.
 * Rows are retained after pickup to provide an audit history.
 * An occupancy with a null {@code pickedUpAt} is considered active.
 */
@Entity
@Table(name = "slot_occupancies")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SlotOccupancy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tracking_number", unique = true, nullable = false)
    private String trackingNumber;

    @Column(name = "recipient_name", nullable = false)
    private String recipientName;

    @Column(name = "width_mm", nullable = false)
    private int widthMm;

    @Column(name = "height_mm", nullable = false)
    private int heightMm;

    @Column(name = "depth_mm", nullable = false)
    private int depthMm;

    @Enumerated(EnumType.STRING)
    @Column(name = "temperature_zone", nullable = false)
    private TemperatureZone temperatureZone;

    /** The slot where this package was stored. Retained for history even after pickup. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id", nullable = false)
    private Slot slot;

    @Column(name = "stored_at", nullable = false)
    private LocalDateTime storedAt;

    /** Set when the package is collected. Null while the package is still in the locker. */
    @Column(name = "picked_up_at")
    private LocalDateTime pickedUpAt;

    /** 6-digit numeric code used by the resident to open the locker. */
    @Column(name = "pickup_code", length = 6)
    private String pickupCode;
}
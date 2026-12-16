package com.smartlocker.domain.entity;

import com.smartlocker.domain.enums.SlotStatus;
import jakarta.persistence.*;
import lombok.*;

/**
 * Represents a single physical slot within a locker unit.
 * Slots are identified by their (column, row) coordinate within a locker.
 */
@Entity
@Table(
    name = "slots",
    uniqueConstraints = @UniqueConstraint(
        name = "uq_slot_locker_col_row",
        columnNames = {"locker_unit_id", "column_number", "row_number"}
    )
)
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Slot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "locker_unit_id", nullable = false)
    private LockerUnit lockerUnit;

    @Column(name = "column_number", nullable = false)
    private int column;

    @Column(name = "row_number", nullable = false)
    private int row;

    @Column(name = "width_mm", nullable = false)
    private int widthMm;

    @Column(name = "height_mm", nullable = false)
    private int heightMm;

    @Column(name = "depth_mm", nullable = false)
    private int depthMm;

    @Builder.Default
    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private SlotStatus status = SlotStatus.AVAILABLE;

    /**
     * Calculates the volume of this slot in cubic millimetres.
     * Used for best-fit slot selection.
     */
    public long volume() {
        return (long) widthMm * heightMm * depthMm;
    }

    /**
     * Returns true if the given package dimensions fit within this slot.
     * Each package dimension must be less than or equal to the corresponding slot dimension.
     */
    public boolean canFit(int packageWidth, int packageHeight, int packageDepth) {
        return widthMm >= packageWidth && heightMm >= packageHeight && depthMm >= packageDepth;
    }
}
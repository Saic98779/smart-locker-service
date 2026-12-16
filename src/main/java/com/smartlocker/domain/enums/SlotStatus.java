package com.smartlocker.domain.enums;

/**
 * Lifecycle state of a locker slot.
 */
public enum SlotStatus {
    /** Empty and ready to receive a package. */
    AVAILABLE,
    /** A package is currently stored in this slot. */
    OCCUPIED,
    /** Taken out of service (e.g., for maintenance). Cannot be allocated. */
    DISABLED
}
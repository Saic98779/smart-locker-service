package com.smartlocker.domain.enums;

/**
 * Represents the current state of a package in the locker system.
 */
public enum PackageStatus {
    /** Package is currently stored in a locker slot. */
    STORED,
    /** Package has been retrieved by the recipient. */
    PICKED_UP
}
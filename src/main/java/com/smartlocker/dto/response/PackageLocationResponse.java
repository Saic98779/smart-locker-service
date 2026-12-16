package com.smartlocker.dto.response;

import com.smartlocker.domain.enums.PackageStatus;

import java.time.LocalDateTime;

/**
 * Shows where a package is (or was) stored, based on its tracking number.
 * The {@code packageStatus} indicates whether it is still in the locker or has been picked up.
 */
public record PackageLocationResponse(
    String trackingNumber,
    String recipientName,
    String lockerName,
    int column,
    int row,
    PackageStatus packageStatus,
    LocalDateTime storedAt,
    LocalDateTime pickedUpAt
) {}

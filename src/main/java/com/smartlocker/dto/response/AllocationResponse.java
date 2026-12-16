package com.smartlocker.dto.response;

import java.time.LocalDateTime;

/**
 * Returned when a package is successfully allocated to a locker slot.
 * Contains the pickup code the resident will use to retrieve their package.
 */
public record AllocationResponse(
    String trackingNumber,
    String lockerName,
    int column,
    int row,
    String pickupCode,
    LocalDateTime allocatedAt
) {}

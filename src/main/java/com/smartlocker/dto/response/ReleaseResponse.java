package com.smartlocker.dto.response;

import java.time.LocalDateTime;

/**
 * Returned when a package is successfully released from a locker slot.
 */
public record ReleaseResponse(
    String trackingNumber,
    String lockerName,
    int column,
    int row,
    LocalDateTime pickedUpAt
) {}

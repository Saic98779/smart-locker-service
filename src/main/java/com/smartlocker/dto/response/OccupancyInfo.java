package com.smartlocker.dto.response;

import com.smartlocker.domain.enums.TemperatureZone;

import java.time.LocalDateTime;

/**
 * Package occupancy details embedded in a slot status response.
 * Only present when the slot status is OCCUPIED.
 */
public record OccupancyInfo(
    String trackingNumber,
    String recipientName,
    int widthMm,
    int heightMm,
    int depthMm,
    TemperatureZone temperatureZone,
    LocalDateTime storedAt,
    String pickupCode
) {}

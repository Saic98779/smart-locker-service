package com.smartlocker.dto.response;

import com.smartlocker.domain.enums.SlotStatus;

/**
 * Full status of a specific slot, including occupancy details when the slot is occupied.
 */
public record SlotStatusResponse(
    String lockerName,
    int column,
    int row,
    int widthMm,
    int heightMm,
    int depthMm,
    SlotStatus status,
    OccupancyInfo occupancy
) {}

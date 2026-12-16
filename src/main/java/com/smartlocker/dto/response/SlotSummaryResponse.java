package com.smartlocker.dto.response;

import com.smartlocker.domain.enums.SlotStatus;

/**
 * Brief summary of a slot, embedded within a locker detail response.
 */
public record SlotSummaryResponse(
    int column,
    int row,
    int widthMm,
    int heightMm,
    int depthMm,
    SlotStatus status
) {}

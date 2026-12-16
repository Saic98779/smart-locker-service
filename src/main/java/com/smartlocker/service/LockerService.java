package com.smartlocker.service;

import com.smartlocker.dto.request.RegisterLockerRequest;
import com.smartlocker.dto.response.LockerDetailResponse;
import com.smartlocker.dto.response.LockerSummaryResponse;
import com.smartlocker.dto.response.SlotStatusResponse;

import java.util.List;

public interface LockerService {

    /** Registers a new locker unit with its temperature zone and slot layout. */
    LockerDetailResponse registerLocker(RegisterLockerRequest request);

    /** Returns a summary of all registered locker units. */
    List<LockerSummaryResponse> getAllLockers();

    /** Returns full details of a locker unit, including all its slots. */
    LockerDetailResponse getLockerByName(String lockerName);

    /** Disables an AVAILABLE slot, taking it out of service. */
    SlotStatusResponse disableSlot(String lockerName, int column, int row);

    /** Re-enables a DISABLED slot, making it available for allocation again. */
    SlotStatusResponse enableSlot(String lockerName, int column, int row);

    /** Returns the current status of a specific slot, including occupancy info if occupied. */
    SlotStatusResponse getSlotStatus(String lockerName, int column, int row);
}

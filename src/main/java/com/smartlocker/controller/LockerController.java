package com.smartlocker.controller;

import com.smartlocker.dto.request.PickupCodeRequest;
import com.smartlocker.dto.request.RegisterLockerRequest;
import com.smartlocker.dto.response.LockerDetailResponse;
import com.smartlocker.dto.response.LockerSummaryResponse;
import com.smartlocker.dto.response.ReleaseResponse;
import com.smartlocker.dto.response.SlotStatusResponse;
import com.smartlocker.service.LockerService;
import com.smartlocker.service.PackageAllocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/lockers")
@RequiredArgsConstructor
@Validated
@Tag(name = "Locker Management", description = "Register and manage locker units and their slots")
public class LockerController {

    private final LockerService lockerService;
    private final PackageAllocationService packageAllocationService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new locker unit",
               description = "Creates a locker unit with the given temperature zone and slot layout")
    public LockerDetailResponse registerLocker(@Valid @RequestBody RegisterLockerRequest request) {
        return lockerService.registerLocker(request);
    }

    @GetMapping
    @Operation(summary = "List all locker units",
               description = "Returns a summary of every registered locker unit with slot counts")
    public List<LockerSummaryResponse> getAllLockers() {
        return lockerService.getAllLockers();
    }

    @GetMapping("/{lockerName}")
    @Operation(summary = "Get locker details",
               description = "Returns full details of a locker unit including all its slots")
    public LockerDetailResponse getLockerByName(@PathVariable String lockerName) {
        return lockerService.getLockerByName(lockerName);
    }

    @GetMapping("/{lockerName}/slots/{column}/{row}")
    @Operation(summary = "Get slot status",
               description = "Returns the current state of a slot and package info if occupied")
    public SlotStatusResponse getSlotStatus(
            @PathVariable String lockerName,
            @PathVariable @Min(1) int column,
            @PathVariable @Min(1) int row) {
        return lockerService.getSlotStatus(lockerName, column, row);
    }

    @PatchMapping("/{lockerName}/slots/{column}/{row}/disable")
    @Operation(summary = "Disable a slot",
               description = "Takes an AVAILABLE slot out of service. Cannot disable an occupied slot.")
    public SlotStatusResponse disableSlot(
            @PathVariable String lockerName,
            @PathVariable @Min(1) int column,
            @PathVariable @Min(1) int row) {
        return lockerService.disableSlot(lockerName, column, row);
    }

    @PatchMapping("/{lockerName}/slots/{column}/{row}/enable")
    @Operation(summary = "Enable a slot",
               description = "Re-enables a DISABLED slot, making it available for allocation")
    public SlotStatusResponse enableSlot(
            @PathVariable String lockerName,
            @PathVariable @Min(1) int column,
            @PathVariable @Min(1) int row) {
        return lockerService.enableSlot(lockerName, column, row);
    }

    @PostMapping("/{lockerName}/pickup")
    @Operation(summary = "Release slot via pickup code",
               description = "Validates a 6-digit pickup code entered at the locker keypad and releases the slot")
    public ReleaseResponse releaseByPickupCode(
            @PathVariable String lockerName,
            @Valid @RequestBody PickupCodeRequest request) {
        return packageAllocationService.releaseByPickupCode(lockerName, request);
    }
}

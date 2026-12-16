package com.smartlocker.controller;

import com.smartlocker.dto.request.AllocatePackageRequest;
import com.smartlocker.dto.response.AllocationResponse;
import com.smartlocker.dto.response.PackageLocationResponse;
import com.smartlocker.dto.response.ReleaseResponse;
import com.smartlocker.service.PackageAllocationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/packages")
@RequiredArgsConstructor
@Tag(name = "Package Allocation", description = "Allocate, release, and locate packages in the locker system")
public class PackageController {

    private final PackageAllocationService packageAllocationService;

    @PostMapping("/allocate")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Allocate a locker slot for a package",
               description = "Finds the best-fit available slot (smallest volume that fits the package) in a compatible temperature zone and assigns it")
    public AllocationResponse allocateSlot(@Valid @RequestBody AllocatePackageRequest request) {
        return packageAllocationService.allocateSlot(request);
    }

    @PostMapping("/{trackingNumber}/release")
    @Operation(summary = "Release a slot by tracking number",
               description = "Marks the slot as available again and records the pickup timestamp")
    public ReleaseResponse releaseByTrackingNumber(@PathVariable String trackingNumber) {
        return packageAllocationService.releaseByTrackingNumber(trackingNumber);
    }

    @GetMapping("/{trackingNumber}")
    @Operation(summary = "Find a package by tracking number",
               description = "Returns the locker and slot where the package is (or was) stored, along with its current status")
    public PackageLocationResponse findPackage(@PathVariable String trackingNumber) {
        return packageAllocationService.findPackage(trackingNumber);
    }
}

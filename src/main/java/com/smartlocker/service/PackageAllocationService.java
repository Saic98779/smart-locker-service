package com.smartlocker.service;

import com.smartlocker.dto.request.AllocatePackageRequest;
import com.smartlocker.dto.request.PickupCodeRequest;
import com.smartlocker.dto.response.AllocationResponse;
import com.smartlocker.dto.response.PackageLocationResponse;
import com.smartlocker.dto.response.ReleaseResponse;

public interface PackageAllocationService {

    /**
     * Allocates the best-fit available slot for the given package.
     * Best-fit = smallest slot by volume that can physically contain the package
     * and whose locker is in the matching temperature zone.
     */
    AllocationResponse allocateSlot(AllocatePackageRequest request);

    /** Releases a slot by tracking number, recording the pickup timestamp. */
    ReleaseResponse releaseByTrackingNumber(String trackingNumber);

    /** Finds the current or historical location of a package by tracking number. */
    PackageLocationResponse findPackage(String trackingNumber);

    /**
     * Validates a 6-digit pickup code entered at the given locker's keypad
     * and releases the matching slot.
     */
    ReleaseResponse releaseByPickupCode(String lockerName, PickupCodeRequest request);
}

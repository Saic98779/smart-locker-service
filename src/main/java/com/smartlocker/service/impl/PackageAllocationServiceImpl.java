package com.smartlocker.service.impl;

import com.smartlocker.domain.entity.Slot;
import com.smartlocker.domain.entity.SlotOccupancy;
import com.smartlocker.domain.enums.PackageStatus;
import com.smartlocker.domain.enums.SlotStatus;
import com.smartlocker.dto.request.AllocatePackageRequest;
import com.smartlocker.dto.request.PickupCodeRequest;
import com.smartlocker.dto.response.AllocationResponse;
import com.smartlocker.dto.response.PackageLocationResponse;
import com.smartlocker.dto.response.ReleaseResponse;
import com.smartlocker.exception.*;
import com.smartlocker.repository.LockerUnitRepository;
import com.smartlocker.repository.SlotOccupancyRepository;
import com.smartlocker.repository.SlotRepository;
import com.smartlocker.service.PackageAllocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.concurrent.ThreadLocalRandom;

@Service
@RequiredArgsConstructor
public class PackageAllocationServiceImpl implements PackageAllocationService {

    private final LockerUnitRepository lockerUnitRepository;
    private final SlotRepository slotRepository;
    private final SlotOccupancyRepository slotOccupancyRepository;

    @Override
    @Transactional
    public AllocationResponse allocateSlot(AllocatePackageRequest request) {
        if (slotOccupancyRepository.existsByTrackingNumber(request.trackingNumber())) {
            throw new DuplicateTrackingNumberException(
                    "Package with tracking number '%s' is already allocated to a locker"
                            .formatted(request.trackingNumber()));
        }

        Slot bestFit = slotRepository
                .findAvailableCompatibleSlots(
                        SlotStatus.AVAILABLE,
                        request.temperatureZone(),
                        request.widthMm(),
                        request.heightMm(),
                        request.depthMm())
                .stream()
                .min(Comparator.comparingLong(Slot::volume))
                .orElseThrow(() -> new NoAvailableSlotException(
                        "No available %s slot found that fits %dx%dx%d mm"
                                .formatted(request.temperatureZone(),
                                        request.widthMm(), request.heightMm(), request.depthMm())));

        LocalDateTime now = LocalDateTime.now();
        String pickupCode = generatePickupCode();

        SlotOccupancy occupancy = SlotOccupancy.builder()
                .trackingNumber(request.trackingNumber())
                .recipientName(request.recipientName())
                .widthMm(request.widthMm())
                .heightMm(request.heightMm())
                .depthMm(request.depthMm())
                .temperatureZone(request.temperatureZone())
                .slot(bestFit)
                .storedAt(now)
                .pickupCode(pickupCode)
                .build();

        bestFit.setStatus(SlotStatus.OCCUPIED);
        slotRepository.save(bestFit);
        slotOccupancyRepository.save(occupancy);

        return new AllocationResponse(
                occupancy.getTrackingNumber(),
                bestFit.getLockerUnit().getName(),
                bestFit.getColumn(),
                bestFit.getRow(),
                pickupCode,
                now);
    }

    @Override
    @Transactional
    public ReleaseResponse releaseByTrackingNumber(String trackingNumber) {
        SlotOccupancy occupancy = findActiveOccupancyOrThrow(trackingNumber);
        return release(occupancy);
    }

    @Override
    @Transactional(readOnly = true)
    public PackageLocationResponse findPackage(String trackingNumber) {
        SlotOccupancy occupancy = slotOccupancyRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new PackageNotFoundException(
                        "Package not found with tracking number: '%s'".formatted(trackingNumber)));

        PackageStatus status = occupancy.getPickedUpAt() == null
                ? PackageStatus.STORED
                : PackageStatus.PICKED_UP;

        Slot slot = occupancy.getSlot();
        return new PackageLocationResponse(
                occupancy.getTrackingNumber(),
                occupancy.getRecipientName(),
                slot.getLockerUnit().getName(),
                slot.getColumn(),
                slot.getRow(),
                status,
                occupancy.getStoredAt(),
                occupancy.getPickedUpAt());
    }

    @Override
    @Transactional
    public ReleaseResponse releaseByPickupCode(String lockerName, PickupCodeRequest request) {
        if (!lockerUnitRepository.existsByName(lockerName)) {
            throw new LockerNotFoundException("Locker not found: '%s'".formatted(lockerName));
        }

        SlotOccupancy occupancy = slotOccupancyRepository
                .findActiveOccupancyByPickupCodeAndLockerName(request.pickupCode(), lockerName)
                .orElseThrow(() -> new InvalidPickupCodeException(
                        "Invalid pickup code '%s' for locker '%s'"
                                .formatted(request.pickupCode(), lockerName)));

        return release(occupancy);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private SlotOccupancy findActiveOccupancyOrThrow(String trackingNumber) {
        SlotOccupancy occupancy = slotOccupancyRepository.findByTrackingNumber(trackingNumber)
                .orElseThrow(() -> new PackageNotFoundException(
                        "Package not found with tracking number: '%s'".formatted(trackingNumber)));

        if (occupancy.getPickedUpAt() != null) {
            throw new InvalidSlotStateException(
                    "Package '%s' has already been picked up at %s"
                            .formatted(trackingNumber, occupancy.getPickedUpAt()));
        }

        return occupancy;
    }

    private ReleaseResponse release(SlotOccupancy occupancy) {
        LocalDateTime pickedUpAt = LocalDateTime.now();
        occupancy.setPickedUpAt(pickedUpAt);

        Slot slot = occupancy.getSlot();
        slot.setStatus(SlotStatus.AVAILABLE);

        slotOccupancyRepository.save(occupancy);
        slotRepository.save(slot);

        return new ReleaseResponse(
                occupancy.getTrackingNumber(),
                slot.getLockerUnit().getName(),
                slot.getColumn(),
                slot.getRow(),
                pickedUpAt);
    }

    /** Generates a zero-padded 6-digit numeric pickup code (000000–999999). */
    private String generatePickupCode() {
        return String.format("%06d", ThreadLocalRandom.current().nextInt(1_000_000));
    }
}

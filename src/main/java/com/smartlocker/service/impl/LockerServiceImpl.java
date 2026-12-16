package com.smartlocker.service.impl;

import com.smartlocker.domain.entity.LockerUnit;
import com.smartlocker.domain.entity.Slot;
import com.smartlocker.domain.entity.SlotOccupancy;
import com.smartlocker.domain.enums.SlotStatus;
import com.smartlocker.dto.request.RegisterLockerRequest;
import com.smartlocker.dto.response.*;
import com.smartlocker.exception.*;
import com.smartlocker.repository.LockerUnitRepository;
import com.smartlocker.repository.SlotOccupancyRepository;
import com.smartlocker.repository.SlotRepository;
import com.smartlocker.service.LockerService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class LockerServiceImpl implements LockerService {

    private final LockerUnitRepository lockerUnitRepository;
    private final SlotRepository slotRepository;
    private final SlotOccupancyRepository slotOccupancyRepository;

    @Override
    @Transactional
    public LockerDetailResponse registerLocker(RegisterLockerRequest request) {
        if (lockerUnitRepository.existsByName(request.name())) {
            throw new DuplicateLockerNameException(
                    "A locker with the name '%s' already exists".formatted(request.name()));
        }

        validateNoDuplicateSlotCoordinates(request);

        LockerUnit lockerUnit = LockerUnit.builder()
                .name(request.name())
                .temperatureZone(request.temperatureZone())
                .slots(new ArrayList<>())
                .build();

        List<Slot> slots = request.slots().stream()
                .map(def -> Slot.builder()
                        .lockerUnit(lockerUnit)
                        .column(def.column())
                        .row(def.row())
                        .widthMm(def.widthMm())
                        .heightMm(def.heightMm())
                        .depthMm(def.depthMm())
                        .status(SlotStatus.AVAILABLE)
                        .build())
                .toList();

        lockerUnit.getSlots().addAll(slots);

        LockerUnit saved = lockerUnitRepository.save(lockerUnit);
        return toDetailResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<LockerSummaryResponse> getAllLockers() {
        return lockerUnitRepository.findAll().stream()
                .map(this::toSummaryResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LockerDetailResponse getLockerByName(String lockerName) {
        return toDetailResponse(findLockerOrThrow(lockerName));
    }

    @Override
    @Transactional
    public SlotStatusResponse disableSlot(String lockerName, int column, int row) {
        Slot slot = findSlotOrThrow(lockerName, column, row);

        if (slot.getStatus() == SlotStatus.OCCUPIED) {
            throw new InvalidSlotStateException(
                    "Cannot disable an occupied slot at column %d, row %d in locker '%s'"
                            .formatted(column, row, lockerName));
        }
        if (slot.getStatus() == SlotStatus.DISABLED) {
            throw new InvalidSlotStateException(
                    "Slot at column %d, row %d in locker '%s' is already disabled"
                            .formatted(column, row, lockerName));
        }

        slot.setStatus(SlotStatus.DISABLED);
        slotRepository.save(slot);
        return toSlotStatusResponse(lockerName, slot, null);
    }

    @Override
    @Transactional
    public SlotStatusResponse enableSlot(String lockerName, int column, int row) {
        Slot slot = findSlotOrThrow(lockerName, column, row);

        if (slot.getStatus() != SlotStatus.DISABLED) {
            throw new InvalidSlotStateException(
                    "Slot at column %d, row %d in locker '%s' is not disabled (current status: %s)"
                            .formatted(column, row, lockerName, slot.getStatus()));
        }

        slot.setStatus(SlotStatus.AVAILABLE);
        slotRepository.save(slot);
        return toSlotStatusResponse(lockerName, slot, null);
    }

    @Override
    @Transactional(readOnly = true)
    public SlotStatusResponse getSlotStatus(String lockerName, int column, int row) {
        Slot slot = findSlotOrThrow(lockerName, column, row);

        OccupancyInfo occupancyInfo = null;
        if (slot.getStatus() == SlotStatus.OCCUPIED) {
            occupancyInfo = slotOccupancyRepository.findActiveBySlotId(slot.getId())
                    .map(this::toOccupancyInfo)
                    .orElse(null);
        }

        return toSlotStatusResponse(lockerName, slot, occupancyInfo);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private void validateNoDuplicateSlotCoordinates(RegisterLockerRequest request) {
        Set<String> seen = new HashSet<>();
        request.slots().forEach(def -> {
            String key = def.column() + ":" + def.row();
            if (!seen.add(key)) {
                throw new InvalidSlotStateException(
                        "Duplicate slot definition at column %d, row %d"
                                .formatted(def.column(), def.row()));
            }
        });
    }

    private LockerUnit findLockerOrThrow(String lockerName) {
        return lockerUnitRepository.findByName(lockerName)
                .orElseThrow(() -> new LockerNotFoundException(
                        "Locker not found: '%s'".formatted(lockerName)));
    }

    private Slot findSlotOrThrow(String lockerName, int column, int row) {
        findLockerOrThrow(lockerName); // ensures the locker exists before looking for a slot
        return slotRepository.findByLockerUnitNameAndColumnAndRow(lockerName, column, row)
                .orElseThrow(() -> new SlotNotFoundException(
                        "Slot not found at column %d, row %d in locker '%s'"
                                .formatted(column, row, lockerName)));
    }

    private LockerSummaryResponse toSummaryResponse(LockerUnit locker) {
        List<Slot> slots = locker.getSlots();
        long available = slots.stream().filter(s -> s.getStatus() == SlotStatus.AVAILABLE).count();
        long occupied  = slots.stream().filter(s -> s.getStatus() == SlotStatus.OCCUPIED).count();
        long disabled  = slots.stream().filter(s -> s.getStatus() == SlotStatus.DISABLED).count();

        return new LockerSummaryResponse(
                locker.getId(), locker.getName(), locker.getTemperatureZone(),
                slots.size(), (int) available, (int) occupied, (int) disabled);
    }

    private LockerDetailResponse toDetailResponse(LockerUnit locker) {
        List<SlotSummaryResponse> slotResponses = locker.getSlots().stream()
                .map(s -> new SlotSummaryResponse(
                        s.getColumn(), s.getRow(),
                        s.getWidthMm(), s.getHeightMm(), s.getDepthMm(),
                        s.getStatus()))
                .toList();

        long available = slotResponses.stream().filter(s -> s.status() == SlotStatus.AVAILABLE).count();
        long occupied  = slotResponses.stream().filter(s -> s.status() == SlotStatus.OCCUPIED).count();
        long disabled  = slotResponses.stream().filter(s -> s.status() == SlotStatus.DISABLED).count();

        return new LockerDetailResponse(
                locker.getId(), locker.getName(), locker.getTemperatureZone(),
                slotResponses.size(), (int) available, (int) occupied, (int) disabled,
                slotResponses);
    }

    private SlotStatusResponse toSlotStatusResponse(String lockerName, Slot slot, OccupancyInfo occupancyInfo) {
        return new SlotStatusResponse(
                lockerName,
                slot.getColumn(), slot.getRow(),
                slot.getWidthMm(), slot.getHeightMm(), slot.getDepthMm(),
                slot.getStatus(),
                occupancyInfo);
    }

    private OccupancyInfo toOccupancyInfo(SlotOccupancy occupancy) {
        return new OccupancyInfo(
                occupancy.getTrackingNumber(),
                occupancy.getRecipientName(),
                occupancy.getWidthMm(),
                occupancy.getHeightMm(),
                occupancy.getDepthMm(),
                occupancy.getTemperatureZone(),
                occupancy.getStoredAt(),
                occupancy.getPickupCode());
    }
}

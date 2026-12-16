package com.smartlocker.service;

import com.smartlocker.domain.entity.LockerUnit;
import com.smartlocker.domain.entity.Slot;
import com.smartlocker.domain.entity.SlotOccupancy;
import com.smartlocker.domain.enums.PackageStatus;
import com.smartlocker.domain.enums.SlotStatus;
import com.smartlocker.domain.enums.TemperatureZone;
import com.smartlocker.dto.request.AllocatePackageRequest;
import com.smartlocker.dto.request.PickupCodeRequest;
import com.smartlocker.dto.response.AllocationResponse;
import com.smartlocker.dto.response.PackageLocationResponse;
import com.smartlocker.dto.response.ReleaseResponse;
import com.smartlocker.exception.*;
import com.smartlocker.repository.LockerUnitRepository;
import com.smartlocker.repository.SlotOccupancyRepository;
import com.smartlocker.repository.SlotRepository;
import com.smartlocker.service.impl.PackageAllocationServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PackageAllocationServiceTest {

    @Mock private LockerUnitRepository lockerUnitRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private SlotOccupancyRepository slotOccupancyRepository;

    @InjectMocks private PackageAllocationServiceImpl packageAllocationService;

    // -------------------------------------------------------------------------
    // allocateSlot
    // -------------------------------------------------------------------------

    @Test
    void allocateSlot_bestFitSelected_returnsAllocationResponse() {
        AllocatePackageRequest request = new AllocatePackageRequest(
                "PKG-001", "Alice Smith", 200, 300, 400, TemperatureZone.AMBIENT);

        LockerUnit locker = buildLocker("lobby-A", TemperatureZone.AMBIENT);

        // Two compatible slots; small one has less volume — should be selected
        Slot smallSlot = buildSlot(1L, locker, 1, 1, 210, 310, 410, SlotStatus.AVAILABLE);
        Slot largeSlot = buildSlot(2L, locker, 1, 2, 500, 600, 700, SlotStatus.AVAILABLE);

        when(slotOccupancyRepository.existsByTrackingNumber("PKG-001")).thenReturn(false);
        when(slotRepository.findAvailableCompatibleSlots(SlotStatus.AVAILABLE, TemperatureZone.AMBIENT, 200, 300, 400))
                .thenReturn(List.of(largeSlot, smallSlot)); // order doesn't matter — service picks min volume
        when(slotRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(slotOccupancyRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        AllocationResponse response = packageAllocationService.allocateSlot(request);

        assertThat(response.trackingNumber()).isEqualTo("PKG-001");
        assertThat(response.lockerName()).isEqualTo("lobby-A");
        assertThat(response.column()).isEqualTo(1);
        assertThat(response.row()).isEqualTo(1); // smallSlot at (1,1)
        assertThat(response.pickupCode()).matches("\\d{6}");
        assertThat(smallSlot.getStatus()).isEqualTo(SlotStatus.OCCUPIED);
    }

    @Test
    void allocateSlot_duplicateTrackingNumber_throwsDuplicateTrackingNumberException() {
        AllocatePackageRequest request = new AllocatePackageRequest(
                "PKG-DUPE", "Bob", 100, 100, 100, TemperatureZone.AMBIENT);

        when(slotOccupancyRepository.existsByTrackingNumber("PKG-DUPE")).thenReturn(true);

        assertThatThrownBy(() -> packageAllocationService.allocateSlot(request))
                .isInstanceOf(DuplicateTrackingNumberException.class)
                .hasMessageContaining("PKG-DUPE");
    }

    @Test
    void allocateSlot_noCompatibleSlot_throwsNoAvailableSlotException() {
        AllocatePackageRequest request = new AllocatePackageRequest(
                "PKG-BIG", "Carol", 9999, 9999, 9999, TemperatureZone.FROZEN);

        when(slotOccupancyRepository.existsByTrackingNumber("PKG-BIG")).thenReturn(false);
        when(slotRepository.findAvailableCompatibleSlots(SlotStatus.AVAILABLE, TemperatureZone.FROZEN, 9999, 9999, 9999))
                .thenReturn(List.of());

        assertThatThrownBy(() -> packageAllocationService.allocateSlot(request))
                .isInstanceOf(NoAvailableSlotException.class)
                .hasMessageContaining("FROZEN");
    }

    // -------------------------------------------------------------------------
    // releaseByTrackingNumber
    // -------------------------------------------------------------------------

    @Test
    void releaseByTrackingNumber_activePackage_releasesSlot() {
        LockerUnit locker = buildLocker("lobby-A", TemperatureZone.AMBIENT);
        Slot slot = buildSlot(1L, locker, 1, 1, 300, 400, 500, SlotStatus.OCCUPIED);

        SlotOccupancy occupancy = buildOccupancy("PKG-001", slot, null);

        when(slotOccupancyRepository.findByTrackingNumber("PKG-001")).thenReturn(Optional.of(occupancy));
        when(slotOccupancyRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(slotRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReleaseResponse response = packageAllocationService.releaseByTrackingNumber("PKG-001");

        assertThat(response.trackingNumber()).isEqualTo("PKG-001");
        assertThat(response.lockerName()).isEqualTo("lobby-A");
        assertThat(response.pickedUpAt()).isNotNull();
        assertThat(slot.getStatus()).isEqualTo(SlotStatus.AVAILABLE);
        assertThat(occupancy.getPickedUpAt()).isNotNull();
    }

    @Test
    void releaseByTrackingNumber_alreadyPickedUp_throwsInvalidSlotStateException() {
        LockerUnit locker = buildLocker("lobby-A", TemperatureZone.AMBIENT);
        Slot slot = buildSlot(1L, locker, 1, 1, 300, 400, 500, SlotStatus.AVAILABLE);

        SlotOccupancy occupancy = buildOccupancy("PKG-001", slot, LocalDateTime.now().minusHours(1));

        when(slotOccupancyRepository.findByTrackingNumber("PKG-001")).thenReturn(Optional.of(occupancy));

        assertThatThrownBy(() -> packageAllocationService.releaseByTrackingNumber("PKG-001"))
                .isInstanceOf(InvalidSlotStateException.class)
                .hasMessageContaining("already been picked up");
    }

    @Test
    void releaseByTrackingNumber_packageNotFound_throwsPackageNotFoundException() {
        when(slotOccupancyRepository.findByTrackingNumber("UNKNOWN")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> packageAllocationService.releaseByTrackingNumber("UNKNOWN"))
                .isInstanceOf(PackageNotFoundException.class);
    }

    // -------------------------------------------------------------------------
    // findPackage
    // -------------------------------------------------------------------------

    @Test
    void findPackage_activePackage_returnsStoredStatus() {
        LockerUnit locker = buildLocker("lobby-A", TemperatureZone.AMBIENT);
        Slot slot = buildSlot(1L, locker, 2, 3, 300, 400, 500, SlotStatus.OCCUPIED);

        SlotOccupancy occupancy = buildOccupancy("PKG-001", slot, null);

        when(slotOccupancyRepository.findByTrackingNumber("PKG-001")).thenReturn(Optional.of(occupancy));

        PackageLocationResponse response = packageAllocationService.findPackage("PKG-001");

        assertThat(response.trackingNumber()).isEqualTo("PKG-001");
        assertThat(response.lockerName()).isEqualTo("lobby-A");
        assertThat(response.column()).isEqualTo(2);
        assertThat(response.row()).isEqualTo(3);
        assertThat(response.packageStatus()).isEqualTo(PackageStatus.STORED);
        assertThat(response.pickedUpAt()).isNull();
    }

    @Test
    void findPackage_pickedUpPackage_returnsPickedUpStatus() {
        LockerUnit locker = buildLocker("lobby-A", TemperatureZone.AMBIENT);
        Slot slot = buildSlot(1L, locker, 1, 1, 300, 400, 500, SlotStatus.AVAILABLE);

        LocalDateTime pickedUpAt = LocalDateTime.now().minusHours(2);
        SlotOccupancy occupancy = buildOccupancy("PKG-OLD", slot, pickedUpAt);

        when(slotOccupancyRepository.findByTrackingNumber("PKG-OLD")).thenReturn(Optional.of(occupancy));

        PackageLocationResponse response = packageAllocationService.findPackage("PKG-OLD");

        assertThat(response.packageStatus()).isEqualTo(PackageStatus.PICKED_UP);
        assertThat(response.pickedUpAt()).isEqualTo(pickedUpAt);
    }

    // -------------------------------------------------------------------------
    // releaseByPickupCode
    // -------------------------------------------------------------------------

    @Test
    void releaseByPickupCode_validCode_releasesSlot() {
        LockerUnit locker = buildLocker("lobby-A", TemperatureZone.AMBIENT);
        Slot slot = buildSlot(1L, locker, 1, 1, 300, 400, 500, SlotStatus.OCCUPIED);
        SlotOccupancy occupancy = buildOccupancy("PKG-001", slot, null);
        occupancy.setPickupCode("123456");

        PickupCodeRequest codeRequest = new PickupCodeRequest("123456");

        when(lockerUnitRepository.existsByName("lobby-A")).thenReturn(true);
        when(slotOccupancyRepository.findActiveOccupancyByPickupCodeAndLockerName("123456", "lobby-A"))
                .thenReturn(Optional.of(occupancy));
        when(slotOccupancyRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(slotRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReleaseResponse response = packageAllocationService.releaseByPickupCode("lobby-A", codeRequest);

        assertThat(response.trackingNumber()).isEqualTo("PKG-001");
        assertThat(slot.getStatus()).isEqualTo(SlotStatus.AVAILABLE);
    }

    @Test
    void releaseByPickupCode_invalidCode_throwsInvalidPickupCodeException() {
        PickupCodeRequest codeRequest = new PickupCodeRequest("000000");

        when(lockerUnitRepository.existsByName("lobby-A")).thenReturn(true);
        when(slotOccupancyRepository.findActiveOccupancyByPickupCodeAndLockerName("000000", "lobby-A"))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> packageAllocationService.releaseByPickupCode("lobby-A", codeRequest))
                .isInstanceOf(InvalidPickupCodeException.class);
    }

    @Test
    void releaseByPickupCode_unknownLocker_throwsLockerNotFoundException() {
        PickupCodeRequest codeRequest = new PickupCodeRequest("123456");

        when(lockerUnitRepository.existsByName("ghost-locker")).thenReturn(false);

        assertThatThrownBy(() -> packageAllocationService.releaseByPickupCode("ghost-locker", codeRequest))
                .isInstanceOf(LockerNotFoundException.class);
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private LockerUnit buildLocker(String name, TemperatureZone zone) {
        return LockerUnit.builder().id(1L).name(name).temperatureZone(zone).slots(List.of()).build();
    }

    private Slot buildSlot(Long id, LockerUnit locker, int col, int row, int w, int h, int d, SlotStatus status) {
        return Slot.builder()
                .id(id).lockerUnit(locker).column(col).row(row)
                .widthMm(w).heightMm(h).depthMm(d).status(status).build();
    }

    private SlotOccupancy buildOccupancy(String trackingNumber, Slot slot, LocalDateTime pickedUpAt) {
        return SlotOccupancy.builder()
                .id(1L)
                .trackingNumber(trackingNumber)
                .recipientName("Test Recipient")
                .widthMm(100).heightMm(100).depthMm(100)
                .temperatureZone(TemperatureZone.AMBIENT)
                .slot(slot)
                .storedAt(LocalDateTime.now().minusDays(1))
                .pickedUpAt(pickedUpAt)
                .pickupCode("123456")
                .build();
    }
}

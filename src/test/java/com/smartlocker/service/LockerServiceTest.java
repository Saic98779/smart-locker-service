package com.smartlocker.service;

import com.smartlocker.domain.entity.LockerUnit;
import com.smartlocker.domain.entity.Slot;
import com.smartlocker.domain.enums.SlotStatus;
import com.smartlocker.domain.enums.TemperatureZone;
import com.smartlocker.dto.request.RegisterLockerRequest;
import com.smartlocker.dto.request.SlotDefinitionRequest;
import com.smartlocker.dto.response.LockerDetailResponse;
import com.smartlocker.dto.response.LockerSummaryResponse;
import com.smartlocker.dto.response.SlotStatusResponse;
import com.smartlocker.exception.*;
import com.smartlocker.repository.LockerUnitRepository;
import com.smartlocker.repository.SlotOccupancyRepository;
import com.smartlocker.repository.SlotRepository;
import com.smartlocker.service.impl.LockerServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LockerServiceTest {

    @Mock private LockerUnitRepository lockerUnitRepository;
    @Mock private SlotRepository slotRepository;
    @Mock private SlotOccupancyRepository slotOccupancyRepository;

    @InjectMocks private LockerServiceImpl lockerService;

    // -------------------------------------------------------------------------
    // registerLocker
    // -------------------------------------------------------------------------

    @Test
    void registerLocker_success_returnsLockerDetail() {
        RegisterLockerRequest request = new RegisterLockerRequest(
                "lobby-A", TemperatureZone.AMBIENT,
                List.of(new SlotDefinitionRequest(1, 1, 300, 400, 500)));

        when(lockerUnitRepository.existsByName("lobby-A")).thenReturn(false);

        LockerUnit savedLocker = buildLocker(1L, "lobby-A", TemperatureZone.AMBIENT,
                List.of(buildSlot(1L, 1, 1, 300, 400, 500, SlotStatus.AVAILABLE)));
        when(lockerUnitRepository.save(any(LockerUnit.class))).thenReturn(savedLocker);

        LockerDetailResponse response = lockerService.registerLocker(request);

        assertThat(response.name()).isEqualTo("lobby-A");
        assertThat(response.temperatureZone()).isEqualTo(TemperatureZone.AMBIENT);
        assertThat(response.totalSlots()).isEqualTo(1);
        assertThat(response.availableSlots()).isEqualTo(1);
        assertThat(response.slots()).hasSize(1);
    }

    @Test
    void registerLocker_duplicateName_throwsDuplicateLockerNameException() {
        RegisterLockerRequest request = new RegisterLockerRequest(
                "lobby-A", TemperatureZone.AMBIENT,
                List.of(new SlotDefinitionRequest(1, 1, 300, 400, 500)));

        when(lockerUnitRepository.existsByName("lobby-A")).thenReturn(true);

        assertThatThrownBy(() -> lockerService.registerLocker(request))
                .isInstanceOf(DuplicateLockerNameException.class)
                .hasMessageContaining("lobby-A");
    }

    @Test
    void registerLocker_duplicateSlotCoordinates_throwsInvalidSlotStateException() {
        RegisterLockerRequest request = new RegisterLockerRequest(
                "lobby-B", TemperatureZone.AMBIENT,
                List.of(
                        new SlotDefinitionRequest(1, 1, 300, 400, 500),
                        new SlotDefinitionRequest(1, 1, 200, 300, 400) // duplicate
                ));

        when(lockerUnitRepository.existsByName("lobby-B")).thenReturn(false);

        assertThatThrownBy(() -> lockerService.registerLocker(request))
                .isInstanceOf(InvalidSlotStateException.class)
                .hasMessageContaining("Duplicate slot definition");
    }

    // -------------------------------------------------------------------------
    // getAllLockers
    // -------------------------------------------------------------------------

    @Test
    void getAllLockers_returnsAllLockers() {
        LockerUnit locker1 = buildLocker(1L, "lobby-A", TemperatureZone.AMBIENT,
                List.of(buildSlot(1L, 1, 1, 300, 400, 500, SlotStatus.AVAILABLE)));
        LockerUnit locker2 = buildLocker(2L, "kitchen-B", TemperatureZone.CHILLED,
                List.of(buildSlot(2L, 1, 1, 200, 200, 300, SlotStatus.OCCUPIED)));

        when(lockerUnitRepository.findAll()).thenReturn(List.of(locker1, locker2));

        List<LockerSummaryResponse> responses = lockerService.getAllLockers();

        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).name()).isEqualTo("lobby-A");
        assertThat(responses.get(0).availableSlots()).isEqualTo(1);
        assertThat(responses.get(1).name()).isEqualTo("kitchen-B");
        assertThat(responses.get(1).occupiedSlots()).isEqualTo(1);
    }

    // -------------------------------------------------------------------------
    // disableSlot
    // -------------------------------------------------------------------------

    @Test
    void disableSlot_availableSlot_setsStatusToDisabled() {
        LockerUnit locker = buildLocker(1L, "lobby-A", TemperatureZone.AMBIENT, new ArrayList<>());
        Slot slot = buildSlot(10L, 1, 1, 300, 400, 500, SlotStatus.AVAILABLE);
        slot.setLockerUnit(locker);

        when(lockerUnitRepository.findByName("lobby-A")).thenReturn(Optional.of(locker));
        when(slotRepository.findByLockerUnitNameAndColumnAndRow("lobby-A", 1, 1))
                .thenReturn(Optional.of(slot));
        when(slotRepository.save(slot)).thenReturn(slot);

        SlotStatusResponse response = lockerService.disableSlot("lobby-A", 1, 1);

        assertThat(response.status()).isEqualTo(SlotStatus.DISABLED);
        verify(slotRepository).save(slot);
    }

    @Test
    void disableSlot_occupiedSlot_throwsInvalidSlotStateException() {
        LockerUnit locker = buildLocker(1L, "lobby-A", TemperatureZone.AMBIENT, new ArrayList<>());
        Slot slot = buildSlot(10L, 1, 1, 300, 400, 500, SlotStatus.OCCUPIED);
        slot.setLockerUnit(locker);

        when(lockerUnitRepository.findByName("lobby-A")).thenReturn(Optional.of(locker));
        when(slotRepository.findByLockerUnitNameAndColumnAndRow("lobby-A", 1, 1))
                .thenReturn(Optional.of(slot));

        assertThatThrownBy(() -> lockerService.disableSlot("lobby-A", 1, 1))
                .isInstanceOf(InvalidSlotStateException.class)
                .hasMessageContaining("occupied");
    }

    @Test
    void disableSlot_lockerNotFound_throwsLockerNotFoundException() {
        when(lockerUnitRepository.findByName("unknown")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> lockerService.disableSlot("unknown", 1, 1))
                .isInstanceOf(LockerNotFoundException.class);
    }

    // -------------------------------------------------------------------------
    // enableSlot
    // -------------------------------------------------------------------------

    @Test
    void enableSlot_disabledSlot_setsStatusToAvailable() {
        LockerUnit locker = buildLocker(1L, "lobby-A", TemperatureZone.AMBIENT, new ArrayList<>());
        Slot slot = buildSlot(10L, 1, 1, 300, 400, 500, SlotStatus.DISABLED);
        slot.setLockerUnit(locker);

        when(lockerUnitRepository.findByName("lobby-A")).thenReturn(Optional.of(locker));
        when(slotRepository.findByLockerUnitNameAndColumnAndRow("lobby-A", 1, 1))
                .thenReturn(Optional.of(slot));
        when(slotRepository.save(slot)).thenReturn(slot);

        SlotStatusResponse response = lockerService.enableSlot("lobby-A", 1, 1);

        assertThat(response.status()).isEqualTo(SlotStatus.AVAILABLE);
    }

    @Test
    void enableSlot_availableSlot_throwsInvalidSlotStateException() {
        LockerUnit locker = buildLocker(1L, "lobby-A", TemperatureZone.AMBIENT, new ArrayList<>());
        Slot slot = buildSlot(10L, 1, 1, 300, 400, 500, SlotStatus.AVAILABLE);
        slot.setLockerUnit(locker);

        when(lockerUnitRepository.findByName("lobby-A")).thenReturn(Optional.of(locker));
        when(slotRepository.findByLockerUnitNameAndColumnAndRow("lobby-A", 1, 1))
                .thenReturn(Optional.of(slot));

        assertThatThrownBy(() -> lockerService.enableSlot("lobby-A", 1, 1))
                .isInstanceOf(InvalidSlotStateException.class)
                .hasMessageContaining("not disabled");
    }

    // -------------------------------------------------------------------------
    // getSlotStatus
    // -------------------------------------------------------------------------

    @Test
    void getSlotStatus_availableSlot_returnsStatusWithNullOccupancy() {
        LockerUnit locker = buildLocker(1L, "lobby-A", TemperatureZone.AMBIENT, new ArrayList<>());
        Slot slot = buildSlot(10L, 1, 1, 300, 400, 500, SlotStatus.AVAILABLE);
        slot.setLockerUnit(locker);

        when(lockerUnitRepository.findByName("lobby-A")).thenReturn(Optional.of(locker));
        when(slotRepository.findByLockerUnitNameAndColumnAndRow("lobby-A", 1, 1))
                .thenReturn(Optional.of(slot));

        SlotStatusResponse response = lockerService.getSlotStatus("lobby-A", 1, 1);

        assertThat(response.status()).isEqualTo(SlotStatus.AVAILABLE);
        assertThat(response.occupancy()).isNull();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private LockerUnit buildLocker(Long id, String name, TemperatureZone zone, List<Slot> slots) {
        LockerUnit locker = LockerUnit.builder()
                .id(id).name(name).temperatureZone(zone).slots(slots).build();
        slots.forEach(s -> s.setLockerUnit(locker));
        return locker;
    }

    private Slot buildSlot(Long id, int col, int row, int w, int h, int d, SlotStatus status) {
        return Slot.builder()
                .id(id).column(col).row(row)
                .widthMm(w).heightMm(h).depthMm(d)
                .status(status).build();
    }
}

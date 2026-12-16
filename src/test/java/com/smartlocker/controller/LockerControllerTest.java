package com.smartlocker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartlocker.domain.enums.SlotStatus;
import com.smartlocker.domain.enums.TemperatureZone;
import com.smartlocker.dto.request.RegisterLockerRequest;
import com.smartlocker.dto.request.SlotDefinitionRequest;
import com.smartlocker.dto.response.*;
import com.smartlocker.exception.DuplicateLockerNameException;
import com.smartlocker.exception.InvalidSlotStateException;
import com.smartlocker.exception.LockerNotFoundException;
import com.smartlocker.service.LockerService;
import com.smartlocker.service.PackageAllocationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(LockerController.class)
class LockerControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private LockerService lockerService;
    @MockBean private PackageAllocationService packageAllocationService;

    // -------------------------------------------------------------------------
    // POST /api/v1/lockers
    // -------------------------------------------------------------------------

    @Test
    void registerLocker_validRequest_returns201() throws Exception {
        RegisterLockerRequest request = new RegisterLockerRequest(
                "lobby-A", TemperatureZone.AMBIENT,
                List.of(new SlotDefinitionRequest(1, 1, 300, 400, 500)));

        LockerDetailResponse response = new LockerDetailResponse(
                1L, "lobby-A", TemperatureZone.AMBIENT, 1, 1, 0, 0,
                List.of(new SlotSummaryResponse(1, 1, 300, 400, 500, SlotStatus.AVAILABLE)));

        when(lockerService.registerLocker(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/lockers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("lobby-A"))
                .andExpect(jsonPath("$.temperatureZone").value("AMBIENT"))
                .andExpect(jsonPath("$.totalSlots").value(1))
                .andExpect(jsonPath("$.availableSlots").value(1))
                .andExpect(jsonPath("$.slots[0].column").value(1));
    }

    @Test
    void registerLocker_missingName_returns400() throws Exception {
        String body = """
                {
                  "temperatureZone": "AMBIENT",
                  "slots": [{"column":1,"row":1,"widthMm":300,"heightMm":400,"depthMm":500}]
                }
                """;

        mockMvc.perform(post("/api/v1/lockers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"));
    }

    @Test
    void registerLocker_duplicateName_returns409() throws Exception {
        RegisterLockerRequest request = new RegisterLockerRequest(
                "lobby-A", TemperatureZone.AMBIENT,
                List.of(new SlotDefinitionRequest(1, 1, 300, 400, 500)));

        when(lockerService.registerLocker(any()))
                .thenThrow(new DuplicateLockerNameException("A locker with the name 'lobby-A' already exists"));

        mockMvc.perform(post("/api/v1/lockers")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate Locker Name"));
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/lockers
    // -------------------------------------------------------------------------

    @Test
    void getAllLockers_returns200WithList() throws Exception {
        List<LockerSummaryResponse> summaries = List.of(
                new LockerSummaryResponse(1L, "lobby-A", TemperatureZone.AMBIENT, 4, 3, 1, 0));

        when(lockerService.getAllLockers()).thenReturn(summaries);

        mockMvc.perform(get("/api/v1/lockers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("lobby-A"))
                .andExpect(jsonPath("$[0].totalSlots").value(4));
    }

    // -------------------------------------------------------------------------
    // PATCH /api/v1/lockers/{lockerName}/slots/{column}/{row}/disable
    // -------------------------------------------------------------------------

    @Test
    void disableSlot_availableSlot_returns200() throws Exception {
        SlotStatusResponse response = new SlotStatusResponse(
                "lobby-A", 1, 1, 300, 400, 500, SlotStatus.DISABLED, null);

        when(lockerService.disableSlot("lobby-A", 1, 1)).thenReturn(response);

        mockMvc.perform(patch("/api/v1/lockers/lobby-A/slots/1/1/disable"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISABLED"));
    }

    @Test
    void disableSlot_occupiedSlot_returns422() throws Exception {
        when(lockerService.disableSlot("lobby-A", 1, 1))
                .thenThrow(new InvalidSlotStateException("Cannot disable an occupied slot"));

        mockMvc.perform(patch("/api/v1/lockers/lobby-A/slots/1/1/disable"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("Invalid Slot State"));
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/lockers/{lockerName}/slots/{column}/{row}
    // -------------------------------------------------------------------------

    @Test
    void getSlotStatus_unknownLocker_returns404() throws Exception {
        when(lockerService.getSlotStatus(eq("ghost"), eq(1), eq(1)))
                .thenThrow(new LockerNotFoundException("Locker not found: 'ghost'"));

        mockMvc.perform(get("/api/v1/lockers/ghost/slots/1/1"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Locker Not Found"));
    }
}

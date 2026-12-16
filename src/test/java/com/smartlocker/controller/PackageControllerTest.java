package com.smartlocker.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartlocker.domain.enums.PackageStatus;
import com.smartlocker.domain.enums.TemperatureZone;
import com.smartlocker.dto.request.AllocatePackageRequest;
import com.smartlocker.dto.response.AllocationResponse;
import com.smartlocker.dto.response.PackageLocationResponse;
import com.smartlocker.dto.response.ReleaseResponse;
import com.smartlocker.exception.DuplicateTrackingNumberException;
import com.smartlocker.exception.NoAvailableSlotException;
import com.smartlocker.exception.PackageNotFoundException;
import com.smartlocker.service.PackageAllocationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PackageController.class)
class PackageControllerTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;

    @MockBean private PackageAllocationService packageAllocationService;

    // -------------------------------------------------------------------------
    // POST /api/v1/packages/allocate
    // -------------------------------------------------------------------------

    @Test
    void allocateSlot_validRequest_returns201() throws Exception {
        AllocatePackageRequest request = new AllocatePackageRequest(
                "PKG-001", "Alice", 200, 300, 400, TemperatureZone.AMBIENT);

        AllocationResponse response = new AllocationResponse(
                "PKG-001", "lobby-A", 1, 2, "123456", LocalDateTime.now());

        when(packageAllocationService.allocateSlot(any())).thenReturn(response);

        mockMvc.perform(post("/api/v1/packages/allocate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.trackingNumber").value("PKG-001"))
                .andExpect(jsonPath("$.lockerName").value("lobby-A"))
                .andExpect(jsonPath("$.pickupCode").value("123456"));
    }

    @Test
    void allocateSlot_duplicateTrackingNumber_returns409() throws Exception {
        AllocatePackageRequest request = new AllocatePackageRequest(
                "PKG-DUPE", "Bob", 100, 100, 100, TemperatureZone.AMBIENT);

        when(packageAllocationService.allocateSlot(any()))
                .thenThrow(new DuplicateTrackingNumberException("PKG-DUPE is already allocated"));

        mockMvc.perform(post("/api/v1/packages/allocate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Duplicate Tracking Number"));
    }

    @Test
    void allocateSlot_noSlotAvailable_returns422() throws Exception {
        AllocatePackageRequest request = new AllocatePackageRequest(
                "PKG-BIG", "Carol", 9999, 9999, 9999, TemperatureZone.FROZEN);

        when(packageAllocationService.allocateSlot(any()))
                .thenThrow(new NoAvailableSlotException("No available FROZEN slot"));

        mockMvc.perform(post("/api/v1/packages/allocate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.title").value("No Available Slot"));
    }

    @Test
    void allocateSlot_missingField_returns400() throws Exception {
        String body = """
                {
                  "trackingNumber": "PKG-001",
                  "widthMm": 200,
                  "heightMm": 300,
                  "depthMm": 400
                }
                """;

        mockMvc.perform(post("/api/v1/packages/allocate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"));
    }

    // -------------------------------------------------------------------------
    // POST /api/v1/packages/{trackingNumber}/release
    // -------------------------------------------------------------------------

    @Test
    void releaseByTrackingNumber_success_returns200() throws Exception {
        ReleaseResponse response = new ReleaseResponse(
                "PKG-001", "lobby-A", 1, 2, LocalDateTime.now());

        when(packageAllocationService.releaseByTrackingNumber("PKG-001")).thenReturn(response);

        mockMvc.perform(post("/api/v1/packages/PKG-001/release"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.trackingNumber").value("PKG-001"))
                .andExpect(jsonPath("$.lockerName").value("lobby-A"));
    }

    @Test
    void releaseByTrackingNumber_notFound_returns404() throws Exception {
        when(packageAllocationService.releaseByTrackingNumber("UNKNOWN"))
                .thenThrow(new PackageNotFoundException("Package not found: 'UNKNOWN'"));

        mockMvc.perform(post("/api/v1/packages/UNKNOWN/release"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Package Not Found"));
    }

    // -------------------------------------------------------------------------
    // GET /api/v1/packages/{trackingNumber}
    // -------------------------------------------------------------------------

    @Test
    void findPackage_activePackage_returnsStoredStatus() throws Exception {
        PackageLocationResponse response = new PackageLocationResponse(
                "PKG-001", "Alice", "lobby-A", 1, 2,
                PackageStatus.STORED, LocalDateTime.now().minusHours(1), null);

        when(packageAllocationService.findPackage("PKG-001")).thenReturn(response);

        mockMvc.perform(get("/api/v1/packages/PKG-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.packageStatus").value("STORED"))
                .andExpect(jsonPath("$.lockerName").value("lobby-A"));
    }

    @Test
    void findPackage_notFound_returns404() throws Exception {
        when(packageAllocationService.findPackage("GHOST"))
                .thenThrow(new PackageNotFoundException("Package not found: 'GHOST'"));

        mockMvc.perform(get("/api/v1/packages/GHOST"))
                .andExpect(status().isNotFound());
    }
}

package com.smartlocker.domain.entity;

import com.smartlocker.domain.enums.TemperatureZone;
import jakarta.persistence.*;
import lombok.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a physical locker cabinet in the building.
 * Each unit is identified by a unique name and has a fixed temperature zone.
 */
@Entity
@Table(name = "locker_units")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LockerUnit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", unique = true, nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "temperature_zone", nullable = false)
    private TemperatureZone temperatureZone;

    @Builder.Default
    @OneToMany(mappedBy = "lockerUnit", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<Slot> slots = new ArrayList<>();
}
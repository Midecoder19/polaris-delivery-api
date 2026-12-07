package com.polaris.delivery.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.polaris.delivery.enums.BoxState;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A delivery box that can be loaded with items.
 */
@Entity
@Table(name = "boxes")
public class Box {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    @NotBlank(message = "txref is required")
    @Size(max = 20, message = "txref must not exceed 20 characters")
    private String txref;

    @Column(nullable = false)
    @NotNull(message = "weightLimit is required")
    @Min(value = 1, message = "weightLimit must be greater than zero")
    @Max(value = 500, message = "weightLimit must not exceed 500 grams")
    private Integer weightLimit;

    @Column(nullable = false)
    @NotNull(message = "batteryCapacity is required")
    @Min(value = 0, message = "batteryCapacity must be between 0 and 100")
    @Max(value = 100, message = "batteryCapacity must be between 0 and 100")
    private Integer batteryCapacity;

    @Column(nullable = false)
    @Enumerated(EnumType.STRING)
    private BoxState state = BoxState.IDLE;

    @Version
    private Long version;

    @OneToMany(mappedBy = "box", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Item> items = new ArrayList<>();

    public Box() {
    }

    public Box(String txref, Integer weightLimit, Integer batteryCapacity) {
        this.txref = txref;
        this.weightLimit = weightLimit;
        this.batteryCapacity = batteryCapacity;
        this.state = BoxState.IDLE;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTxref() {
        return txref;
    }

    public void setTxref(String txref) {
        this.txref = txref;
    }

    public Integer getWeightLimit() {
        return weightLimit;
    }

    public void setWeightLimit(Integer weightLimit) {
        this.weightLimit = weightLimit;
    }

    public Integer getBatteryCapacity() {
        return batteryCapacity;
    }

    public void setBatteryCapacity(Integer batteryCapacity) {
        this.batteryCapacity = batteryCapacity;
    }

    public BoxState getState() {
        return state;
    }

    public void setState(BoxState state) {
        this.state = state;
    }

    public Long getVersion() {
        return version;
    }

    public void setVersion(Long version) {
        this.version = version;
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }

    public Integer getTotalItemWeight() {
        return items.stream()
                .mapToInt(Item::getWeight)
                .sum();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Box box)) return false;
        return Objects.equals(getTxref(), box.getTxref());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getTxref());
    }
}

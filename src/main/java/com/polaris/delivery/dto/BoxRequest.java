package com.polaris.delivery.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Request to create a new box.
 */
public class BoxRequest {

    @NotBlank(message = "txref is required")
    @Size(max = 20, message = "txref must not exceed 20 characters")
    private String txref;

    @NotNull(message = "weightLimit is required")
    @Min(value = 1, message = "weightLimit must be greater than zero")
    @Max(value = 500, message = "weightLimit must not exceed 500 grams")
    private Integer weightLimit;

    @NotNull(message = "batteryCapacity is required")
    @Min(value = 0, message = "batteryCapacity must be between 0 and 100")
    @Max(value = 100, message = "batteryCapacity must be between 0 and 100")
    private Integer batteryCapacity;

    public BoxRequest() {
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
}

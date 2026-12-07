package com.polaris.delivery.dto;

/**
 * Response describing the battery level and current state of a box.
 */
public class BatteryResponse {

    private String txref;
    private Integer batteryCapacity;
    private String state;

    public BatteryResponse() {
    }

    public BatteryResponse(String txref, Integer batteryCapacity, String state) {
        this.txref = txref;
        this.batteryCapacity = batteryCapacity;
        this.state = state;
    }

    public String getTxref() {
        return txref;
    }

    public void setTxref(String txref) {
        this.txref = txref;
    }

    public Integer getBatteryCapacity() {
        return batteryCapacity;
    }

    public void setBatteryCapacity(Integer batteryCapacity) {
        this.batteryCapacity = batteryCapacity;
    }

    public String getState() {
        return state;
    }

    public void setState(String state) {
        this.state = state;
    }
}

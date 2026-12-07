package com.polaris.delivery.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Request to load a single item into a box.
 */
public class ItemRequest {

    @NotBlank(message = "name is required")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$",
            message = "name must contain only letters, digits, underscores and hyphens")
    private String name;

    @NotNull(message = "weight is required")
    @Min(value = 1, message = "weight must be greater than zero")
    private Integer weight;

    @NotBlank(message = "code is required")
    @Pattern(regexp = "^[A-Z0-9_]+$",
            message = "code must contain only uppercase letters, digits and underscores")
    private String code;

    public ItemRequest() {
    }

    public ItemRequest(String name, Integer weight, String code) {
        this.name = name;
        this.weight = weight;
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Integer getWeight() {
        return weight;
    }

    public void setWeight(Integer weight) {
        this.weight = weight;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }
}

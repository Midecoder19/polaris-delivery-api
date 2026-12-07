package com.polaris.delivery.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * An item loaded into a delivery box.
 */
@Entity
@Table(name = "items")
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    @NotBlank(message = "name is required")
    @Pattern(regexp = "^[A-Za-z0-9_-]+$",
            message = "name must contain only letters, digits, underscores and hyphens")
    private String name;

    @Column(nullable = false)
    @NotNull(message = "weight is required")
    @Min(value = 1, message = "weight must be greater than zero")
    @Max(value = 500, message = "weight must not exceed 500 grams")
    private Integer weight;

    @Column(nullable = false)
    @NotBlank(message = "code is required")
    @Pattern(regexp = "^[A-Z0-9_]+$",
            message = "code must contain only uppercase letters, digits and underscores")
    private String code;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "box_id", nullable = false)
    @JsonIgnore
    private Box box;

    public Item() {
    }

    public Item(String name, Integer weight, String code) {
        this.name = name;
        this.weight = weight;
        this.code = code;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public Box getBox() {
        return box;
    }

    public void setBox(Box box) {
        this.box = box;
    }
}

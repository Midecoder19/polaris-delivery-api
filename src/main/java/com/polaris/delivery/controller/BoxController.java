package com.polaris.delivery.controller;

import com.polaris.delivery.dto.BatteryResponse;
import com.polaris.delivery.dto.BoxRequest;
import com.polaris.delivery.dto.BoxResponse;
import com.polaris.delivery.dto.ItemRequest;
import com.polaris.delivery.dto.ItemResponse;
import com.polaris.delivery.service.BoxService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for box and item operations.
 */
@RestController
@RequestMapping("/api/boxes")
public class BoxController {

    private final BoxService boxService;

    public BoxController(BoxService boxService) {
        this.boxService = boxService;
    }

    /**
     * Create a new box. Initial state is IDLE.
     */
    @PostMapping
    public ResponseEntity<BoxResponse> createBox(@Valid @RequestBody BoxRequest request) {
        BoxResponse response = boxService.createBox(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    /**
     * Load items into a box. All items are saved in a single transaction.
     */
    @PostMapping(value = "/{txref}/items")
    public ResponseEntity<BoxResponse> loadItems(@PathVariable String txref,
                                                 @Valid @RequestBody List<ItemRequest> itemRequests) {
        BoxResponse response = boxService.loadItems(txref, itemRequests);
        return ResponseEntity.ok(response);
    }

    /**
     * Complete loading a box, moving its state from LOADING to LOADED.
     */
    @PostMapping(value = "/{txref}/load/complete")
    public ResponseEntity<BoxResponse> completeLoading(@PathVariable String txref) {
        BoxResponse response = boxService.completeLoading(txref);
        return ResponseEntity.ok(response);
    }

    /**
     * Retrieve all items of a box.
     */
    @GetMapping(value = "/{txref}/items")
    public ResponseEntity<List<ItemResponse>> getItems(@PathVariable String txref) {
        return ResponseEntity.ok(boxService.getItems(txref));
    }

    /**
     * Retrieve boxes eligible for loading (IDLE with battery >= 25%).
     */
    @GetMapping(value = "/available")
    public ResponseEntity<List<BoxResponse>> getAvailableBoxes() {
        return ResponseEntity.ok(boxService.getAvailableBoxes());
    }

    /**
     * Retrieve battery level and state of a box.
     */
    @GetMapping(value = "/{txref}/battery")
    public ResponseEntity<BatteryResponse> getBattery(@PathVariable String txref) {
        return ResponseEntity.ok(boxService.getBattery(txref));
    }

    /**
     * List all boxes.
     */
    @GetMapping
    public ResponseEntity<List<BoxResponse>> getAllBoxes() {
        return ResponseEntity.ok(boxService.getAllBoxes());
    }

    /**
     * Retrieve a single box by txref.
     */
    @GetMapping(value = "/{txref}")
    public ResponseEntity<BoxResponse> getBox(@PathVariable String txref) {
        return ResponseEntity.ok(boxService.getBoxByTxref(txref));
    }
}

package com.polaris.delivery.service;

import com.polaris.delivery.dto.BoxRequest;
import com.polaris.delivery.dto.BoxResponse;
import com.polaris.delivery.dto.BatteryResponse;
import com.polaris.delivery.dto.ItemRequest;
import com.polaris.delivery.dto.ItemResponse;
import com.polaris.delivery.entity.Box;
import com.polaris.delivery.entity.Item;
import com.polaris.delivery.enums.BoxState;
import com.polaris.delivery.exception.BoxNotFoundException;
import com.polaris.delivery.exception.DuplicateTxrefException;
import com.polaris.delivery.exception.InsufficientBatteryException;
import com.polaris.delivery.exception.InvalidBoxStateException;
import com.polaris.delivery.exception.WeightLimitExceededException;
import com.polaris.delivery.repository.BoxRepository;
import com.polaris.delivery.repository.ItemRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Business logic for box and item operations.
 */
@Service
public class BoxService {

    private static final Integer MIN_BATTERY_FOR_LOADING = 25;

    private final BoxRepository boxRepository;
    private final ItemRepository itemRepository;
    private final Validator validator;

    public BoxService(BoxRepository boxRepository, ItemRepository itemRepository, Validator validator) {
        this.boxRepository = boxRepository;
        this.itemRepository = itemRepository;
        this.validator = validator;
    }

    public BoxResponse createBox(BoxRequest request) {
        if (boxRepository.existsByTxref(request.getTxref())) {
            throw new DuplicateTxrefException("A box with txref '" + request.getTxref() + "' already exists.");
        }
        Box box = new Box(request.getTxref(), request.getWeightLimit(), request.getBatteryCapacity());
        Box saved = boxRepository.save(box);
        return toResponse(saved);
    }

    @Transactional
    public BoxResponse loadItems(String txref, List<ItemRequest> itemRequests) {
        Box box = findBoxForUpdate(txref);

        if (box.getState() != BoxState.IDLE) {
            throw new InvalidBoxStateException(
                    "Box '" + txref + "' is in state '" + box.getState() + "'; only IDLE boxes can be loaded.");
        }

        if (box.getBatteryCapacity() < MIN_BATTERY_FOR_LOADING) {
            throw new InsufficientBatteryException(
                    "Box '" + txref + "' battery is at " + box.getBatteryCapacity()
                            + "%, which is below the required 25% to begin loading.");
        }

        if (itemRequests == null || itemRequests.isEmpty()) {
            throw new InvalidBoxStateException("At least one item is required to load a box.");
        }

        for (ItemRequest request : itemRequests) {
            if (request == null) {
                throw new ConstraintViolationException("Item must not be null.", Set.of());
            }
            Set<ConstraintViolation<ItemRequest>> violations = validator.validate(request);
            if (!violations.isEmpty()) {
                throw new ConstraintViolationException("Invalid item.", violations);
            }
        }

        Integer existingWeight = box.getTotalItemWeight();
        Integer incomingWeight = itemRequests.stream()
                .mapToInt(ItemRequest::getWeight)
                .sum();

        if (existingWeight + incomingWeight > box.getWeightLimit()) {
            throw new WeightLimitExceededException(
                    "Total item weight exceeds the box weight limit of " + box.getWeightLimit() + " grams.");
        }

        List<Item> items = itemRequests.stream()
                .map(req -> {
                    Item item = new Item(req.getName(), req.getWeight(), req.getCode());
                    item.setBox(box);
                    return item;
                })
                .collect(Collectors.toList());

        itemRepository.saveAll(items);
        box.getItems().addAll(items);
        box.setState(BoxState.LOADING);
        boxRepository.save(box);

        return toResponse(box);
    }

    @Transactional
    public BoxResponse completeLoading(String txref) {
        Box box = boxRepository.findByTxref(txref)
                .orElseThrow(() -> new BoxNotFoundException("Box with txref '" + txref + "' not found."));

        if (box.getState() != BoxState.LOADING) {
            throw new InvalidBoxStateException(
                    "Box '" + txref + "' is in state '" + box.getState()
                            + "'; only LOADING boxes can complete loading.");
        }

        if (box.getItems() == null || box.getItems().isEmpty()) {
            throw new InvalidBoxStateException(
                    "Box '" + txref + "' has no items; loading cannot be completed.");
        }

        box.setState(BoxState.LOADED);
        Box saved = boxRepository.save(box);
        return toResponse(saved);
    }

    public List<ItemResponse> getItems(String txref) {
        Box box = findBox(txref);
        return box.getItems().stream()
                .map(this::toItemResponse)
                .collect(Collectors.toList());
    }

    public List<BoxResponse> getAvailableBoxes() {
        List<Box> boxes = boxRepository.findByStateAndBatteryCapacityGreaterThanEqual(
                BoxState.IDLE, MIN_BATTERY_FOR_LOADING);
        return boxes.stream().map(this::toResponse).collect(Collectors.toList());
    }

    public BatteryResponse getBattery(String txref) {
        Box box = findBox(txref);
        return new BatteryResponse(box.getTxref(), box.getBatteryCapacity(), box.getState().name());
    }

    public List<BoxResponse> getAllBoxes() {
        return boxRepository.findAll().stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    public BoxResponse getBoxByTxref(String txref) {
        return toResponse(findBox(txref));
    }

    /* package private for tests */ Box findBox(String txref) {
        return boxRepository.findByTxref(txref)
                .orElseThrow(() -> new BoxNotFoundException("Box with txref '" + txref + "' not found."));
    }

    /* package private for tests */ Box findBoxForUpdate(String txref) {
        return boxRepository.findByTxrefForUpdate(txref)
                .orElseThrow(() -> new BoxNotFoundException("Box with txref '" + txref + "' not found."));
    }

    private BoxResponse toResponse(Box box) {
        List<ItemResponse> items = box.getItems().stream()
                .map(this::toItemResponse)
                .collect(Collectors.toList());
        return new BoxResponse(
                box.getId(), box.getTxref(), box.getWeightLimit(), box.getBatteryCapacity(),
                box.getState().name(), items);
    }

    private ItemResponse toItemResponse(Item item) {
        return new ItemResponse(item.getId(), item.getName(), item.getWeight(), item.getCode());
    }
}

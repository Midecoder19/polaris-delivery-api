package com.polaris.delivery;

import com.polaris.delivery.dto.BoxRequest;
import com.polaris.delivery.dto.BoxResponse;
import com.polaris.delivery.dto.ItemRequest;
import com.polaris.delivery.repository.BoxRepository;
import com.polaris.delivery.repository.ItemRepository;
import com.polaris.delivery.entity.Box;
import com.polaris.delivery.enums.BoxState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.DefaultResponseErrorHandler;
import org.springframework.web.client.ResponseErrorHandler;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration tests for the delivery box API against an isolated in-memory H2 database.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class BoxControllerIntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private BoxRepository boxRepository;

    @Autowired
    private ItemRepository itemRepository;

    @BeforeEach
    void cleanUp() {
        itemRepository.deleteAll();
        boxRepository.deleteAll();
        // Capture error responses instead of throwing
        restTemplate.getRestTemplate().setErrorHandler(new ResponseErrorHandler() {
            @Override
            public boolean hasError(org.springframework.http.client.ClientHttpResponse response) throws IOException {
                return false;
            }

            @Override
            public void handleError(org.springframework.http.client.ClientHttpResponse response) throws IOException {
                // no-op
            }
        });
    }

    private String url(String path) {
        return "http://localhost:" + port + "/api" + path;
    }

    @Test
    void createBoxSucceeds() {
        BoxRequest request = new BoxRequest();
        request.setTxref("BOX001");
        request.setWeightLimit(500);
        request.setBatteryCapacity(85);

        ResponseEntity<BoxResponse> response = restTemplate.postForEntity(url("/boxes"), request, BoxResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getTxref()).isEqualTo("BOX001");
        assertThat(response.getBody().getWeightLimit()).isEqualTo(500);
        assertThat(response.getBody().getBatteryCapacity()).isEqualTo(85);
        assertThat(response.getBody().getState()).isEqualTo(BoxState.IDLE.name());
        assertThat(response.getBody().getItems()).isNotNull();
        assertThat(response.getBody().getItems()).isEmpty();
    }

    @Test
    void duplicateTxrefIsRejected() {
        boxRepository.save(new Box("BOX001", 500, 85));

        BoxRequest request = new BoxRequest();
        request.setTxref("BOX001");
        request.setWeightLimit(500);
        request.setBatteryCapacity(85);

        ResponseEntity<String> response = restTemplate.postForEntity(url("/boxes"), request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void weightLimitAbove500IsRejected() {
        BoxRequest request = new BoxRequest();
        request.setTxref("BOX001");
        request.setWeightLimit(600);
        request.setBatteryCapacity(85);

        ResponseEntity<String> response = restTemplate.postForEntity(url("/boxes"), request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void invalidBatteryPercentageIsRejected() {
        BoxRequest request = new BoxRequest();
        request.setTxref("BOX001");
        request.setWeightLimit(500);
        request.setBatteryCapacity(101);

        ResponseEntity<String> response = restTemplate.postForEntity(url("/boxes"), request, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        request.setBatteryCapacity(-5);
        response = restTemplate.postForEntity(url("/boxes"), request, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void itemLoadingSucceeds() {
        Box box = boxRepository.save(new Box("BOX001", 500, 85));

        List<ItemRequest> items = List.of(
                new ItemRequest("Laptop_01", 200, "ITEM_001"),
                new ItemRequest("Phone-02", 150, "ITEM_002")
        );

        ResponseEntity<BoxResponse> response = restTemplate.postForEntity(
                url("/boxes/" + box.getTxref() + "/items"), items, BoxResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().getState()).isEqualTo(BoxState.LOADING.name());
        assertThat(response.getBody().getItems()).hasSize(2);
    }

    @Test
    void loadingWithBatteryBelow25IsRejected() {
        Box box = boxRepository.save(new Box("BOX001", 500, 10));

        List<ItemRequest> items = List.of(new ItemRequest("Laptop_01", 200, "ITEM_001"));

        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/boxes/" + box.getTxref() + "/items"), items, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void loadingBeyondWeightLimitIsRejected() {
        Box box = boxRepository.save(new Box("BOX001", 500, 85));

        List<ItemRequest> items = List.of(
                new ItemRequest("Item_A", 300, "ITEM_A"),
                new ItemRequest("Item_B", 300, "ITEM_B")
        );

        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/boxes/" + box.getTxref() + "/items"), items, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void invalidItemNameIsRejected() {
        Box box = boxRepository.save(new Box("BOX001", 500, 85));

        List<ItemRequest> items = List.of(new ItemRequest("Invalid Name!", 200, "ITEM_001"));

        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/boxes/" + box.getTxref() + "/items"), items, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void invalidItemCodeIsRejected() {
        Box box = boxRepository.save(new Box("BOX001", 500, 85));

        List<ItemRequest> items = List.of(new ItemRequest("Item_01", 200, "item_001"));

        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/boxes/" + box.getTxref() + "/items"), items, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void invalidItemWeightIsRejected() {
        Box box = boxRepository.save(new Box("BOX001", 500, 85));

        List<ItemRequest> items = List.of(new ItemRequest("Item_01", 0, "ITEM_001"));

        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/boxes/" + box.getTxref() + "/items"), items, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        items = List.of(new ItemRequest("Item_01", -10, "ITEM_001"));
        response = restTemplate.postForEntity(
                url("/boxes/" + box.getTxref() + "/items"), items, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }

    @Test
    void nonexistentBoxReturns404() {
        ResponseEntity<String> response = restTemplate.getForEntity(url("/boxes/NOPE"), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);

        response = restTemplate.getForEntity(url("/boxes/NOPE/items"), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
    }

    @Test
    void loadedItemsCanBeRetrieved() {
        Box box = boxRepository.save(new Box("BOX001", 500, 85));
        restTemplate.postForEntity(url("/boxes/" + box.getTxref() + "/items"),
                List.of(new ItemRequest("Laptop_01", 200, "ITEM_001")), BoxResponse.class);

        ResponseEntity<List<ItemResponseDto>> response = restTemplate.exchange(
                url("/boxes/" + box.getTxref() + "/items"),
                HttpMethod.GET, null,
                new ParameterizedTypeReference<List<ItemResponseDto>>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).name()).isEqualTo("Laptop_01");
        assertThat(response.getBody().get(0).weight()).isEqualTo(200);
        assertThat(response.getBody().get(0).code()).isEqualTo("ITEM_001");
    }

    @Test
    void availableBoxesEndpointReturnsEligibleBoxes() {
        boxRepository.save(new Box("BOX001", 500, 85));         // eligible
        boxRepository.save(new Box("BOX002", 500, 10));         // battery too low
        Box notIdle = new Box("BOX003", 500, 85);
        notIdle.setState(BoxState.LOADED);
        boxRepository.save(notIdle);

        ResponseEntity<List<BoxResponse>> response = restTemplate.exchange(
                url("/boxes/available"), HttpMethod.GET, null,
                new ParameterizedTypeReference<List<BoxResponse>>() {});

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).hasSize(1);
        assertThat(response.getBody().get(0).getTxref()).isEqualTo("BOX001");
    }

    @Test
    void batteryEndpointReturnsCorrectValues() {
        Box box = boxRepository.save(new Box("BOX001", 500, 85));

        ResponseEntity<MapDto> response = restTemplate.getForEntity(url("/boxes/" + box.getTxref() + "/battery"), MapDto.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().txref).isEqualTo("BOX001");
        assertThat(response.getBody().batteryCapacity).isEqualTo(85);
        assertThat(response.getBody().state).isEqualTo(BoxState.IDLE.name());
    }

    @Test
    void loadingCompletionChangesStateToLoaded() {
        Box box = boxRepository.save(new Box("BOX001", 500, 85));
        restTemplate.postForEntity(url("/boxes/" + box.getTxref() + "/items"),
                List.of(new ItemRequest("Item_01", 100, "ITEM_001")), BoxResponse.class);

        ResponseEntity<BoxResponse> response = restTemplate.postForEntity(
                url("/boxes/" + box.getTxref() + "/load/complete"), null, BoxResponse.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody().getState()).isEqualTo(BoxState.LOADED.name());

        BoxResponse getResponse = restTemplate.getForObject(url("/boxes/" + box.getTxref()), BoxResponse.class);
        assertThat(getResponse.getState()).isEqualTo(BoxState.LOADED.name());
    }

    @Test
    void invalidStateTransitionsAreRejected() {
        Box box = boxRepository.save(new Box("BOX001", 500, 85));

        // Completing loading on an IDLE box is rejected
        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/boxes/" + box.getTxref() + "/load/complete"), null, String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);

        // Loading an already LOADED box is rejected
        box.setState(BoxState.LOADED);
        boxRepository.save(box);
        response = restTemplate.postForEntity(url("/boxes/" + box.getTxref() + "/items"),
                List.of(new ItemRequest("Item_01", 100, "ITEM_001")), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void completingLoadingOnBoxWithNoItemsIsRejected() {
        Box box = boxRepository.save(new Box("BOX001", 500, 85));
        box.setState(BoxState.LOADING);
        boxRepository.save(box);

        ResponseEntity<String> response = restTemplate.postForEntity(
                url("/boxes/" + box.getTxref() + "/load/complete"), null, String.class);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test
    void healthEndpointReturnsUp() {
        ResponseEntity<String> response = restTemplate.getForEntity(url("/health"), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getBody()).contains("UP");
    }

    // Record used for lightweight JSON mapping of item responses
    public record ItemResponseDto(String name, Integer weight, String code) {}

    // Record used for lightweight JSON mapping of the battery response
    public record MapDto(String txref, Integer batteryCapacity, String state) {}
}

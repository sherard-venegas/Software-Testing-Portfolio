package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.exception.DuplicateManifestException;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.dynamodb.paginators.QueryIterable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static java.util.Arrays.stream;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class DynamoShipmentRepositoryTest {
    private DynamoDbClient dynamo;
    private DynamoShipmentRepository shipmentRepository;

    @BeforeEach
    void setUp() {
        dynamo = mock(DynamoDbClient.class);
        DispatchProperties properties = new DispatchProperties(
                null,
                new DispatchProperties.Shipments("test-shipments"),
                null
        );
        shipmentRepository = new DynamoShipmentRepository(dynamo, properties);
    }

    @Test
    void toShipItem() {//ensuring conversion is correct
        Map<String, AttributeValue> item = Map.of(
                "shipmentRef", AttributeValue.builder().s("REF-001").build(),
                "manifestNo", AttributeValue.builder().s("manifest-067").build(),
                "carrierId",  AttributeValue.builder().s("carrier-021").build(),
                "dispatchDate", AttributeValue.builder().s("2019-11-20").build(),
                "registeredAt", AttributeValue.builder().s("2019-11-20T12:00:00Z").build(),
                "state", AttributeValue.builder().s("REGISTERED").build(),
                "parcelCount", AttributeValue.builder().n("1").build(),
                "totalCharge", AttributeValue.builder().n("8.40").build(),
                "manifestKey", AttributeValue.builder().s("manifests/carrier-021/REF-001.json").build()
                );

        ShipmentItem expectedItem = new ShipmentItem("REF-001", "manifest-067", "carrier-021",
                LocalDate.parse("2019-11-20"), Instant.parse("2019-11-20T12:00:00Z"), ShipmentState.REGISTERED,
                1, new BigDecimal("8.40"), "manifests/carrier-021/REF-001.json");

        assertEquals(expectedItem, shipmentRepository.toShipItem(item));
    }

    @Test
    //@Disabled
    void listByCarrierId() {
        Map<String, AttributeValue> older = Map.of(
                "shipmentRef", AttributeValue.builder().s("REF-001").build(),
                "manifestNo", AttributeValue.builder().s("manifest-067").build(),
                "carrierId",  AttributeValue.builder().s("carrier-021").build(),
                "dispatchDate", AttributeValue.builder().s("2019-11-20").build(),
                "registeredAt", AttributeValue.builder().s("2019-11-20T12:00:00Z").build(),
                "state", AttributeValue.builder().s("REGISTERED").build(),
                "parcelCount", AttributeValue.builder().n("1").build(),
                "totalCharge", AttributeValue.builder().n("8.40").build(),
                "manifestKey", AttributeValue.builder().s("manifests/carrier-021/REF-001.json").build()
        );
        Map<String, AttributeValue> middle = Map.of(
                "shipmentRef", AttributeValue.builder().s("REF-002").build(),
                "manifestNo", AttributeValue.builder().s("manifest-068").build(),
                "carrierId",  AttributeValue.builder().s("carrier-021").build(),
                "dispatchDate", AttributeValue.builder().s("2019-12-10").build(),
                "registeredAt", AttributeValue.builder().s("2019-12-10T12:00:00Z").build(),
                "state", AttributeValue.builder().s("REGISTERED").build(),
                "parcelCount", AttributeValue.builder().n("1").build(),
                "totalCharge", AttributeValue.builder().n("14.40").build(),
                "manifestKey", AttributeValue.builder().s("manifests/carrier-021/REF-002.json").build()
        );
        Map<String, AttributeValue> young = Map.of(
                "shipmentRef", AttributeValue.builder().s("REF-003").build(),
                "manifestNo", AttributeValue.builder().s("manifest-069").build(),
                "carrierId",  AttributeValue.builder().s("carrier-021").build(),
                "dispatchDate", AttributeValue.builder().s("2019-12-20").build(),
                "registeredAt", AttributeValue.builder().s("2019-12-20T12:00:00Z").build(),
                "state", AttributeValue.builder().s("REGISTERED").build(),
                "parcelCount", AttributeValue.builder().n("1").build(),
                "totalCharge", AttributeValue.builder().n("18.40").build(),
                "manifestKey", AttributeValue.builder().s("manifests/carrier-021/REF-003.json").build()
        );

        //avoids using DynamoDB as we are not connected to Amazon Web Services
        QueryResponse response = QueryResponse.builder().items(List.of(young, older, middle)).build();
        when( dynamo.query(any(QueryRequest.class))).thenReturn(response);

        List<ShipmentItem> recieved = shipmentRepository.listByCarrier("carrier-021");

        assertEquals(LocalDate.parse("2019-11-20"), recieved.get(0).dispatchDate());
        assertEquals(LocalDate.parse("2019-12-10"), recieved.get(1).dispatchDate());
        assertEquals(LocalDate.parse("2019-12-20"), recieved.get(2).dispatchDate());
    }

    @Test
    void put(){//only testing for successful put as can not make new AwsServiceException
        ShipmentItem expectedItem = new ShipmentItem("REF-001", "manifest-067", "carrier-021",
                LocalDate.parse("2019-11-20"), Instant.parse("2019-11-20T12:00:00Z"), ShipmentState.REGISTERED,
                1, new BigDecimal("8.40"), "manifest-0123");

        shipmentRepository.put(expectedItem);

        verify(dynamo, times(1)).putItem(any(PutItemRequest.class));
    }

    @Test
    void get(){//ensuring the function works as intended and on a success is returning an item
        Map<String, AttributeValue> older = Map.of(
                "shipmentRef", AttributeValue.builder().s("REF-001").build(),
                "manifestNo", AttributeValue.builder().s("manifest-067").build(),
                "carrierId",  AttributeValue.builder().s("carrier-021").build(),
                "dispatchDate", AttributeValue.builder().s("2019-11-20").build(),
                "registeredAt", AttributeValue.builder().s("2019-11-20T12:00:00Z").build(),
                "state", AttributeValue.builder().s("REGISTERED").build(),
                "parcelCount", AttributeValue.builder().n("1").build(),
                "totalCharge", AttributeValue.builder().n("8.40").build(),
                "manifestKey", AttributeValue.builder().s("manifests/carrier-021/REF-001.json").build()
        );

        GetItemResponse response = GetItemResponse.builder().item(older).build();
        when(dynamo.getItem(any(GetItemRequest.class))).thenReturn(response);

        var res = shipmentRepository.get("REF-001");

        verify(dynamo, times(1)).getItem(any(GetItemRequest.class));
        assertThat(res).isPresent();
    }

    @Test
    void manifestExists(){//ensuring the function is working as expected, can not test with an existing one
        when( dynamo.query(any(QueryRequest.class))).thenReturn(QueryResponse.builder().build());
        boolean exists = shipmentRepository.manifestExists("test-manifest-021");
        verify(dynamo, times(1)).query(any(QueryRequest.class));
        assertFalse(exists);
    }
}

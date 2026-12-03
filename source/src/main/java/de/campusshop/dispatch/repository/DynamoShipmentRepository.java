package de.campusshop.dispatch.repository;

import de.campusshop.dispatch.config.DispatchProperties;
import de.campusshop.dispatch.model.ShipmentItem;
import de.campusshop.dispatch.model.ShipmentState;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.*;

/**
 * DynamoDB implementation of {@link ShipmentRepository}. The table and both GSIs are pre-created by
 * the environment; never create them here. Use {@code GetItem} and {@code Query} only — no
 * {@code Scan}.
 *
 * <ul>
 *   <li>partition key {@code shipmentRef};</li>
 *   <li>{@code manifest-index}: partition key {@code manifestNo} (duplicate check);</li>
 *   <li>{@code carrier-dispatch-index}: partition key {@code carrierId}, sort key {@code dispatchDate}.</li>
 * </ul>
 *
 * <p>TODO (student): implement the five methods — see CW2 spec §4.2 and Appendix D.
 */
@Repository
@Profile("!inmemory")
public class DynamoShipmentRepository implements ShipmentRepository {

    static final String MANIFEST_INDEX = "manifest-index";
    static final String CARRIER_DISPATCH_INDEX = "carrier-dispatch-index";

    private final DynamoDbClient dynamo;
    private final String table;

    public DynamoShipmentRepository(DynamoDbClient dynamo, DispatchProperties properties) {
        this.dynamo = dynamo;
        this.table = properties.shipments().table();
    }

    @Override
    public void put(ShipmentItem item) {
        // TODO: implement (PutItem; write totalCharge with toPlainString())
        Map<String, AttributeValue> itemMap = new HashMap<>();
        itemMap.put("shipmentRef", AttributeValue.builder().s(item.shipmentRef()).build());
        itemMap.put("manifestNo", AttributeValue.builder().s(item.manifestNo()).build());
        itemMap.put("carrierId", AttributeValue.builder().s(item.carrierId()).build());
        itemMap.put("dispatchDate", AttributeValue.builder().s(item.dispatchDate().toString()).build());
        itemMap.put("registeredAt", AttributeValue.builder().s(item.registeredAt().toString()).build());
        itemMap.put("state", AttributeValue.builder().s(item.state().toString()).build());
        itemMap.put("parcelCount", AttributeValue.builder().n(String.valueOf(item.parcelCount())).build());
        itemMap.put("totalCharge", AttributeValue.builder().n(item.totalCharge().toPlainString()).build());
        itemMap.put("manifestKey", AttributeValue.builder().s(item.manifestKey()).build());

        try{
            dynamo.putItem(PutItemRequest.builder().tableName(table).item(itemMap).build());
        } catch (AwsServiceException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<ShipmentItem> get(String shipmentRef) {
        // TODO: implement (GetItem), put try catch here later
        Map<String, AttributeValue> resMap = dynamo.getItem(GetItemRequest.builder()
                .tableName(table)
                .key(Map.of("shipmentRef", AttributeValue.fromS(shipmentRef)))
                .consistentRead(true)
                .build())
                .item();

        if(resMap == null || resMap.isEmpty()) { return Optional.empty(); }
        return Optional.of(toShipItem(resMap));
    }

    @Override
    public boolean manifestExists(String manifestNo) {
        // TODO: implement (Query on manifest-index)
        QueryRequest req = QueryRequest.builder()
                .tableName(table).indexName(MANIFEST_INDEX)
                .keyConditionExpression("manifestNo = :m")
                .expressionAttributeValues(Map.of(":m", AttributeValue.fromS(manifestNo)))
                .limit(1).build();

        return !dynamo.query(req).items().isEmpty();
    }

    @Override
    public List<ShipmentItem> listByCarrier(String carrierId) {
        // TODO: implement (Query on carrier-dispatch-index, oldest dispatchDate first), put try catch here too later
        QueryRequest req = QueryRequest.builder()
                .tableName(table).indexName(CARRIER_DISPATCH_INDEX)
                .keyConditionExpression("carrierId = :c")
                .expressionAttributeValues(Map.of(":c", AttributeValue.fromS(carrierId))).build();

        List<ShipmentItem> itemsList = dynamo.query(req)
                .items()
                .stream()
                .map(this::toShipItem)
                .sorted((i1, i2) -> i1.dispatchDate().compareTo(i2.dispatchDate()))
                .toList();

        return itemsList;
    }

    @Override
    public void remove(String shipmentRef) {
        // TODO: implement (DeleteItem), put try catch here too
        dynamo.deleteItem(DeleteItemRequest.builder()
                .tableName(table)
                .key(Map.of("shipmentRef", AttributeValue.fromS(shipmentRef)))
                .returnValues(ReturnValue.ALL_OLD)
                .build());
    }

    public ShipmentItem toShipItem(Map<String, AttributeValue> rMap){
        return new ShipmentItem(
                rMap.get("shipmentRef").s(),
                rMap.get("manifestNo").s(),
                rMap.get("carrierId").s(),
                LocalDate.parse(rMap.get("dispatchDate").s()),
                Instant.parse(rMap.get("registeredAt").s()),
                ShipmentState.valueOf(rMap.get("state").s()),
                Integer.parseInt(rMap.get("parcelCount").n()),
                new BigDecimal(rMap.get("totalCharge").n()),
                rMap.get("manifestKey").s()
        );
    }
}

package wrzesniak.rafal.my.multimedia.manager.domain.dynamodb;

import lombok.extern.slf4j.Slf4j;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.PutItemEnhancedRequest;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryConditional;
import software.amazon.awssdk.enhanced.dynamodb.model.QueryEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

import java.util.List;
import java.util.Optional;

@Slf4j
public class DynamoDbClientGeneric<TYPE> {

    private final DynamoDbTable<TYPE> table;

    public DynamoDbClientGeneric(DynamoDbEnhancedClient enhancedClient, Class<TYPE> typeClass, String tableName) {
         table = enhancedClient.table(tableName, TableSchema.fromBean(typeClass));
    }

    public Optional<TYPE> getItemById(String partitionKey) {
        return Optional.ofNullable(table.getItem(Key.builder()
                .partitionValue(partitionKey)
                .build()));
    }

    public Optional<TYPE> getItemById(String partitionKey, String sortKey) {
        return Optional.ofNullable(table.getItem(Key.builder()
                .partitionValue(partitionKey)
                .sortValue(sortKey)
                .build()));
    }

    public List<TYPE> findObjectsByPartitionKey(String partitionKey) {
        return table.query(QueryConditional.keyEqualTo(Key.builder()
                    .partitionValue(partitionKey)
                    .build()))
                .items()
                .stream()
                .toList();
    }

    public List<String> findSortKeysByPartitionKey(String partitionKey) {
        String sortKeyName = table.tableSchema().tableMetadata().primarySortKey()
                .orElseThrow(() -> new IllegalStateException("Table " + table.tableName() + " has no sort key"));
        return table.query(QueryEnhancedRequest.builder()
                        .queryConditional(QueryConditional.keyEqualTo(Key.builder()
                                .partitionValue(partitionKey)
                                .build()))
                        .attributesToProject(sortKeyName)
                        .build())
                .items()
                .stream()
                .map(item -> table.tableSchema().attributeValue(item, sortKeyName).s())
                .toList();
    }

    public void saveItem(TYPE item) {
        log.info("Saving item: {}", item);
        table.putItem(item);
    }

    public boolean saveItemIfAbsent(TYPE item) {
        String partitionKeyName = table.tableSchema().tableMetadata().primaryPartitionKey();
        Expression notExists = Expression.builder()
                .expression("attribute_not_exists(#pk)")
                .putExpressionName("#pk", partitionKeyName)
                .build();
        try {
            table.putItem(PutItemEnhancedRequest.builder(table.tableSchema().itemType().rawClass())
                    .item(item)
                    .conditionExpression(notExists)
                    .build());
            log.info("Saving new item: {}", item);
            return true;
        } catch (ConditionalCheckFailedException _) {
            return false;
        }
    }

    public void updateItem(TYPE item) {
        log.info("Updating item: {}", item);
        table.updateItem(item);
    }

    public void removeItem(String partitionKey, String sortKey) {
        log.info("Removing item with id: {}: {}", partitionKey, sortKey);
        getItemById(partitionKey, sortKey).ifPresent(table::deleteItem);
    }

    public List<TYPE> scan() {
        return table.scan().items().stream().toList();
    }
}

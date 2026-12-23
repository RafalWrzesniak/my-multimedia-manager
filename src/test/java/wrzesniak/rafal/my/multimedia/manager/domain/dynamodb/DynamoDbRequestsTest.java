package wrzesniak.rafal.my.multimedia.manager.domain.dynamodb;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.dynamodb.paginators.BatchGetItemIterable;
import tools.jackson.databind.json.JsonMapper;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.BookDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.BookFormat;
import wrzesniak.rafal.my.multimedia.manager.domain.book.objects.ISBN;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.BookUserDetailsDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.book.user.details.BookWithUserDetailsDto;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListDynamoService;
import wrzesniak.rafal.my.multimedia.manager.domain.error.ConcurrentUpdateException;
import wrzesniak.rafal.my.multimedia.manager.domain.product.SimpleItem;
import wrzesniak.rafal.my.multimedia.manager.domain.user.UserDynamo;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListType.BOOK_LIST;
import static wrzesniak.rafal.my.multimedia.manager.util.StringFunctions.toURL;

/**
 * The requests that reach DynamoDB: everything above the low-level client is real.
 */
class DynamoDbRequestsTest {

    private static final String USER = "user";
    private static final TableSchema<ContentListDynamo> LIST_SCHEMA = TableSchema.fromBean(ContentListDynamo.class);

    private final DynamoDbClient dynamo = mock(DynamoDbClient.class);
    private final DynamoDbEnhancedClient enhancedClient = DynamoDbEnhancedClient.builder().dynamoDbClient(dynamo).build();
    private final ContentListDynamoService lists = new ContentListDynamoService(
            new DynamoDbClientGeneric<>(enhancedClient, ContentListDynamo.class, "lists"));
    private final DefaultDynamoRepository<BookWithUserDetailsDto, BookUserDetailsDynamo, BookDynamo> books = new DefaultDynamoRepository<>(
            new DynamoDbClientGeneric<>(enhancedClient, BookDynamo.class, "books"),
            new DynamoDbClientGeneric<>(enhancedClient, BookUserDetailsDynamo.class, "details"),
            BookUserDetailsDynamo::new, BookWithUserDetailsDto::of);

    @Test
    void shouldReadProductsInBatchesKeepingTheirOrder() {
        // given
        List<String> ids = new ArrayList<>(IntStream.range(0, 250).mapToObj(DynamoDbRequestsTest::bookId).toList());
        Collections.reverse(ids);
        ids.add(ids.getFirst());
        List<Integer> batchSizes = Collections.synchronizedList(new ArrayList<>());
        givenStoredBooksExcept(Set.of(bookId(7)), batchSizes, 100);

        // when
        List<BookWithUserDetailsDto> result = books.getByIds(ids, USER);

        // then
        assertThat(result).extracting(BookWithUserDetailsDto::id)
                .containsExactlyElementsOf(ids.stream().filter(id -> !id.equals(bookId(7))).toList());
        assertThat(result).filteredOn(book -> book.id().equals(bookId(3)))
                .extracting(BookWithUserDetailsDto::bookFormat).containsExactly(BookFormat.Digital);
        assertThat(batchSizes).containsExactlyInAnyOrder(100, 100, 50, 100, 100, 50);
    }

    @Test
    void shouldAskAgainForKeysThatDynamoLeftUnprocessed() {
        List<String> ids = IntStream.range(0, 30).mapToObj(DynamoDbRequestsTest::bookId).toList();
        givenStoredBooksExcept(Set.of(), new ArrayList<>(), 8);

        assertThat(books.getByIds(ids, USER)).extracting(BookWithUserDetailsDto::id).containsExactlyElementsOf(ids);
    }

    @Test
    void shouldNotAskDynamoForAnEmptyList() {
        assertThat(books.getByIds(List.of(), USER)).isEmpty();
        verifyNoInteractions(dynamo);
    }

    @Test
    void shouldRepeatTheChangeOnTheNewestListWhenItWasSavedInTheMeantime() {
        // given
        when(dynamo.getItem(any(GetItemRequest.class))).thenReturn(storedList(1L, "a"), storedList(2L, "a", "b"));
        when(dynamo.updateItem(any(UpdateItemRequest.class)))
                .thenThrow(conflict())
                .thenReturn(UpdateItemResponse.builder().attributes(storedList(3L).item()).build());

        // when
        lists.addProductToList(item("c"), "list", USER);

        // then
        ArgumentCaptor<UpdateItemRequest> saved = ArgumentCaptor.forClass(UpdateItemRequest.class);
        verify(dynamo, times(2)).updateItem(saved.capture());
        UpdateItemRequest last = saved.getAllValues().getLast();
        assertThat(last.expressionAttributeValues().values()).contains(number(2), number(3));
        assertThat(last.conditionExpression()).contains("version");
        assertThat(last.expressionAttributeValues().values().stream()
                .filter(AttributeValue::hasL)
                .flatMap(value -> value.l().stream())
                .map(value -> value.m().get("id").s())).containsExactly("a", "b", "c");
        ArgumentCaptor<GetItemRequest> read = ArgumentCaptor.forClass(GetItemRequest.class);
        verify(dynamo, times(2)).getItem(read.capture());
        assertThat(read.getAllValues()).allMatch(GetItemRequest::consistentRead);
    }

    @Test
    void shouldStartVersioningAListSavedBeforeVersionsExisted() {
        when(dynamo.getItem(any(GetItemRequest.class))).thenReturn(storedList(null, "a"));
        when(dynamo.putItem(any(PutItemRequest.class))).thenReturn(PutItemResponse.builder().build());

        lists.renameList("list", "new name", USER);

        ArgumentCaptor<PutItemRequest> saved = ArgumentCaptor.forClass(PutItemRequest.class);
        verify(dynamo).putItem(saved.capture());
        assertThat(saved.getValue().item()).containsEntry("version", number(1));
        assertThat(saved.getValue().item().get("listName").s()).isEqualTo("new name");
        assertThat(saved.getValue().conditionExpression()).startsWith("attribute_not_exists(");
    }

    @Test
    void shouldGiveUpWhenTheRecordKeepsChanging() {
        when(dynamo.getItem(any(GetItemRequest.class))).thenReturn(storedList(1L, "a"));
        when(dynamo.updateItem(any(UpdateItemRequest.class))).thenThrow(conflict());

        assertThatThrownBy(() -> lists.removeProductFromList("a", "list", USER)).isInstanceOf(ConcurrentUpdateException.class);

        verify(dynamo, times(6)).updateItem(any(UpdateItemRequest.class));
    }

    @Test
    void shouldLetAProductBeSavedAgainWithoutAnyCondition() {
        when(dynamo.putItem(any(PutItemRequest.class))).thenReturn(PutItemResponse.builder().build());

        new DynamoDbClientGeneric<>(enhancedClient, BookDynamo.class, "books").saveItem(book(bookId(1)));

        ArgumentCaptor<PutItemRequest> saved = ArgumentCaptor.forClass(PutItemRequest.class);
        verify(dynamo).putItem(saved.capture());
        assertThat(saved.getValue().conditionExpression()).isNull();
    }

    @Test
    void shouldNotShowTheVersionInResponses() {
        ContentListDynamo list = new ContentListDynamo("name", USER, BOOK_LIST, false).withVersion(5L);
        UserDynamo user = new UserDynamo(USER, "name", "mail");
        user.setVersion(5L);

        assertThat(JsonMapper.shared().writeValueAsString(list)).doesNotContain("version");
        assertThat(JsonMapper.shared().writeValueAsString(user)).doesNotContain("version");
    }

    /** Stores Digital as the format of book 3 and nothing about the user's other books. */
    private void givenStoredBooksExcept(Set<String> missingIds, List<Integer> batchSizes, int maxProcessed) {
        when(dynamo.batchGetItemPaginator(any(BatchGetItemRequest.class)))
                .thenAnswer(call -> new BatchGetItemIterable(dynamo, call.getArgument(0)));
        when(dynamo.batchGetItem(any(BatchGetItemRequest.class))).thenAnswer(call -> {
            BatchGetItemRequest request = call.getArgument(0);
            String table = request.requestItems().keySet().iterator().next();
            List<Map<String, AttributeValue>> keys = request.requestItems().get(table).keys();
            assertThat(keys).hasSizeLessThanOrEqualTo(100);
            assertThat(new HashSet<>(keys)).hasSameSizeAs(keys);
            batchSizes.add(keys.size());
            List<Map<String, AttributeValue>> processed = keys.subList(0, Math.min(maxProcessed, keys.size()));
            List<Map<String, AttributeValue>> unprocessed = keys.subList(processed.size(), keys.size());
            List<Map<String, AttributeValue>> found = processed.stream()
                    .map(key -> table.equals("books") ? key.get("lubimyCzytacUrl").s() : key.get("bookId").s())
                    .filter(id -> !missingIds.contains(id))
                    .filter(id -> table.equals("books") || id.equals(bookId(3)))
                    .map(id -> table.equals("books") ? toMap(book(id)) : toMap(digitalDetails(id)))
                    .toList();
            return BatchGetItemResponse.builder()
                    .responses(Map.of(table, found.reversed()))
                    .unprocessedKeys(unprocessed.isEmpty() ? Map.of() : Map.of(table, KeysAndAttributes.builder().keys(unprocessed).build()))
                    .build();
        });
    }

    private static Map<String, AttributeValue> toMap(BookDynamo book) {
        return TableSchema.fromBean(BookDynamo.class).itemToMap(book, true);
    }

    private static Map<String, AttributeValue> toMap(BookUserDetailsDynamo details) {
        return TableSchema.fromBean(BookUserDetailsDynamo.class).itemToMap(details, true);
    }

    private static BookUserDetailsDynamo digitalDetails(String id) {
        return new BookUserDetailsDynamo(USER, id).withBookFormat(BookFormat.Digital);
    }

    private static BookDynamo book(String id) {
        return BookDynamo.builder().title("title").isbn(ISBN.empty()).lubimyCzytacUrl(toURL(id)).build();
    }

    private static String bookId(int number) {
        return "https://lubimyczytac.pl/ksiazka/" + number;
    }

    private static GetItemResponse storedList(Long version, String... itemIds) {
        ContentListDynamo list = new ContentListDynamo("name", USER, BOOK_LIST, false).withListId("list").withVersion(version);
        List.of(itemIds).forEach(id -> list.addItem(item(id)));
        return GetItemResponse.builder().item(LIST_SCHEMA.itemToMap(list, true)).build();
    }

    private static SimpleItem item(String id) {
        return new SimpleItem(id, "title", "image");
    }

    private static AttributeValue number(long value) {
        return AttributeValue.builder().n(Long.toString(value)).build();
    }

    private static ConditionalCheckFailedException conflict() {
        return ConditionalCheckFailedException.builder().message("conflict").build();
    }
}

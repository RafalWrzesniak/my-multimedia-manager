package wrzesniak.rafal.my.multimedia.manager.domain.content;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import wrzesniak.rafal.my.multimedia.manager.domain.dynamodb.DynamoDbClientGeneric;
import wrzesniak.rafal.my.multimedia.manager.domain.error.CannotRemoveAllProductsListException;
import wrzesniak.rafal.my.multimedia.manager.domain.product.SimpleItem;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListType.BOOK_LIST;

class ContentListDynamoServiceTest {

    @SuppressWarnings("unchecked")
    private final DynamoDbClientGeneric<ContentListDynamo> listClient = mock(DynamoDbClientGeneric.class);
    private final ContentListDynamoService service = new ContentListDynamoService(listClient);

    @Test
    void shouldNotAddTheSameProductAgainWhenItsImageChanged() {
        ContentListDynamo list = new ContentListDynamo("list", "user", BOOK_LIST, false);

        assertThat(list.addItem(new SimpleItem("id", "title", "old.jpg"))).isTrue();
        assertThat(list.addItem(new SimpleItem("id", "title", "new.jpg"))).isFalse();

        assertThat(list.getItems()).hasSize(1);
    }

    @Test
    void shouldRemoveDuplicatesSavedEarlier() {
        ContentListDynamo list = new ContentListDynamo("list", "user", BOOK_LIST, false);
        list.getItems().add(new SimpleItem("id", "title", "old.jpg"));
        list.getItems().add(new SimpleItem("id", "title", "new.jpg"));

        list.removeItem("id");

        assertThat(list.getItems()).isEmpty();
    }

    @Test
    void shouldRefuseToRemoveTheListOfAllProducts() {
        when(listClient.getItemById("user", "all")).thenReturn(Optional.of(new ContentListDynamo("all", "user", BOOK_LIST, true)));

        assertThatThrownBy(() -> service.removeContentList("all", "user")).isInstanceOf(CannotRemoveAllProductsListException.class);

        verify(listClient, never()).removeItem(any(), any());
    }

    @Test
    void shouldRemoveOrdinaryList() {
        when(listClient.getItemById("user", "own")).thenReturn(Optional.of(new ContentListDynamo("own", "user", BOOK_LIST, false)));

        service.removeContentList("own", "user");

        verify(listClient).removeItem("user", "own");
    }
}

package wrzesniak.rafal.my.multimedia.manager.domain.product;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListDynamo;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListDynamoService;
import wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListType;
import wrzesniak.rafal.my.multimedia.manager.domain.dynamodb.DefaultDynamoRepository;
import wrzesniak.rafal.my.multimedia.manager.domain.error.ProductNotFoundException;
import wrzesniak.rafal.my.multimedia.manager.util.SimplePageRequest;
import wrzesniak.rafal.my.multimedia.manager.util.TriFunction;

import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static wrzesniak.rafal.my.multimedia.manager.domain.content.ContentListType.MOVIE_LIST;

@Slf4j
@RequiredArgsConstructor
public class DefaultProductService<
        PRODUCT_WITH_USER_DETAILS extends ProductWithUserDetails,
        PRODUCT_USER_DETAILS extends ProductUserDetailsAbstract<PRODUCT_USER_DETAILS>,
        LIST_DETAILED_PRODUCTS,
        PRODUCT extends Product> {

    private final ContentListType contentListType;
    private final TriFunction<ContentListDynamo, List<PRODUCT_WITH_USER_DETAILS>, Integer, LIST_DETAILED_PRODUCTS> mergeListWithDetailedProductsFunction;
    private final ProductFields<PRODUCT_WITH_USER_DETAILS> productFields;

    private final ContentListDynamoService contentListDynamoService;
    private final ProductCreatorService<PRODUCT_WITH_USER_DETAILS> productCreatorService;
    private final DefaultDynamoRepository<PRODUCT_WITH_USER_DETAILS, PRODUCT_USER_DETAILS, PRODUCT> dynamoDbProductRepository;

    public PRODUCT_WITH_USER_DETAILS createFromUrl(URL url, String username) {
        PRODUCT_WITH_USER_DETAILS product = productCreatorService.createProductFromUrl(url, username);
        addProductToAllProductsList(product.id(), username);
        return product;
    }

    protected void addProductToAllProductsList(String productId, String username) {
        Product savedProduct = dynamoDbProductRepository.getRawProductById(productId).orElseThrow(ProductNotFoundException::new);
        contentListDynamoService.addProductToAllProductsList(SimpleItem.of(savedProduct), contentListType, username);
    }

    public void addProductToList(String productId, String listId, String username) {
        Product product = dynamoDbProductRepository.getRawProductById(productId).orElseThrow(ProductNotFoundException::new);
        contentListDynamoService.addProductToList(SimpleItem.of(product), listId, username);
    }

    public List<LIST_DETAILED_PRODUCTS> findListsContainingProduct(String productId, String username) {
        return contentListDynamoService.findListIdsContainingProduct(productId, contentListType, username).stream()
                .map(dynamoList -> mergeListWithDetailedProductsFunction.apply(dynamoList, List.of(), 0))
                .toList();
    }

    public void markProductAsFinished(String productId, LocalDate finishDate, String username) {
        LocalDate realFinishDate = Optional.ofNullable(finishDate).orElse(LocalDate.now());
        log.info("Marking {} as finished on {} for {}", productId, realFinishDate, username);
        changeUserDetails(productId, username, details -> details.withFinishedOn(realFinishDate));
    }

    public Optional<PRODUCT_WITH_USER_DETAILS> getById(String id, String username) {
        Optional<PRODUCT> product = dynamoDbProductRepository.getRawProductById(id);
        PRODUCT_USER_DETAILS productUserDetails = dynamoDbProductRepository.getProductUserDetails(id, username);
        return product.map(prod -> dynamoDbProductRepository.mergeProductWithDetails(prod, productUserDetails));
    }

    public LIST_DETAILED_PRODUCTS findListProductsWithRequest(String listId, String requestedPropertyName, String requestedPropertyValue, SimplePageRequest pageRequest, String username) {
        ContentListDynamo list = contentListDynamoService.getListById(listId, username);
        boolean filtering = requestedPropertyName != null && requestedPropertyValue != null && !requestedPropertyValue.isBlank();
        String propertyName = filtering ? requestedPropertyName : null;
        String propertyValue = filtering ? requestedPropertyValue : null;
        List<PRODUCT_WITH_USER_DETAILS> foundProducts;
        if(("title".equals(propertyName) && !list.getContentListType().equals(MOVIE_LIST)) || "polishTitle".equals(propertyName)) {
            foundProducts = getProducts(list.getItems().stream()
                    .filter(simpleItem -> simpleItem.getTitle().toLowerCase().contains(propertyValue.toLowerCase())), username);
        } else {
            foundProducts = getProducts(list.getItems().stream(), username).stream()
                    .filter(product -> !filtering || productFields.contains(product, propertyName, propertyValue))
                    .toList();
        }
        List<PRODUCT_WITH_USER_DETAILS> pagedAndSortedProducts = foundProducts.stream()
                .sorted(productFields.comparator(pageRequest.sortKey(), "ASC".equals(pageRequest.direction())))
                .skip((long) pageRequest.pageSize() * pageRequest.page())
                .limit(pageRequest.pageSize())
                .toList();
        return mergeListWithDetailedProductsFunction.apply(list, pagedAndSortedProducts, foundProducts.size());
    }

    public List<PRODUCT_WITH_USER_DETAILS> findLastFinished(int numberOfPositions, String username, String controllerType) {
        return dynamoDbProductRepository.findRecentlyDone(numberOfPositions, username, controllerType);
    }

    public ContentListDynamo getListById(String listId, String username) {
        return contentListDynamoService.getListById(listId, username);
    }

    public ContentListDynamo createContentList(String listName, String username) {
        ContentListDynamo createdList = contentListDynamoService.createContentList(listName, contentListType, username);
        return getListById(createdList.getListId(), username);
    }

    public void removeContentList(String listId, String username) {
        contentListDynamoService.removeContentList(listId, username);
    }

    public void removeProductFromContentList(String productId, String listId, String username) {
        contentListDynamoService.removeProductFromList(productId, listId, username);
    }

    protected void changeUserDetails(String productId, String username, UnaryOperator<PRODUCT_USER_DETAILS> change) {
        dynamoDbProductRepository.changeUserDetails(productId, username, change);
    }

    private List<PRODUCT_WITH_USER_DETAILS> getProducts(Stream<SimpleItem> items, String username) {
        return dynamoDbProductRepository.getByIds(items.map(SimpleItem::getId).toList(), username);
    }

    public void renameList(String listId, String newListName, String username) {
        log.info("Renaming list to name {}. List id: {}", newListName, listId);
        contentListDynamoService.renameList(listId, newListName, username);
    }

    public LIST_DETAILED_PRODUCTS getListWithFullProductDetails(ContentListDynamo contentList, String username) {
        List<PRODUCT_WITH_USER_DETAILS> allProductsForList = getProducts(contentList.getItems().stream(), username);
        return mergeListWithDetailedProductsFunction.apply(contentList, allProductsForList, allProductsForList.size());
    }

}

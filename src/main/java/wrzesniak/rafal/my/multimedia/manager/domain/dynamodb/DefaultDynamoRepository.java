package wrzesniak.rafal.my.multimedia.manager.domain.dynamodb;

import wrzesniak.rafal.my.multimedia.manager.domain.product.ProductWithUserDetails;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import wrzesniak.rafal.my.multimedia.manager.domain.product.Product;
import wrzesniak.rafal.my.multimedia.manager.domain.product.ProductUserDetailsAbstract;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import java.util.function.UnaryOperator;

import static java.util.function.Function.identity;
import static java.util.stream.Collectors.toMap;
import static wrzesniak.rafal.my.multimedia.manager.domain.dynamodb.OptimisticLocking.repeatOnConflict;

@Slf4j
@RequiredArgsConstructor
public class DefaultDynamoRepository<
        PRODUCT_WITH_USER_DETAILS extends ProductWithUserDetails,
        PRODUCT_USER_DETAILS extends ProductUserDetailsAbstract<PRODUCT_USER_DETAILS>,
        PRODUCT extends Product> {

    private final DynamoDbClientGeneric<PRODUCT> productDynamoClient;
    private final DynamoDbClientGeneric<PRODUCT_USER_DETAILS> productUserDetailsDynamoClient;
    private final BiFunction<String, String, PRODUCT_USER_DETAILS> createNewUserDetailsFunction;
    private final BiFunction<PRODUCT, PRODUCT_USER_DETAILS, PRODUCT_WITH_USER_DETAILS> mergeProductWithUserDetails;

    public PRODUCT_WITH_USER_DETAILS saveProduct(PRODUCT product, String username) {
        productDynamoClient.saveItem(product);
        createOrUpdateUserDetailsFor(product.getId(), username);
        return getById(product.getId(), username).orElseThrow(() -> new IllegalStateException("Cannot find product that should have been saved: " + product));
    }

    public void createOrUpdateUserDetailsFor(String productId, String username) {
        repeatOnConflict(() -> {
            PRODUCT_USER_DETAILS userDetails = productUserDetailsDynamoClient.getLatestItemById(username, productId)
                    .map(existingDetails -> existingDetails.withUpdatedOn(LocalDateTime.now()))
                    .orElseGet(() -> createNewUserDetailsFunction.apply(username, productId));
            productUserDetailsDynamoClient.saveItem(userDetails);
        });
    }

    public Optional<PRODUCT_WITH_USER_DETAILS> getById(String productId, String username) {
        Optional<PRODUCT> product = productDynamoClient.getItemById(productId);
        PRODUCT_USER_DETAILS userDetails = getProductUserDetails(productId, username);
        return product.map(prod -> mergeProductWithUserDetails.apply(prod, userDetails));
    }

    public List<PRODUCT_WITH_USER_DETAILS> getByIds(List<String> productIds, String username) {
        Map<String, PRODUCT> products = getRawProductsByIds(productIds);
        Map<String, PRODUCT_USER_DETAILS> userDetails = productUserDetailsDynamoClient.getItemsByIds(username, productIds).stream()
                .collect(toMap(PRODUCT_USER_DETAILS::getId, identity()));
        return productIds.stream()
                .filter(products::containsKey)
                .map(id -> mergeProductWithUserDetails.apply(products.get(id),
                        Optional.ofNullable(userDetails.get(id)).orElseGet(() -> createNewUserDetailsFunction.apply(username, id))))
                .toList();
    }

    private Map<String, PRODUCT> getRawProductsByIds(List<String> productIds) {
        return productDynamoClient.getItemsByIds(productIds).stream()
                .collect(toMap(PRODUCT::getId, identity()));
    }

    public PRODUCT_WITH_USER_DETAILS mergeProductWithDetails(PRODUCT product, PRODUCT_USER_DETAILS userDetails) {
        return mergeProductWithUserDetails.apply(product, userDetails);
    }

    public List<PRODUCT_WITH_USER_DETAILS> findRecentlyDone(int limit, String username, String controllerType) {
        log.info("Finding {} recently done for {}", controllerType, username);
        List<PRODUCT_USER_DETAILS> recentlyDone = productUserDetailsDynamoClient.findObjectsByPartitionKey(username).stream()
                .filter(userDetails -> userDetails.getFinishedOn() != null)
                .sorted((m1, m2) -> m2.getFinishedOn().compareTo(m1.getFinishedOn()))
                .limit(limit)
                .toList();
        Map<String, PRODUCT> products = getRawProductsByIds(recentlyDone.stream()
                .map(PRODUCT_USER_DETAILS::getId)
                .toList());
        return recentlyDone.stream()
                .filter(userDetails -> products.containsKey(userDetails.getId()))
                .map(userDetails -> mergeProductWithUserDetails.apply(products.get(userDetails.getId()), userDetails))
                .toList();
    }

    public PRODUCT_USER_DETAILS getProductUserDetails(String productId, String username) {
        return productUserDetailsDynamoClient.getItemById(username, productId)
                .orElse(createNewUserDetailsFunction.apply(username, productId));
    }


    public void changeUserDetails(String productId, String username, UnaryOperator<PRODUCT_USER_DETAILS> change) {
        repeatOnConflict(() -> {
            PRODUCT_USER_DETAILS userDetails = productUserDetailsDynamoClient.getLatestItemById(username, productId)
                    .orElseGet(() -> createNewUserDetailsFunction.apply(username, productId));
            productUserDetailsDynamoClient.updateItem(change.apply(userDetails).withUpdatedOn(LocalDateTime.now()));
        });
    }

    public Optional<PRODUCT> getRawProductById(String productId) {
        return productDynamoClient.getItemById(productId);
    }

}

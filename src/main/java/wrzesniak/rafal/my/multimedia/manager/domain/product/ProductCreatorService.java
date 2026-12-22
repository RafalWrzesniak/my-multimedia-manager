package wrzesniak.rafal.my.multimedia.manager.domain.product;

import java.net.URL;

public interface ProductCreatorService<PRODUCT_WITH_USER_DETAILS extends ProductWithUserDetails> {

    PRODUCT_WITH_USER_DETAILS createProductFromUrl(URL url, String username);

}

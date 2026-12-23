package wrzesniak.rafal.my.multimedia.manager.web;

import dev.failsafe.Failsafe;
import dev.failsafe.RetryPolicy;
import lombok.RequiredArgsConstructor;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

import java.net.URL;

@Component
@RequiredArgsConstructor
public class PageFetcher {

    private final WebOperations webOperations;
    private final RetryPolicy<Object> retryPolicy;

    public Document fetch(URL url) {
        return Failsafe.with(retryPolicy).get(() -> webOperations.parseUrl(url));
    }
}

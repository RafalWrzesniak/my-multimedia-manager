package wrzesniak.rafal.my.multimedia.manager.util;

import org.jsoup.nodes.Document;
import wrzesniak.rafal.my.multimedia.manager.domain.error.InvalidUrlException;

import java.net.MalformedURLException;
import java.net.URI;
import java.net.URL;
import java.util.Locale;
import java.util.Optional;

// Products are shared between users and keyed by their URL, so one product must have one URL.
public final class ProductUrls {

    private ProductUrls() {
    }

    // Lower-case scheme and host, no query, fragment or trailing slash: what a URL copied from the address bar,
    // a shared link or a search result usually adds to the same page.
    public static URL normalize(URL url) {
        try {
            String path = url.getPath();
            while (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }
            // Built as text: the path keeps its percent-encoding as it is (the URI constructors would encode it again).
            String port = url.getPort() == -1 ? "" : ":" + url.getPort();
            return URI.create(url.getProtocol().toLowerCase(Locale.ROOT) + "://" + url.getHost().toLowerCase(Locale.ROOT)
                    + port + path).toURL();
        } catch (IllegalArgumentException | MalformedURLException _) {
            throw new InvalidUrlException();
        }
    }

    // The page's own address (<link rel="canonical">), e.g. lubimyczytac answers any slug after the book number
    // and names the real one there. Used only when it points to the same site and the same kind of page.
    public static URL canonical(Document page, URL requested) {
        return Optional.ofNullable(page.selectFirst("link[rel=canonical][href]"))
                .map(link -> link.attr("href"))
                .filter(href -> !href.isBlank())
                .flatMap(ProductUrls::parse)
                .map(ProductUrls::normalize)
                .filter(candidate -> sameKindOfPage(requested, candidate))
                .orElseGet(() -> normalize(requested));
    }

    private static Optional<URL> parse(String href) {
        try {
            return Optional.of(URI.create(href.strip()).toURL());
        } catch (IllegalArgumentException | MalformedURLException e) {
            return Optional.empty();
        }
    }

    private static boolean sameKindOfPage(URL requested, URL candidate) {
        return candidate.getProtocol().equals(requested.getProtocol())
                && candidate.getHost().equalsIgnoreCase(requested.getHost())
                && firstPathSegment(candidate).equals(firstPathSegment(requested));
    }

    private static String firstPathSegment(URL url) {
        String[] segments = url.getPath().split("/");
        return segments.length > 1 ? segments[1] : "";
    }
}

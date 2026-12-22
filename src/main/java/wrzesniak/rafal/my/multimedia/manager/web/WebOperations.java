package wrzesniak.rafal.my.multimedia.manager.web;

import lombok.RequiredArgsConstructor;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;

@Component
@RequiredArgsConstructor
public class WebOperations {

    private static final int TIMEOUT_MILLIS = 3000;
    private static final int MAX_BODY_BYTES = 5 * 1024 * 1024;
    private static final int MAX_REDIRECTS = 5;

    public Document parseUrl(URL websiteUrl) throws IOException {
        URL current = websiteUrl;
        for (int redirects = 0; redirects <= MAX_REDIRECTS; redirects++) {
            Connection.Response response = Jsoup.connect(current.toString())
                    .timeout(TIMEOUT_MILLIS)
                    .maxBodySize(MAX_BODY_BYTES)
                    .followRedirects(false)
                    .execute();
            String location = response.header("Location");
            if (response.statusCode() < 300 || response.statusCode() >= 400 || location == null) {
                return response.parse();
            }
            URL next = resolve(current, location);
            if (!sameSite(websiteUrl, next)) {
                throw new IOException("Refused redirect from " + websiteUrl.getHost() + " to " + next.getHost());
            }
            current = next;
        }
        throw new IOException("Too many redirects for " + websiteUrl);
    }

    private static URL resolve(URL base, String location) throws IOException {
        try {
            return base.toURI().resolve(location).toURL();
        } catch (URISyntaxException | IllegalArgumentException e) {
            throw new IOException("Invalid redirect location: " + location, e);
        }
    }

    private static boolean sameSite(URL original, URL next) {
        return original.getProtocol().equals(next.getProtocol())
                && withoutWww(original.getHost()).equalsIgnoreCase(withoutWww(next.getHost()))
                && original.getPort() == next.getPort();
    }

    private static String withoutWww(String host) {
        return host.toLowerCase().startsWith("www.") ? host.substring(4) : host;
    }
}

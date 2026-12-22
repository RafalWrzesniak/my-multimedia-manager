package wrzesniak.rafal.my.multimedia.manager.web;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WebOperationsTest {

    private final WebOperations webOperations = new WebOperations();
    private final AtomicInteger pageRequests = new AtomicInteger();
    private HttpServer server;
    private int port;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        port = server.getAddress().getPort();
        server.createContext("/page", exchange -> {
            pageRequests.incrementAndGet();
            byte[] body = "<html><head><title>Page</title></head></html>".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/html");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.createContext("/same-site", exchange -> redirect(exchange, "/page"));
        server.createContext("/other-site", exchange -> redirect(exchange, "http://127.0.0.1:" + port + "/page"));
        server.createContext("/loop", exchange -> redirect(exchange, "/loop"));
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void shouldFollowRedirectWithinTheSameSite() throws Exception {
        assertEquals("Page", webOperations.parseUrl(url("/same-site")).title());
    }

    @Test
    void shouldRefuseRedirectToAnotherHost() {
        assertThrows(IOException.class, () -> webOperations.parseUrl(url("/other-site")));
        assertEquals(0, pageRequests.get());
    }

    @Test
    void shouldStopAfterTooManyRedirects() {
        assertThrows(IOException.class, () -> webOperations.parseUrl(url("/loop")));
    }

    private URL url(String path) throws Exception {
        return URI.create("http://localhost:" + port + path).toURL();
    }

    private static void redirect(com.sun.net.httpserver.HttpExchange exchange, String location) throws IOException {
        exchange.getResponseHeaders().add("Location", location);
        exchange.sendResponseHeaders(302, -1);
        exchange.close();
    }
}

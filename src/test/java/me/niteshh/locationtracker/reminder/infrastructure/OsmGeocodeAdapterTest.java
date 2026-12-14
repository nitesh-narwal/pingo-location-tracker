package me.niteshh.locationtracker.reminder.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;
import me.niteshh.locationtracker.reminder.application.LocationSearchResult;
import me.niteshh.locationtracker.shared.config.PingoProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Runs against a local stub, so no test ever calls the real OpenStreetMap service. */
class OsmGeocodeAdapterTest {

    private HttpServer server;
    private final AtomicInteger hits = new AtomicInteger();
    private volatile String agent;
    private volatile String rawQuery;
    private volatile int status = 200;
    private OsmGeocodeAdapter adapter;

    @BeforeEach
    void start() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/search", exchange -> {
            hits.incrementAndGet();
            agent = exchange.getRequestHeaders().getFirst("User-Agent");
            rawQuery = exchange.getRequestURI().getRawQuery();
            byte[] body = ("[{\"display_name\":\"India Gate, New Delhi\",\"lat\":\"28.6129\",\"lon\":\"77.2295\"},"
                    + "{\"display_name\":\"no coordinates\",\"lat\":\"x\",\"lon\":\"y\"}]").getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, status == 200 ? body.length : -1);
            if (status == 200) {
                exchange.getResponseBody().write(body);
            }
            exchange.close();
        });
        server.start();

        PingoProperties properties = new PingoProperties();
        properties.getGeocoder().setOsmUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/search");
        properties.getGeocoder().setUserAgent("test-client/1.0");
        adapter = new OsmGeocodeAdapter(properties);
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    @Test
    void returnsPlacesAndSkipsEntriesWithoutCoordinates() {
        var found = adapter.search("india gate");

        assertThat(found).hasSize(1);
        LocationSearchResult gate = found.get(0);
        assertThat(gate.label()).isEqualTo("India Gate, New Delhi");
        assertThat(gate.latitude()).isEqualTo(28.6129);
        assertThat(gate.longitude()).isEqualTo(77.2295);
    }

    @Test
    void namesItselfAndEncodesTheQuery() {
        adapter.search("tea & toast #1");

        assertThat(agent).isEqualTo("test-client/1.0");
        assertThat(rawQuery).contains("q=tea%20%26%20toast%20%231").contains("format=jsonv2");
    }

    @Test
    void remembersAnswersInsteadOfAskingAgain() {
        adapter.search("India Gate");
        adapter.search("  india gate ");

        assertThat(hits).hasValue(1);
    }

    @Test
    void failureGivesNoResultsAndIsNotRemembered() {
        status = 500;
        assertThat(adapter.search("nowhere")).isEmpty();

        status = 200;
        assertThat(adapter.search("nowhere")).hasSize(1);
        assertThat(hits).hasValue(2);
    }
}

package monitoring;

import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public final class MetricsServer {

    private MetricsServer() {
    }

    public static HttpServer start() throws IOException {

        HttpServer server = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 8081),
                0
        );

        server.createContext("/metrics", exchange -> {

            byte[] response = DeliveryMetrics.scrape()
                    .getBytes(StandardCharsets.UTF_8);

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "text/plain; version=0.0.4; charset=utf-8"
            );

            exchange.sendResponseHeaders(
                    200,
                    response.length
            );

            try (OutputStream output =
                         exchange.getResponseBody()) {

                output.write(response);
            }
        });

        server.start();

        System.out.println(
                "Metrics: http://localhost:8081/metrics"
        );

        return server;
    }
}
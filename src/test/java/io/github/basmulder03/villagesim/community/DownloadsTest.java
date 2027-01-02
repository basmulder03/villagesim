package io.github.basmulder03.villagesim.community;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.sun.net.httpserver.HttpServer;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DownloadsTest {
    private static String entry(String name, String content, int version) throws Exception {
        String hash = HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8)));
        return "{\"name\":\"" + name + "\",\"sha256\":\"" + hash + "\",\"data_version\":" + version + "}";
    }

    @Test
    void onlySoundEntriesAreWritten(@TempDir Path folder) throws Exception {
        String manifest = "{\"buildings\":[" + entry("hut", "{}", 10) + "," + entry("newer", "{}", 99) + ","
                + entry("../evil", "{}", 10) + "," + entry("forged", "something else", 10) + "]}";
        Map<String, String> files = Map.of("/manifest.json", manifest, "/blueprints/hut.json", "{}",
                "/blueprints/forged.json", "{}");
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String found = files.get(exchange.getRequestURI().getPath());
            byte[] body = (found == null ? "" : found).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(found == null ? 404 : 200, body.length);
            try (var out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        try {
            URI address = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/");
            Path cache = folder.resolve("cache");
            assertEquals(1, Downloads.fetch(address, 10, cache));
            assertEquals(0, Downloads.fetch(address, 10, cache), "an unchanged file is not fetched again");
            try (var written = Files.list(cache)) {
                assertEquals(java.util.List.of(cache.resolve("hut.json")), written.toList());
            }
            assertFalse(Files.exists(folder.resolve("evil.json")));
        } finally {
            server.stop(0);
        }
    }
}

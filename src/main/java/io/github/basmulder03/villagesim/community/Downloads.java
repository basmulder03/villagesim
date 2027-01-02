package io.github.basmulder03.villagesim.community;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.regex.Pattern;

/** Copies the approved buildings of a community server into a folder. Knows nothing of the game. */
final class Downloads {
    private static final int MAX_BYTES = 512 * 1024;
    private static final int MAX_BUILDINGS = 200;
    private static final Duration WAIT = Duration.ofSeconds(10);
    private static final Pattern NAME = Pattern.compile("[a-z0-9_]{1,32}");

    private Downloads() {
    }

    /**
     * Fetches what is new or changed. A file is only written when its hash matches the manifest; what is already
     * there is kept, also when the server no longer lists it.
     *
     * @param dataVersion of this game: buildings made with a newer one are left out
     * @return how many files were written
     */
    static int fetch(URI server, int dataVersion, Path folder) throws IOException, InterruptedException {
        if (!"http".equals(server.getScheme()) && !"https".equals(server.getScheme())) {
            throw new IOException("Only http and https addresses: " + server);
        }
        HttpClient client = HttpClient.newBuilder().connectTimeout(WAIT).build();
        String base = server.toString().replaceAll("/+$", "");
        int written = 0;
        try {
            JsonObject manifest = JsonParser.parseString(
                    new String(get(client, base + "/manifest.json"), StandardCharsets.UTF_8)).getAsJsonObject();
            var buildings = manifest.getAsJsonArray("buildings");
            Files.createDirectories(folder);
            for (int i = 0; i < Math.min(buildings.size(), MAX_BUILDINGS); i++) {
                JsonObject entry = buildings.get(i).getAsJsonObject();
                String name = entry.get("name").getAsString();
                String hash = entry.get("sha256").getAsString();
                // The name becomes a file name, so nothing but these characters.
                if (!NAME.matcher(name).matches() || entry.get("data_version").getAsInt() > dataVersion) {
                    continue;
                }
                Path file = folder.resolve(name + ".json");
                if (Files.isRegularFile(file) && hash(Files.readAllBytes(file)).equals(hash)) {
                    continue;
                }
                byte[] content = get(client, base + "/blueprints/" + name + ".json");
                if (hash(content).equals(hash)) {
                    Files.write(file, content);
                    written++;
                }
            }
        } catch (RuntimeException e) {
            throw new IOException("Unreadable answer from " + server, e);
        }
        return written;
    }

    private static byte[] get(HttpClient client, String address) throws IOException, InterruptedException {
        HttpResponse<InputStream> response = client.send(
                HttpRequest.newBuilder(URI.create(address)).timeout(WAIT).build(),
                HttpResponse.BodyHandlers.ofInputStream());
        try (InputStream body = response.body()) {
            byte[] content = body.readNBytes(MAX_BYTES + 1);
            if (response.statusCode() != 200 || content.length > MAX_BYTES) {
                throw new IOException(address + " answered " + response.statusCode() + " or too much");
            }
            return content;
        }
    }

    private static String hash(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}

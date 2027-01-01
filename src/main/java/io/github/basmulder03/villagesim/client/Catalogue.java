package io.github.basmulder03.villagesim.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** The shapes of all glasses and jewellery, read once from {@code assets/villagesim/accessories.json}. */
record Catalogue(List<String> materials, int swatchRow, List<Piece> pieces) {
    record Box(float x, float y, float z, float width, float height, float depth, String material) {
    }

    /** @param anchor the model part it moves with: head, body, right_arm or left_arm */
    record Piece(String slot, String name, String anchor, List<Box> boxes) {
    }

    static final Catalogue SHAPES = load();

    private static Catalogue load() {
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(
                Catalogue.class.getResourceAsStream("/assets/villagesim/accessories.json")), StandardCharsets.UTF_8)) {
            JsonObject root = JsonParser.parseReader(reader).getAsJsonObject();
            List<Piece> pieces = new ArrayList<>();
            for (JsonElement element : root.getAsJsonArray("pieces")) {
                JsonObject piece = element.getAsJsonObject();
                List<Box> boxes = new ArrayList<>();
                for (JsonElement entry : piece.getAsJsonArray("boxes")) {
                    JsonArray box = entry.getAsJsonArray();
                    boxes.add(new Box(box.get(0).getAsFloat(), box.get(1).getAsFloat(), box.get(2).getAsFloat(),
                            box.get(3).getAsFloat(), box.get(4).getAsFloat(), box.get(5).getAsFloat(),
                            box.get(6).getAsString()));
                }
                pieces.add(new Piece(piece.get("slot").getAsString(), piece.get("name").getAsString(),
                        piece.get("anchor").getAsString(), boxes));
            }
            return new Catalogue(root.getAsJsonArray("materials").asList().stream().map(JsonElement::getAsString)
                    .toList(), root.get("swatch_row").getAsInt(), pieces);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}

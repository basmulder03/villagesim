package io.github.basmulder03.villagesim.path;

/** A block position, free of game types so the route search can be tested without a game. */
public record Cell(int x, int y, int z) {
    public double distance(Cell other) {
        double dx = x - other.x;
        double dy = y - other.y;
        double dz = z - other.z;
        return Math.sqrt(dx * dx + dy * dy + dz * dz);
    }
}

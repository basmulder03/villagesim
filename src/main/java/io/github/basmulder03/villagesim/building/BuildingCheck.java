package io.github.basmulder03.villagesim.building;

import io.github.basmulder03.villagesim.block.StructureTokenBlock;
import io.github.basmulder03.villagesim.config.ServerConfig;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
//? if >=26.1 {
/*import net.minecraft.resources.Identifier;
*///?} else {
import net.minecraft.resources.ResourceLocation;
//?}

/** Holds the room behind a token's door against the requirements of its type. */
public final class BuildingCheck {
    /**
     * @param room     absent when no closed room was found
     * @param problems why the room does not count, empty when it does
     * @param found    the required blocks that are there, such as beds and work stations
     */
    public record Report(Optional<RoomScanner.Room> room, List<Component> problems, List<BlockPos> found) {
        public boolean valid() {
            return problems.isEmpty();
        }
    }

    private BuildingCheck() {
    }

    public static Report check(Level level, BlockPos token, BuildingType type) {
        Optional<BlockPos> door = StructureTokenBlock.doorBeside(level, token, level.getBlockState(token));
        if (door.isEmpty()) {
            return failed("message.villagesim.no_door");
        }
        Direction facing = level.getBlockState(token).getValue(StructureTokenBlock.FACING);
        int limit = ServerConfig.MAX_ROOM_SIZE.get();
        // The token may hang inside or outside: look on its own side of the door first, then behind it.
        Optional<RoomScanner.Room> room = RoomScanner.scan(level, door.get().relative(facing), limit)
                .or(() -> RoomScanner.scan(level, door.get().relative(facing.getOpposite()), limit));
        if (room.isEmpty()) {
            return failed("message.villagesim.not_closed");
        }
        Requirements needed = Requirements.DATA.all().get(type.id());
        if (needed == null) {
            return failed("message.villagesim.no_requirements");
        }
        return new Report(room, problems(level, room.get(), needed), required(level, room.get(), needed));
    }

    private static List<Component> problems(Level level, RoomScanner.Room room, Requirements needed) {
        List<Component> problems = new ArrayList<>();
        long floor = room.inside().stream().filter(cell -> room.edge().contains(cell.below())).count();
        if (floor < needed.minFloor()) {
            problems.add(Component.translatable("message.villagesim.too_small", floor, needed.minFloor()));
        }
        long lights = Stream.concat(room.inside().stream(), room.edge().stream())
                .filter(pos -> level.getBlockState(pos).getLightEmission(level, pos) > 0).count();
        if (lights < needed.lights()) {
            problems.add(Component.translatable("message.villagesim.too_dark", lights, needed.lights()));
        }
        for (Requirements.Needed block : needed.blocks()) {
            long found = contents(level, room).filter(state -> matches(state, block.match())).count();
            if (found < block.count()) {
                problems.add(Component.translatable("message.villagesim.missing", block.count() - found,
                        block.match()));
            }
        }
        return problems;
    }

    private static List<BlockPos> required(Level level, RoomScanner.Room room, Requirements needed) {
        return Stream.concat(room.inside().stream(), room.edge().stream())
                .filter(pos -> needed.blocks().stream()
                        .anyMatch(block -> matches(level.getBlockState(pos), block.match())))
                .toList();
    }

    /** Everything in and around the room; a bed counts once. */
    private static Stream<BlockState> contents(Level level, RoomScanner.Room room) {
        return Stream.concat(room.inside().stream(), room.edge().stream())
                .map(level::getBlockState)
                .filter(state -> !(state.getBlock() instanceof BedBlock)
                        || state.getValue(BedBlock.PART) == BedPart.HEAD);
    }

    private static boolean matches(BlockState state, String match) {
        boolean tag = match.startsWith("#");
        String name = tag ? match.substring(1) : match;
        //? if >=26.1 {
        /*Identifier id = Identifier.tryParse(name);
        *///?} else {
        ResourceLocation id = ResourceLocation.tryParse(name);
        //?}
        if (id == null) {
            return false;
        }
        return tag ? state.is(TagKey.create(Registries.BLOCK, id))
                : BuiltInRegistries.BLOCK.getKey(state.getBlock()).equals(id);
    }

    private static Report failed(String key) {
        return new Report(Optional.empty(), List.of(Component.translatable(key)), List.of());
    }
}

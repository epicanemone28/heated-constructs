package asof.heated_constructs.client;

import static asof.heated_constructs.registry.ModBlocks.*;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;

import asof.heated_constructs.network.fluid.FluidNetwork;
import asof.heated_constructs.network.heat.ServerHeatNetwork;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Places the demonstration stations relative to the superflat surface at the origin. */
final class TestWorldLayout {
    private static final int HALF_WIDTH = 30;
    private static final int HALF_DEPTH = 24;
    private static final int SPAWN_Z = 18;
    private final ServerLevel level;
    private final int floor;

    private TestWorldLayout(ServerLevel level) {
        this.level = level;
        floor = level.getChunk(0, 0).getHeight(Heightmap.Types.WORLD_SURFACE, 0, 0);
    }

    static void build(ServerLevel level) {
        new TestWorldLayout(level).placeStations();
    }

    private void placeStations() {
        level.setDayTime(6000);
        for (int x = -HALF_WIDTH; x <= HALF_WIDTH; x++) {
            for (int z = -HALF_DEPTH; z <= HALF_DEPTH; z++) {
                boolean border = Math.abs(x) == HALF_WIDTH || Math.abs(z) == HALF_DEPTH;
                Block tile = border ? PIPEWORK_BRICK_BLOCK.get() : Blocks.SMOOTH_STONE;
                if (x % 5 == 0 && z % 5 == 0) {
                    tile = Blocks.SEA_LANTERN;
                }
                level.setBlock(new BlockPos(x, floor, z), tile.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        buildOverlook();

        // TODO: Add a mixed-fluid station when a second independent fluid source is available.
        label(-9, 7, "Empty", "No supply");
        line(-11, -7, 6);
        label(0, 7, "Water", "Open outlet");
        block(-3, 6, CHEAT_QUENCHER.get());
        line(-2, 2, 6);
        label(9, 7, "Blocked", "Break the cap");
        block(6, 6, CHEAT_QUENCHER.get());
        line(7, 11, 6);
        block(12, 6, PIPEWORK_BRICK_BLOCK.get());

        label(-9, 2, "Branch", "Two outlets");
        block(-12, 1, CHEAT_QUENCHER.get());
        line(-11, -10, 1);
        block(-9, 1, PIPE_JUNCTION.get());
        line(-8, -7, 1);
        column(-9, -2, 0);

        label(0, 2, "Merge", "Two sources");
        block(-3, 1, CHEAT_QUENCHER.get());
        block(3, 1, CHEAT_QUENCHER.get());
        line(-2, -1, 1);
        line(1, 2, 1);
        block(0, 1, PIPE_JUNCTION.get());
        column(0, -2, 0);

        label(9, 2, "Loop", "Parallel paths");
        block(5, 1, CHEAT_QUENCHER.get());
        line(6, 6, 1);
        for (int x : new int[] {7, 11}) {
            block(x, 1, PIPE_JUNCTION.get());
            block(x, -3, PIPE_JUNCTION.get());
            column(x, -2, 0);
        }
        line(8, 10, 1);
        line(8, 10, -3);
        line(12, 13, 1);

        Block[] machines = {
            COAL_GENERATOR.get(),
            MIXER.get(),
            BLAST_ALLOY_FORGE.get(),
            SCARMETAL_SAW.get(),
            SHUNT_DEPOT.get()
        };
        for (int i = 0; i < machines.length; i++) {
            int x = i * 5 - 10;
            block(x, -8, machines[i]);
            block(x - 1, -8, SCARMETAL_HEAT_CABLE.get());
            block(x - 2, -8, CHEAT_HEATER.get());
            ServerHeatNetwork.rebuildAt(level, pos(x - 2, -8));
        }
        label(0, -6, "Heat networks", "Machines");
        block(-4, -10, PIPEWORK_CRATE_BLOCK.get());
        block(-2, -10, HYPERDUCTILE_GLASS.get());
        block(0, -10, SCARMETAL_BLOCK.get());
        block(2, -10, SCARMETAL_PLATING.get());
        block(4, -10, SCARMETAL_STRUCTS.get());

        for (int x : new int[] {-9, 0, 9}) {
            FluidNetwork.NetworkStatusMaybeChanged(level, pos(x, 6));
            FluidNetwork.NetworkStatusMaybeChanged(level, pos(x, 1));
        }
    }

    private void buildOverlook() {
        // Two descending steps leave a clear approach to the demonstrations.
        for (int x = -3; x <= 3; x++) {
            for (int z = SPAWN_Z - 2; z <= SPAWN_Z + 2; z++) {
                level.setBlockAndUpdate(pos(x, z).below(), PIPEWORK_BRICK_BLOCK.get().defaultBlockState());
                if (z > SPAWN_Z - 2) {
                    level.setBlockAndUpdate(pos(x, z), Blocks.SMOOTH_STONE.defaultBlockState());
                }
            }
        }
        level.setDefaultSpawnPos(pos(0, SPAWN_Z).above(), Direction.NORTH.toYRot());
    }

    private BlockPos pos(
            int x,
            int z
    ) {
        return new BlockPos(x, floor + 2, z);
    }

    private void block(
            int x,
            int z,
            Block block
    ) {
        level.setBlockAndUpdate(pos(x, z).below(), PIPEWORK_BRICK_BLOCK.get().defaultBlockState());
        BlockState state = block.defaultBlockState();
        if (state.hasProperty(HORIZONTAL_FACING)) {
            state = state.setValue(HORIZONTAL_FACING, Direction.SOUTH);
        }
        place(pos(x, z), state);
    }

    private void line(
            int start,
            int end,
            int z
    ) {
        BlockState tube = PIPEWORKS_TUBE_BLOCK.get().defaultBlockState().setValue(AXIS, Direction.Axis.X);
        for (int x = start; x <= end; x++) {
            place(pos(x, z), tube);
        }
    }

    private void column(
            int x,
            int start,
            int end
    ) {
        BlockState tube = PIPEWORKS_TUBE_BLOCK.get().defaultBlockState().setValue(AXIS, Direction.Axis.Z);
        for (int z = start; z <= end; z++) {
            place(pos(x, z), tube);
        }
    }

    private void place(
            BlockPos pos,
            BlockState state
    ) {
        level.setBlockAndUpdate(pos, Block.updateFromNeighbourShapes(state, level, pos));
    }

    private void label(
            int x,
            int z,
            String title,
            String detail
    ) {
        BlockPos pos = pos(x, z).below();
        level.setBlockAndUpdate(pos, Blocks.OAK_SIGN.defaultBlockState());
        if (level.getBlockEntity(pos) instanceof SignBlockEntity sign) {
            sign.updateText(
                    text ->
                            text.setMessage(1, Component.literal(title))
                                    .setMessage(2, Component.literal(detail)),
                    true);
        }
    }
}

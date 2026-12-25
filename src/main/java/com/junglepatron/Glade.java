package com.junglepatron;

import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerChunkEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.FillBiomeCommand;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.structure.StructureContext;
import net.minecraft.structure.StructurePiece;
import net.minecraft.structure.StructurePieceType;
import net.minecraft.structure.StructureStart;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.Heightmap;
import net.minecraft.world.StructureWorldAccess;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.StructureAccessor;
import net.minecraft.world.gen.chunk.ChunkGenerator;
import net.minecraft.world.gen.structure.Structure;
import net.minecraft.world.gen.structure.StructureType;
import java.util.*;

/** Поляна Покровителя Джунглей: строится как структура, а затем ей назначается свой биом. */
public final class Glade {
    private static final int R = 11;
    private static final RegistryKey<Biome> BIOME = RegistryKey.of(RegistryKeys.BIOME, JungleMod.id("glade"));
    private static StructureType<GladeStructure> type;
    private static StructurePieceType pieceType;
    private static final Map<ServerWorld, Set<BlockPos>> PENDING = new HashMap<>();

    public static void register() {
        type = Registry.register(Registries.STRUCTURE_TYPE, JungleMod.id("glade"), () -> GladeStructure.CODEC);
        pieceType = Registry.register(Registries.STRUCTURE_PIECE, JungleMod.id("glade"),
            (StructurePieceType.Simple) Piece::new);

        ServerChunkEvents.CHUNK_LOAD.register((world, chunk) -> {
            for (StructureStart start : chunk.getStructureStarts().values()) {
                if (!(start.getStructure() instanceof GladeStructure) || !start.hasChildren()) continue;
                BlockBox box = start.getChildren().get(0).getBoundingBox();
                PENDING.computeIfAbsent(world, w -> new HashSet<>()).add(new BlockPos(
                    (box.getMinX() + box.getMaxX()) / 2, box.getMinY() + 3, (box.getMinZ() + box.getMaxZ()) / 2));
            }
        });
        ServerTickEvents.END_WORLD_TICK.register(world -> {
            Set<BlockPos> set = PENDING.get(world);
            if (set == null || set.isEmpty() || world.getTime() % 20 != 0) return;
            world.getRegistryManager().getOrThrow(RegistryKeys.BIOME).getEntry(BIOME.getValue()).ifPresent(biome ->
                set.removeIf(center -> world.getBiome(center).matchesKey(BIOME)
                    || FillBiomeCommand.fillBiome(world, center.add(-R, -4, -R), center.add(R, 12, R), biome)
                        .left().isPresent()));
        });
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> PENDING.clear());
    }

    public static class GladeStructure extends Structure {
        public static final MapCodec<GladeStructure> CODEC = createCodec(GladeStructure::new);

        public GladeStructure(Config config) { super(config); }

        @Override
        protected Optional<StructurePosition> getStructurePosition(Context context) {
            int x = context.chunkPos().getCenterX(), z = context.chunkPos().getCenterZ();
            int floor = context.chunkGenerator().getHeightOnGround(x, z, Heightmap.Type.WORLD_SURFACE_WG,
                context.world(), context.noiseConfig()) - 1;
            if (floor < context.chunkGenerator().getSeaLevel()) return Optional.empty();
            BlockPos center = new BlockPos(x, floor, z);
            return Optional.of(new StructurePosition(center, collector -> collector.addPiece(new Piece(center))));
        }

        @Override
        public StructureType<?> getType() { return type; }
    }

    public static class Piece extends StructurePiece {
        Piece(BlockPos c) {
            super(pieceType, 0, new BlockBox(c.getX() - R, c.getY() - 3, c.getZ() - R,
                c.getX() + R, c.getY() + 28, c.getZ() + R));
        }

        Piece(NbtCompound nbt) { super(pieceType, nbt); }

        @Override
        protected void writeNbt(StructureContext context, NbtCompound nbt) {}

        @Override
        public void generate(StructureWorldAccess world, StructureAccessor accessor, ChunkGenerator generator,
                             Random random, BlockBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
            BlockBox box = getBoundingBox();
            int cx = (box.getMinX() + box.getMaxX()) / 2, cz = (box.getMinZ() + box.getMaxZ()) / 2;
            int floor = box.getMinY() + 3;
            BlockState[] flowers = {Blocks.POPPY.getDefaultState(), Blocks.DANDELION.getDefaultState(),
                Blocks.BLUE_ORCHID.getDefaultState(), Blocks.ALLIUM.getDefaultState(),
                Blocks.AZURE_BLUET.getDefaultState(), Blocks.OXEYE_DAISY.getDefaultState(),
                Blocks.CORNFLOWER.getDefaultState(), Blocks.ORANGE_TULIP.getDefaultState()};
            BlockPos.Mutable pos = new BlockPos.Mutable();
            for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) {
                int d = dx * dx + dz * dz;
                int x = cx + dx, z = cz + dz;
                if (d > R * R + 2 || !chunkBox.contains(pos.set(x, floor, z))) continue;
                for (int y = floor + 1; y <= box.getMaxY(); y++)
                    world.setBlockState(pos.set(x, y, z), Blocks.AIR.getDefaultState(), 2);
                for (int y = floor - 3; y < floor; y++)
                    world.setBlockState(pos.set(x, y, z), Blocks.DIRT.getDefaultState(), 2);
                boolean stone = d <= 10;
                world.setBlockState(pos.set(x, floor, z), (stone ? Blocks.MOSSY_COBBLESTONE : Blocks.GRASS_BLOCK)
                    .getDefaultState(), 2);
                int hash = Math.floorMod(x * 73428767 ^ z * 912931, 1000);
                if (!stone && hash < 380)
                    world.setBlockState(pos.set(x, floor + 1, z), flowers[hash % flowers.length], 2);
            }
            for (int[] p : new int[][] {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
                for (int y = 1; y <= 3; y++)
                    put(world, chunkBox, pos.set(cx + p[0], floor + y, cz + p[1]),
                        y == 3 ? Blocks.LANTERN.getDefaultState() : Blocks.MOSSY_STONE_BRICK_WALL.getDefaultState());
            }
            put(world, chunkBox, pos.set(cx, floor + 1, cz), JungleMod.ALTAR.getDefaultState());
        }

        private static void put(StructureWorldAccess world, BlockBox chunkBox, BlockPos pos, BlockState state) {
            if (chunkBox.contains(pos)) world.setBlockState(pos, state, 2);
        }
    }
}

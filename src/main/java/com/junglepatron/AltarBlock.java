package com.junglepatron;

import net.minecraft.block.*;
import net.minecraft.entity.SpawnReason;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.StateManager;
import net.minecraft.state.property.BooleanProperty;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.random.Random;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.util.shape.VoxelShapes;
import net.minecraft.world.BlockView;
import net.minecraft.world.Difficulty;
import net.minecraft.world.World;

/** Каменный алтарь со змеёй: нажатие зажигает змею и призывает Покровителя. */
public class AltarBlock extends Block {
    public static final BooleanProperty LIT = BooleanProperty.of("lit");
    public static final BooleanProperty SUMMONED = BooleanProperty.of("summoned");
    private static final VoxelShape SHAPE = VoxelShapes.union(
        Block.createCuboidShape(0, 0, 0, 16, 6, 16), Block.createCuboidShape(3, 6, 3, 13, 16, 13));

    public AltarBlock(Settings settings) {
        super(settings);
        setDefaultState(getDefaultState().with(LIT, false).with(SUMMONED, false));
    }

    @Override
    protected void appendProperties(StateManager.Builder<Block, BlockState> builder) { builder.add(LIT, SUMMONED); }

    @Override
    protected VoxelShape getOutlineShape(BlockState state, BlockView world, BlockPos pos, ShapeContext context) {
        return SHAPE;
    }

    private static boolean bossNearby(World world, BlockPos pos) {
        return !world.getEntitiesByClass(PatronEntity.class, new Box(pos).expand(64), e -> e.isAlive()).isEmpty();
    }

    @Override
    protected ActionResult onUse(BlockState state, World world, BlockPos pos, PlayerEntity player, BlockHitResult hit) {
        if (!(world instanceof ServerWorld server)) return ActionResult.SUCCESS;
        if (world.getDifficulty() == Difficulty.PEACEFUL) {
            player.sendMessage(Text.translatable("message.junglepatron.peaceful").formatted(Formatting.GRAY), true);
        } else if (state.get(LIT) || bossNearby(world, pos)) {
            player.sendMessage(Text.translatable("message.junglepatron.awake").formatted(Formatting.GREEN), true);
        } else {
            server.setBlockState(pos, state.with(LIT, true));
            server.playSound(null, pos, SoundEvents.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 2f, 0.6f);
            server.scheduleBlockTick(pos, this, 50);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    protected void scheduledTick(BlockState state, ServerWorld world, BlockPos pos, Random random) {
        if (!state.get(LIT)) return;
        if (!state.get(SUMMONED)) {
            // Первый тик после нажатия призывает босса.
            BlockPos spot = pos.north(4);
            while (!world.getBlockState(spot).getCollisionShape(world, spot).isEmpty() && spot.getY() < pos.getY() + 8)
                spot = spot.up();
            PatronEntity boss = JungleMod.PATRON.spawn(world, spot, SpawnReason.TRIGGERED);
            if (boss == null) {
                world.setBlockState(pos, state.with(LIT, false));
                return;
            }
            world.setBlockState(pos, state.with(SUMMONED, true));
            world.spawnParticles(ParticleTypes.HAPPY_VILLAGER, boss.getX(), boss.getY() + 2, boss.getZ(), 80, 1.5, 2, 1.5, 0);
            world.playSound(null, pos, SoundEvents.ENTITY_RAVAGER_ROAR, SoundCategory.HOSTILE, 3f, 0.6f);
            world.scheduleBlockTick(pos, this, 100);
        } else if (bossNearby(world, pos)) {
            world.scheduleBlockTick(pos, this, 100);
        } else {
            // Босса не стало: змея гаснет, алтарь снова готов.
            world.setBlockState(pos, state.with(LIT, false).with(SUMMONED, false));
        }
    }
}

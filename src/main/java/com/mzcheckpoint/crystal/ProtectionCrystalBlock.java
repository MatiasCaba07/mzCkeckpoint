package com.mzcheckpoint.crystal;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The single crystal type: a small faceted gem (not a cube) that grows from the face it is placed on, like an amethyst cluster: floor, ceiling or any wall.
 * FACING = the direction the crystal points (away from the block it is attached to). It breaks if that block disappears.
 * ACTIVE is purely visual (brighter model, more light, ambient particles): {@link CrystalService} sets it when the perimeter this crystal belongs to is active.
 * The level of protection never depends on the block: only on how many crystals there are and where.
 * Placement/removal by ANY means (player, explosion, piston, /setblock, Return by Death revert) reaches the service through onPlace / affectNeighborsAfterRemoval.
 * UNVERIFIED APIs: BlockBehaviour#onPlace, #affectNeighborsAfterRemoval(BlockState,ServerLevel,BlockPos,boolean) (1.21.5+), #useWithoutItem, #canSurvive,
 * #updateShape(BlockState,LevelReader,ScheduledTickAccess,BlockPos,Direction,BlockPos,BlockState,RandomSource) (1.21.2+), #getShape, Block#animateTick,
 * BlockStateProperties.FACING, BlockPlaceContext#getClickedFace/getClickedPos.
 */
public final class ProtectionCrystalBlock extends Block {
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING;

    private static final VoxelShape UP = Block.box(4, 0, 4, 12, 13, 12), DOWN = Block.box(4, 3, 4, 12, 16, 12),
        NORTH = Block.box(4, 4, 3, 12, 12, 16), SOUTH = Block.box(4, 4, 0, 12, 12, 13),
        EAST = Block.box(0, 4, 4, 13, 12, 12), WEST = Block.box(3, 4, 4, 16, 12, 12);

    public ProtectionCrystalBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(ACTIVE, false).setValue(FACING, Direction.UP));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(ACTIVE, FACING); }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter g, BlockPos pos, CollisionContext c) {
        return switch (s.getValue(FACING)) { case UP -> UP; case DOWN -> DOWN; case NORTH -> NORTH; case SOUTH -> SOUTH; case EAST -> EAST; case WEST -> WEST; };
    }

    /** Points away from the clicked face; cannot be placed where there is nothing sturdy to hold it. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = defaultBlockState().setValue(FACING, ctx.getClickedFace());
        return s.canSurvive(ctx.getLevel(), ctx.getClickedPos()) ? s : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction f = state.getValue(FACING);
        BlockPos base = pos.relative(f.getOpposite());
        return level.getBlockState(base).isFaceSturdy(level, base, f);
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos, Direction dir, BlockPos npos, BlockState nstate, RandomSource random) {
        if (dir == state.getValue(FACING).getOpposite() && !state.canSurvive(level, pos)) return Blocks.AIR.defaultBlockState();
        return super.updateShape(state, level, ticks, pos, dir, npos, nstate, random);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, pos, oldState, movedByPiston);
        if (level instanceof ServerLevel sl) CrystalService.notifyChanged(sl, pos);
    }

    @Override
    protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos, boolean movedByPiston) {
        super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
        CrystalService.notifyChanged(level, pos);
    }

    /** Empty-handed (or any non-crystal item) right click: shows the status of the perimeter. Holding a crystal keeps placing. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player.getMainHandItem().is(asItem())) return InteractionResult.PASS;
        if (!level.isClientSide() && level instanceof ServerLevel sl) CrystalService.inspect(sl, pos, player);
        return InteractionResult.SUCCESS;
    }

    /** Discreet particles, only while the perimeter is active (client side, vanilla idiom: no server cost). */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(ACTIVE) || random.nextInt(8) != 0) return;
        Direction f = state.getValue(FACING);
        level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.5 + f.getStepX() * 0.3 + (random.nextDouble() - 0.5) * 0.25, pos.getY() + 0.5 + f.getStepY() * 0.3,
            pos.getZ() + 0.5 + f.getStepZ() * 0.3 + (random.nextDouble() - 0.5) * 0.25, 0.0, 0.02, 0.0);
    }
}

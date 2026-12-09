package com.mzcheckpoint.structure;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** One cell of the Garden Gate (3x4 niche). GLOW: 0 sealed, 1 stirring, 2 radiant, 3 open. Behaviour lives in {@link GardenGateService}. */
public final class GardenGateBlock extends Block {
    public static final IntegerProperty GLOW = IntegerProperty.create("glow", 0, 3);

    public GardenGateBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(GLOW, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(GLOW); }
}

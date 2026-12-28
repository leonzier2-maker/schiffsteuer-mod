package at.mod.schiffsteuer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Landestuetze: faehrt ein Bein in den freien Platz darunter aus. */
public class GearBlock extends ModuleBlock {
    static final BooleanProperty EXTENDED = BlockStateProperties.EXTENDED;

    public GearBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(EXTENDED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(EXTENDED);
    }

    static void toggle(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        boolean out = !state.getValue(EXTENDED);
        BlockPos below = pos.below();
        if (out) {
            if (!level.getBlockState(below).canBeReplaced()) return;
            level.setBlock(below, Mod_.LEG.get().defaultBlockState(), 3);
        } else if (level.getBlockState(below).is(Mod_.LEG.get())) {
            level.removeBlock(below, false);
        }
        level.setBlock(pos, state.setValue(EXTENDED, out), 3);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
        if (!state.is(next.getBlock()) && level.getBlockState(pos.below()).is(Mod_.LEG.get())) {
            level.removeBlock(pos.below(), false);
        }
        super.onRemove(state, level, pos, next, moved);
    }

    static class Leg extends Block {
        Leg(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return Block.box(3, 0, 3, 13, 16, 13);
        }
    }
}

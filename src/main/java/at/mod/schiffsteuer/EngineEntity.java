package at.mod.schiffsteuer;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;


public class EngineEntity extends BlockEntity {
    public EngineEntity(BlockPos pos, BlockState state) {
        super(Mod_.ENGINE_BE.get(), pos, state);
    }
}

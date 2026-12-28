package at.mod.schiffsteuer;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public class EngineEntity extends BlockEntity implements BlockEntitySubLevelActor {
    private static final Map<ServerSubLevel, Map<BlockPos, Long>> SEEN = new WeakHashMap<>();

    public EngineEntity(BlockPos pos, BlockState state) {
        super(Mod_.ENGINE_BE.get(), pos, state);
    }

    @Override
    public void sable$tick(ServerSubLevel ship) {
        SEEN.computeIfAbsent(ship, s -> new HashMap<>()).put(worldPosition, level.getGameTime());
    }

    static int count(ServerSubLevel ship, long now) {
        Map<BlockPos, Long> engines = SEEN.get(ship);
        if (engines == null) return 0;
        engines.values().removeIf(t -> now - t > 5);
        return engines.size();
    }
}

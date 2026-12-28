package at.mod.schiffsteuer;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ConsoleEntity extends BlockEntity implements BlockEntitySubLevelActor {
    static final Map<UUID, ConsoleEntity> PILOTS = new HashMap<>();
    private UUID pilot;
    private int keys;
    private long lastInput;

    public ConsoleEntity(BlockPos pos, BlockState state) {
        super(Mod_.CONSOLE_BE.get(), pos, state);
    }

    boolean toggle(Player player) {
        if (player.getUUID().equals(pilot)) {
            stop();
            return false;
        }
        stop();
        ConsoleEntity old = PILOTS.put(player.getUUID(), this);
        if (old != null) old.pilot = null;
        pilot = player.getUUID();
        keys = 0;
        lastInput = level.getGameTime();
        return true;
    }

    private void stop() {
        if (pilot != null) PILOTS.remove(pilot, this);
        pilot = null;
        keys = 0;
    }

    void input(int newKeys) {
        keys = newKeys;
        lastInput = level.getGameTime();
    }

    private int axis(int plus, int minus) {
        return ((keys & plus) != 0 ? 1 : 0) - ((keys & minus) != 0 ? 1 : 0);
    }

    @Override
    public void sable$physicsTick(ServerSubLevel ship, RigidBodyHandle handle, double dt) {
        if (pilot == null) return;
        // Ohne Signal (z. B. ausgestiegen) wird die Steuerung abgeschaltet
        if (isRemoved() || level.getGameTime() - lastInput > 40) {
            stop();
            return;
        }
        int engines = EngineEntity.count(ship, level.getGameTime());
        double speed = engines == 0 ? 3 : Math.min(8 * engines, 32);
        if (engines > 0 && (keys & InputPayload.BOOST) != 0) speed *= 3;

        var rot = ship.logicalPose().orientation();
        Direction f = getBlockState().getValue(ConsoleBlock.FACING);
        Vector3d forward = rot.transform(new Vector3d(f.getStepX(), 0, f.getStepZ()));
        forward.y = 0;
        if (forward.lengthSquared() > 1e-6) forward.normalize();

        Vector3d target = forward.mul(axis(InputPayload.FORWARD, InputPayload.BACK) * speed);
        target.y = axis(InputPayload.UP, InputPayload.DOWN) * Math.max(4, speed * 0.4);

        double k = Math.min(1, 3 * dt);
        Vector3d dv = target.sub(handle.getLinearVelocity(new Vector3d())).mul(k);
        dv.y += 11 * dt; // Schwerkraft ausgleichen

        // Schiff gerade halten und mit A/D drehen
        Vector3d up = rot.transform(new Vector3d(0, 1, 0));
        Vector3d spin = up.cross(0, 1, 0, new Vector3d()).mul(2);
        spin.y += axis(InputPayload.LEFT, InputPayload.RIGHT) * 0.9;
        Vector3d dw = spin.sub(handle.getAngularVelocity(new Vector3d())).mul(Math.min(1, 6 * dt));

        handle.addLinearAndAngularVelocity(dv, dw);
    }
}

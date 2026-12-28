package at.mod.schiffsteuer;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ConsoleEntity extends BlockEntity implements BlockEntitySubLevelActor {
    static final Map<UUID, ConsoleEntity> PILOTS = new HashMap<>();
    private UUID pilot;
    private ServerPlayer pilotPlayer;
    private boolean holding; // Schwebemodus, bleibt auch nach dem Aussteigen an
    private int keys, throttle, packets;
    private long lastInput;
    private double speedNow, heightNow;

    public ConsoleEntity(BlockPos pos, BlockState state) {
        super(Mod_.CONSOLE_BE.get(), pos, state);
    }

    void toggle(ServerPlayer player) {
        if (player.getUUID().equals(pilot)) {
            stop();
            return;
        }
        stop();
        ConsoleEntity old = PILOTS.get(player.getUUID());
        if (old != null) old.stop();
        PILOTS.put(player.getUUID(), this);
        pilot = player.getUUID();
        pilotPlayer = player;
        holding = true;
        setChanged();
        lastInput = level.getGameTime();
        PacketDistributor.sendToPlayer(player, new StatePayload(true, 0, (int) heightNow));
    }

    void stop() {
        if (pilot != null) {
            PILOTS.remove(pilot, this);
            PacketDistributor.sendToPlayer(pilotPlayer, new StatePayload(false, 0, 0));
        }
        pilot = null;
        pilotPlayer = null;
        keys = 0;
        throttle = 0;
    }

    void release() {
        stop();
        holding = false;
        setChanged();
    }

    void input(int newKeys, int newThrottle) {
        keys = newKeys;
        throttle = Math.max(-25, Math.min(100, newThrottle));
        lastInput = level.getGameTime();
        if (++packets % 4 == 0) {
            PacketDistributor.sendToPlayer(pilotPlayer, new StatePayload(true, (int) Math.round(speedNow), (int) heightNow));
        }
    }

    private int axis(int plus, int minus) {
        return ((keys & plus) != 0 ? 1 : 0) - ((keys & minus) != 0 ? 1 : 0);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putBoolean("holding", holding);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        holding = tag.getBoolean("holding");
    }

    @Override
    public void sable$physicsTick(ServerSubLevel ship, RigidBodyHandle handle, double dt) {
        if (isRemoved()) {
            stop();
            return;
        }
        if (pilot != null && level.getGameTime() - lastInput > 40) stop();
        if (!holding) return;

        var rot = ship.logicalPose().orientation();
        Direction f = getBlockState().getValue(ConsoleBlock.FACING);
        Vector3d forward = rot.transform(new Vector3d(f.getStepX(), 0, f.getStepZ()));
        forward.y = 0;
        if (forward.lengthSquared() > 1e-6) forward.normalize();

        Vector3d velocity = handle.getLinearVelocity(new Vector3d());
        speedNow = velocity.length();
        heightNow = ship.logicalPose().position().y();

        Vector3d target = forward.mul(throttle * 0.4); // 100 % = 40 Bloecke pro Sekunde
        target.y = axis(InputPayload.UP, InputPayload.DOWN) * 8;

        Vector3d dv = target.sub(velocity).mul(Math.min(1, 3 * dt));
        dv.y += 11 * dt; // Schwerkraft ausgleichen

        // Schiff gerade halten und mit A/D drehen
        Vector3d up = rot.transform(new Vector3d(0, 1, 0));
        Vector3d spin = up.cross(0, 1, 0, new Vector3d()).mul(2);
        spin.y += axis(InputPayload.LEFT, InputPayload.RIGHT) * 0.9;
        Vector3d dw = spin.sub(handle.getAngularVelocity(new Vector3d())).mul(Math.min(1, 6 * dt));

        handle.addLinearAndAngularVelocity(dv, dw);
    }
}

package at.mod.schiffsteuer;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.api.physics.handle.RigidBodyHandle;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.levelgen.Heightmap;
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
    static final int FLY = 0, HOVER = 1;
    private boolean holding; // Schwebemodus, bleibt auch nach dem Aussteigen an
    private int keys, throttle, packets;
    private long lastInput;
    private double turn, lift;          // weich nachlaufende Lenkung
    private int countdown, travel, grace; // Hyperraum
    private int jumpX, jumpZ;
    private Vector3d destination;
    private ServerSubLevel lastShip;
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
        lastInput = level.getGameTime();
        PacketDistributor.sendToPlayer(player, new StatePayload(true, 0, (int) heightNow, mode(), 0));
    }

    void stop() {
        if (pilot != null) {
            PILOTS.remove(pilot, this);
            PacketDistributor.sendToPlayer(pilotPlayer, new StatePayload(false, 0, 0, FLY, 0));
        }
        pilot = null;
        pilotPlayer = null;
        keys = 0;
        throttle = 0;
        countdown = 0;
        travel = 0;
        destination = null;
    }

    void requestJump(int x, int z) {
        if (!(lastShip instanceof ServerSubLevel ship) || !HyperEntity.present(ship, level.getGameTime())) {
            pilotPlayer.displayClientMessage(Component.literal("Kein Hyperantrieb am Schiff!"), true);
            return;
        }
        if (countdown > 0 || travel > 0) return;
        jumpX = Math.max(-29_000_000, Math.min(29_000_000, x));
        jumpZ = Math.max(-29_000_000, Math.min(29_000_000, z));
        countdown = 60;
    }

    /** Spielt Countdown und Flugzeit ab und sucht am Ende einen freien Platz. */
    @Override
    public void sable$tick(ServerSubLevel ship) {
        lastShip = ship;
        if (grace > 0) grace--;
        if (pilot == null) return;
        if (countdown > 0) {
            if (--countdown == 0) {
                var pos = ship.logicalPose().position();
                double dist = Math.hypot(jumpX - pos.x(), jumpZ - pos.z());
                travel = (int) Math.min(400, 60 + dist / 25); // 3 s + 1 s je 500 Bloecke, max. 20 s
            }
        } else if (travel > 0 && --travel == 0) {
            destination = findFreeSpot(ship);
        }
    }

    private Vector3d findFreeSpot(ServerSubLevel ship) {
        var pos = ship.logicalPose().position();
        var box = ship.boundingBox();
        double dx = jumpX - pos.x(), dz = jumpZ - pos.z();
        int x0 = (int) Math.floor(box.minX() + dx) - 2, x1 = (int) Math.ceil(box.maxX() + dx) + 2;
        int z0 = (int) Math.floor(box.minZ() + dz) - 2, z1 = (int) Math.ceil(box.maxZ() + dz) + 2;
        x1 = Math.min(x1, x0 + 64);
        z1 = Math.min(z1, z0 + 64);
        int highest = level.getMinBuildHeight();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                level.getChunk(x >> 4, z >> 4); // Zielgebiet laden
                highest = Math.max(highest, level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z));
            }
        }
        double y = Math.max(pos.y(), highest + (pos.y() - box.minY()) + 5);
        return new Vector3d(jumpX, y, jumpZ);
    }

    private void arrive(ServerSubLevel ship, RigidBodyHandle handle) {
        var pos = ship.logicalPose().position();
        Vector3d delta = destination.sub(pos.x(), pos.y(), pos.z(), new Vector3d());
        Vector3d local = new Vector3d(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);
        Vector3d world = ship.logicalPose().transformPosition(new Vector3d(local));
        Vector3d p = new Vector3d(pilotPlayer.getX(), pilotPlayer.getY(), pilotPlayer.getZ());
        // Sitzende wandern von selbst mit, Stehende werden mitversetzt
        boolean standing = p.distance(world) < p.distance(local);
        handle.teleport(destination, ship.logicalPose().orientation());
        if (standing) pilotPlayer.teleportTo(p.x + delta.x, p.y + delta.y + 0.2, p.z + delta.z);
        destination = null;
        holding = true;
        grace = 100;
        lastInput = level.getGameTime() + 200;
        setChanged();
    }

    private int mode() {
        return holding ? HOVER : FLY;
    }

    /** H: Schwebemodus an oder aus. */
    void toggleHover() {
        holding = !holding;
        setChanged();
    }

    void input(int newKeys, int newThrottle) {
        keys = newKeys;
        throttle = Math.max(-25, Math.min(100, newThrottle));
        lastInput = level.getGameTime();
        if (++packets % 4 == 0) {
            PacketDistributor.sendToPlayer(pilotPlayer, new StatePayload(true, (int) Math.round(speedNow), (int) heightNow, mode(), countdown > 0 ? -countdown : travel));
        }
    }

    private int axis(int plus, int minus) {
        return ((keys & plus) != 0 ? 1 : 0) - ((keys & minus) != 0 ? 1 : 0);
    }

    private boolean tooFar(ServerSubLevel ship) {
        // Sitzende koennen in Schiffs-Koordinaten stehen, deshalb beide Abstaende pruefen
        Vector3d local = new Vector3d(worldPosition.getX() + 0.5, worldPosition.getY() + 0.5, worldPosition.getZ() + 0.5);
        Vector3d world = ship.logicalPose().transformPosition(new Vector3d(local));
        Vector3d p = new Vector3d(pilotPlayer.getX(), pilotPlayer.getY(), pilotPlayer.getZ());
        return Math.min(p.distance(local), p.distance(world)) > 6;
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
        // Zu weit weg vom Pult: Pilot fliegt raus, das Schiff bleibt stehen
        if (destination != null && pilot != null) {
            arrive(ship, handle);
            return;
        }
        boolean jumping = countdown > 0 || travel > 0;
        if (pilot != null && !jumping && grace == 0 && tooFar(ship)) {
            stop();
            holding = true;
            setChanged();
        }
        // Antrieb laeuft im Schwebemodus immer, sonst nur solange der Pilot lenkt
        boolean thrust = pilot != null && (throttle != 0 || (keys & (InputPayload.UP | InputPayload.DOWN)) != 0);
        if (!holding && !thrust && !jumping) return;

        var rot = ship.logicalPose().orientation();
        Direction f = getBlockState().getValue(ConsoleBlock.FACING);
        Vector3d forward = rot.transform(new Vector3d(f.getStepX(), 0, f.getStepZ()));
        forward.y = 0;
        if (forward.lengthSquared() > 1e-6) forward.normalize();

        Vector3d velocity = handle.getLinearVelocity(new Vector3d());
        speedNow = velocity.length();
        heightNow = ship.logicalPose().position().y();

        turn += ((jumping ? 0 : axis(InputPayload.LEFT, InputPayload.RIGHT)) - turn) * Math.min(1, 4 * dt);
        lift += ((jumping ? 0 : axis(InputPayload.UP, InputPayload.DOWN)) - lift) * Math.min(1, 5 * dt);

        Vector3d target = forward.mul(jumping ? 0 : throttle * 0.4); // 100 % = 40 Bloecke pro Sekunde
        target.y = lift * 8;

        // Bremsen greift deutlich staerker als Beschleunigen
        double braking = Math.hypot(target.x, target.z) < Math.hypot(velocity.x, velocity.z) ? 9 : 3;
        Vector3d dv = target.sub(velocity).mul(Math.min(1, braking * dt), Math.min(1, 6 * dt), Math.min(1, braking * dt));
        dv.y += 11 * dt; // Schwerkraft ausgleichen

        // Schiff gerade halten und mit A/D drehen
        Vector3d up = rot.transform(new Vector3d(0, 1, 0));
        // Kurvenlage und Nase hoch/runter, damit man das Fliegen sieht
        Vector3d heading = rot.transform(new Vector3d(f.getStepX(), 0, f.getStepZ()));
        heading.y = 0;
        heading.normalize();
        Vector3d right = heading.cross(0, 1, 0, new Vector3d());
        double roll = turn * (0.1 + 0.15 * Math.abs(throttle) / 100.0);
        double pitch = lift * 0.15;
        Vector3d wanted = new Vector3d(0, 1, 0)
                .sub(right.mul(roll))
                .sub(heading.mul(pitch))
                .normalize();
        Vector3d spin = up.cross(wanted, new Vector3d()).mul(2);
        spin.y += turn * 0.9;
        Vector3d dw = spin.sub(handle.getAngularVelocity(new Vector3d())).mul(Math.min(1, 6 * dt));

        handle.addLinearAndAngularVelocity(dv, dw);
    }
}

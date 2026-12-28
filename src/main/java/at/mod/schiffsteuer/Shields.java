package at.mod.schiffsteuer;

import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import org.joml.Vector3d;

/** Schild: faengt Explosionsschaden an Bloecken ab, solange Treibstoff da ist. */
@EventBusSubscriber(modid = Mod_.ID)
public class Shields {
    @SubscribeEvent
    static void detonate(ExplosionEvent.Detonate event) {
        ShipModule.ACTIVE.forEach((m, ship) -> {
            if (m.isRemoved() || m.getLevel() != event.getLevel() || !m.getBlockState().is(Mod_.SHIELD.get())) return;
            if (ShipModule.fuel(ship) < 50) return;
            Vec3 local = Vec3.atCenterOf(m.getBlockPos());
            Vector3d w = ship.logicalPose().transformPosition(new Vector3d(local.x, local.y, local.z));
            Vec3 world = new Vec3(w.x, w.y, w.z);
            boolean hit = event.getAffectedBlocks().removeIf(p -> {
                Vec3 c = Vec3.atCenterOf(p);
                return c.distanceTo(local) < 24 || c.distanceTo(world) < 24;
            });
            if (hit) ShipModule.burn(ship, 100);
        });
    }
}

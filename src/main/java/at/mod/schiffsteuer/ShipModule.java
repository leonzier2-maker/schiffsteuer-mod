package at.mod.schiffsteuer;

import dev.ryanhcode.sable.api.block.BlockEntitySubLevelActor;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public class ShipModule extends BlockEntity implements BlockEntitySubLevelActor {
    /** Alle Module, die gerade auf einem Schiff sind. */
    static final Map<ShipModule, ServerSubLevel> ACTIVE = new WeakHashMap<>();
    private long seen;

    final FluidTank tank = new FluidTank(8000, f -> f.is(FluidTags.LAVA)) {
        @Override
        protected void onContentsChanged() {
            setChanged();
        }
    };
    ListTag waypoints = new ListTag();
    private int selected;

    public ShipModule(BlockPos pos, BlockState state) {
        super(Mod_.MODULE_BE.get(), pos, state);
    }

    @Override
    public void sable$tick(ServerSubLevel ship) {
        seen = level.getGameTime();
        ACTIVE.put(this, ship);
    }

    static List<ShipModule> find(ServerSubLevel ship, Block block) {
        List<ShipModule> out = new ArrayList<>();
        ACTIVE.forEach((m, s) -> {
            if (s == ship && !m.isRemoved() && m.getBlockState().is(block)
                    && m.level.getGameTime() - m.seen <= 5) out.add(m);
        });
        return out;
    }

    static int fuel(ServerSubLevel ship) {
        return find(ship, Mod_.TANK.get()).stream().mapToInt(m -> m.tank.getFluidAmount()).sum();
    }

    static void burn(ServerSubLevel ship, int amount) {
        for (ShipModule m : find(ship, Mod_.TANK.get())) {
            amount -= m.tank.drain(amount, IFluidHandler.FluidAction.EXECUTE).getAmount();
            if (amount <= 0) return;
        }
    }

    void saveWaypoint(Player player, String name) {
        CompoundTag w = new CompoundTag();
        w.putString("name", name);
        w.putInt("x", player.getBlockX());
        w.putInt("z", player.getBlockZ());
        if (waypoints.size() >= 8) waypoints.remove(0);
        waypoints.add(w);
        selected = waypoints.size() - 1;
        setChanged();
        show(player, "Gespeichert");
    }

    void nextWaypoint(Player player) {
        if (waypoints.isEmpty()) {
            player.displayClientMessage(Component.literal("Keine Wegpunkte. Rechtsklick mit umbenanntem Item speichert deinen Standort."), false);
            return;
        }
        if (player.isShiftKeyDown()) {
            waypoints.remove(selected);
            selected = 0;
            setChanged();
            if (waypoints.isEmpty()) return;
        } else {
            selected = (selected + 1) % waypoints.size();
            setChanged();
        }
        show(player, "Ziel gewaehlt");
    }

    private void show(Player player, String what) {
        CompoundTag w = selectedWaypoint();
        player.displayClientMessage(Component.literal(what + ": " + w.getString("name")
                + " (X " + w.getInt("x") + ", Z " + w.getInt("z") + ")"), true);
    }

    CompoundTag selectedWaypoint() {
        return waypoints.isEmpty() ? null : waypoints.getCompound(Math.min(selected, waypoints.size() - 1));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tank.writeToNBT(provider, tag);
        tag.put("waypoints", waypoints.copy());
        tag.putInt("selected", selected);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        tank.readFromNBT(provider, tag);
        waypoints = tag.getList("waypoints", Tag.TAG_COMPOUND);
        selected = tag.getInt("selected");
    }
}

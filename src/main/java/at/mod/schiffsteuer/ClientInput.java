package at.mod.schiffsteuer;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = Mod_.ID, value = Dist.CLIENT)
public class ClientInput {
    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        // Gesteuert wird nur im Sitzen (z. B. auf einem Create-Sitz)
        if (mc.player == null || !mc.player.isPassenger()) return;
        int k = 0;
        if (mc.screen == null) {
            long w = mc.getWindow().getWindow();
            if (mc.options.keyUp.isDown()) k |= InputPayload.FORWARD;
            if (mc.options.keyDown.isDown()) k |= InputPayload.BACK;
            if (mc.options.keyLeft.isDown()) k |= InputPayload.LEFT;
            if (mc.options.keyRight.isDown()) k |= InputPayload.RIGHT;
            if (mc.options.keyJump.isDown()) k |= InputPayload.UP;
            if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_V)) k |= InputPayload.DOWN;
            if (InputConstants.isKeyDown(w, GLFW.GLFW_KEY_R)) k |= InputPayload.BOOST;
        }
        PacketDistributor.sendToServer(new InputPayload(k));
    }
}

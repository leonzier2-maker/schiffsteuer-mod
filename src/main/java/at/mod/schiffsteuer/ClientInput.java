package at.mod.schiffsteuer;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderGuiEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = Mod_.ID, value = Dist.CLIENT)
public class ClientInput {
    private static int throttle;
    private static boolean hWasDown, jWasDown;
    private static int brakeHold;

    private static boolean flying() {
        return StatePayload.current.active() && Minecraft.getInstance().player != null;
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) StatePayload.current = new StatePayload(false, 0, 0, 0, 0);
        if (!flying()) {
            throttle = 0;
            return;
        }
        int k = 0;
        if (mc.screen == null) {
            long w = mc.getWindow().getWindow();
            if (mc.options.keyUp.isDown()) throttle = Math.min(100, throttle + 2);
            // Bremsen bis 0, rueckwaerts erst nach 2 Sekunden Halten bei 0
            if (mc.options.keyDown.isDown()) {
                if (throttle > 0) throttle = Math.max(0, throttle - 6);
                else if (throttle < 0 || ++brakeHold > 40) throttle = Math.max(-25, throttle - 1);
            } else {
                brakeHold = 0;
            }
            boolean j = InputConstants.isKeyDown(w, GLFW.GLFW_KEY_J);
            if (j && !jWasDown && StatePayload.current.jump() == 0) {
                throttle = 0;
                mc.setScreen(new JumpScreen());
            }
            jWasDown = j;
            if (mc.options.keyLeft.isDown()) k |= InputPayload.LEFT;
            if (mc.options.keyRight.isDown()) k |= InputPayload.RIGHT;
            if (mc.options.keyJump.isDown()) k |= InputPayload.UP;
            if (mc.options.keyShift.isDown()) k |= InputPayload.DOWN;
            boolean h = InputConstants.isKeyDown(w, GLFW.GLFW_KEY_H);
            if (h && !hWasDown) {
                k |= InputPayload.HOVER;
            }
            hWasDown = h;
            // F = aussteigen (Offhand-Tausch wird dabei unterdrueckt)
            boolean f = InputConstants.isKeyDown(w, GLFW.GLFW_KEY_F);
            while (mc.options.keySwapOffhand.consumeClick()) { }
            if (f) {
                StatePayload.current = new StatePayload(false, 0, 0, 0, 0);
                PacketDistributor.sendToServer(new InputPayload(InputPayload.EXIT, 0));
                return;
            }
        }
        PacketDistributor.sendToServer(new InputPayload(k, throttle));
    }

    @SubscribeEvent
    static void lockPlayer(MovementInputUpdateEvent event) {
        if (!flying()) return;
        var in = event.getInput();
        in.forwardImpulse = 0;
        in.leftImpulse = 0;
        in.up = in.down = in.left = in.right = false;
        in.jumping = false;
        in.shiftKeyDown = false;
    }

    @SubscribeEvent
    static void scroll(InputEvent.MouseScrollingEvent event) {
        if (!flying() || Minecraft.getInstance().screen != null) return;
        throttle = Math.max(-25, Math.min(100, throttle + (int) Math.signum(event.getScrollDeltaY()) * 5));
        event.setCanceled(true);
    }

    @SubscribeEvent
    static void hud(RenderGuiEvent.Post event) {
        if (!flying()) return;
        var font = Minecraft.getInstance().font;
        GuiGraphics g = event.getGuiGraphics();
        StatePayload s = StatePayload.current;
        if (s.jump() > 0) {
            throttle = 0;
            Tunnel.draw(g);
            g.drawCenteredString(font, "HYPERRAUM  -  noch " + (s.jump() + 19) / 20 + " s",
                    g.guiWidth() / 2, g.guiHeight() - 40, 0xFFFFFFFF);
            return;
        }
        if (s.jump() < 0) {
            throttle = 0;
            g.drawCenteredString(font, "SPRUNG IN " + (-s.jump() + 19) / 20, g.guiWidth() / 2, g.guiHeight() / 3, 0xFF5FF0DD);
        }
        int x = g.guiWidth() / 2 - 100, y = g.guiHeight() - 110;
        g.fill(x, y, x + 200, y + 56, 0xB0101820);
        g.drawString(font, "SCHUB " + throttle + " %", x + 8, y + 6, 0xFFFFFFFF);
        g.drawString(font, s.speed() + " Blöcke/s", x + 120, y + 6, 0xFFFFFFFF);
        g.fill(x + 8, y + 19, x + 192, y + 27, 0xFF3A4450);
        g.fill(x + 8, y + 19, x + 8 + Math.abs(throttle) * 184 / 100, y + 27, throttle < 0 ? 0xFFE08A3C : 0xFF27C4A8);
        g.drawString(font, s.mode() == 1 ? "H Schweben: AN" : "H Schweben: AUS", x + 8, y + 32, 0xFFB79CFF);
        g.drawString(font, "Höhe " + s.height(), x + 120, y + 32, 0xFFFFFFFF);
        g.drawString(font, "F: aussteigen   J: Hyperraum", x + 8, y + 44, 0xFF9AA5B1);
    }
}

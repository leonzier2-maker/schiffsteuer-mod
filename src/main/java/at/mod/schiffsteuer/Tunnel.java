package at.mod.schiffsteuer;

import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/** Der animierte Lichttunnel. */
final class Tunnel {
    static void draw(GuiGraphics g) {
        int w = g.guiWidth(), h = g.guiHeight();
        float max = (float) Math.hypot(w, h) / 2;
        float time = (Util.getMillis() % 1_000_000) / 1000f;
        g.fill(0, 0, w, h, 0xF0050A1E);
        var pose = g.pose();
        for (int i = 0; i < 220; i++) {
            float angle = (i * 2.39996f) + time * 0.15f;
            float p = (time * (0.6f + (i % 7) * 0.08f) + i * 0.137f) % 1f;
            int r = (int) (12 + p * p * max);
            int len = (int) (4 + p * p * 130);
            int color = i % 5 == 0 ? 0xFFFFFFFF : i % 2 == 0 ? 0xFF9FD0FF : 0xFF3A6FF0;
            pose.pushPose();
            pose.translate(w / 2f, h / 2f, 0);
            pose.mulPose(Axis.ZP.rotation(angle));
            g.fill(r, 0, r + len, p > 0.6f ? 3 : 1, color);
            pose.popPose();
        }
        // Leuchtender Kern
        for (int i = 0; i < 6; i++) {
            pose.pushPose();
            pose.translate(w / 2f, h / 2f, 0);
            pose.mulPose(Axis.ZP.rotation(time * 2 + i * 0.26f));
            g.fill(-14, -14, 14, 14, 0x40CFE8FF);
            pose.popPose();
        }
    }
}

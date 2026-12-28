package at.mod.schiffsteuer;

import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;

/** Wirbelnder Lichttunnel und Blitz beim Ein- und Austritt. */
final class Tunnel {
    static void draw(GuiGraphics g) {
        int w = g.guiWidth(), h = g.guiHeight();
        float max = (float) Math.hypot(w, h) / 2 + 40;
        float time = (Util.getMillis() % 1_000_000) / 1000f;
        g.fillGradient(0, 0, w, h, 0xFF030A28, 0xFF081650);
        var pose = g.pose();
        pose.pushPose();
        pose.translate(w / 2f, h / 2f, 0);
        // Drei Schichten: breiter blauer Nebel, helle Schlieren, feine weisse Faeden
        layer(g, time, max, 34, 0x2B5FD9, 0.22f, 0.55f);
        layer(g, time, max, 46, 0x7FC4FF, 0.09f, 0.90f);
        layer(g, time, max, 30, 0xFFFFFF, 0.02f, 1.40f);
        // Leuchtender Kern
        for (int ring = 5; ring >= 1; ring--) {
            int r = ring * 9;
            for (int i = 0; i < 6; i++) {
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotation(i * 0.2618f + time));
                g.fill(-r, -r, r, r, 0x10CFE8FF);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private static void layer(GuiGraphics g, float time, float max, int strands, int rgb, float width, float speed) {
        var pose = g.pose();
        int parts = 16;
        for (int i = 0; i < strands; i++) {
            float base = i * 2.39996f + time * 0.35f;
            for (int k = 0; k < parts; k++) {
                float a = k / (float) parts, b = (k + 1) / (float) parts;
                float r0 = 10 + a * a * max, r1 = 10 + b * b * max;
                // Helligkeit wandert von innen nach aussen
                float wave = 0.5f + 0.5f * (float) Math.sin(a * 11 - time * speed * 9 + i * 1.7f);
                int alpha = (int) (230 * wave * wave * Math.min(1, a * 3));
                if (alpha < 8) continue;
                int half = Math.max(1, (int) (r0 * width * 0.25f));
                pose.pushPose();
                pose.mulPose(Axis.ZP.rotation(base + a * 1.3f)); // Verdrehung = Wirbel
                g.fill((int) r0, -half, (int) r1 + 1, half, (alpha << 24) | rgb);
                pose.popPose();
            }
        }
    }

    static void flash(GuiGraphics g, long since) {
        long age = Util.getMillis() - since;
        if (age < 700) {
            int alpha = (int) (255 * (1 - age / 700f));
            if (alpha > 4) g.fill(0, 0, g.guiWidth(), g.guiHeight(), (alpha << 24) | 0xEAF6FF);
        }
    }
}

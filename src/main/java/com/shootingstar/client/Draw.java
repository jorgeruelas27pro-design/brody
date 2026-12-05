package com.shootingstar.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;

/**
 * Small batched shape renderer for GUI screens (rects, circles, rounded rects, lines).
 * Usage: begin(g) ... shapes ... end(). Shapes use the pose active at begin().
 */
public final class Draw {
    private static BufferBuilder bb;
    private static Matrix4f m;
    private static int count;

    private Draw() {}

    public static void begin(GuiGraphics g) {
        g.flush();
        m = new Matrix4f(g.pose().last().pose());
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        bb = Tesselator.getInstance().getBuilder();
        bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        count = 0;
    }

    public static void end() {
        if (count == 0) quad(0, 0, 0, 0, 0, 0, 0, 0, 0); // never upload an empty buffer
        Tesselator.getInstance().end();
        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
    }

    private static void v(float x, float y, int c) {
        bb.vertex(m, x, y, 0f).color((c >> 16) & 255, (c >> 8) & 255, c & 255, (c >>> 24) & 255).endVertex();
    }

    public static void quad(float x1, float y1, float x2, float y2, float x3, float y3, float x4, float y4, int c) {
        v(x1, y1, c); v(x2, y2, c); v(x3, y3, c); v(x4, y4, c);
        count++;
    }

    public static void rect(float x0, float y0, float x1, float y1, int c) {
        quad(x0, y0, x0, y1, x1, y1, x1, y0, c);
    }

    public static void gradientV(float x0, float y0, float x1, float y1, int top, int bottom) {
        v(x0, y0, top); v(x0, y1, bottom); v(x1, y1, bottom); v(x1, y0, top);
        count++;
    }

    /** Filled circle; edge colour lets you fake soft shadows / glows. */
    public static void circle(float cx, float cy, float r, int center, int edge) {
        int seg = Math.max(16, (int) (r * 2.5f));
        seg = Math.min(seg, 96);
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            float x0 = cx + (float) Math.cos(a0) * r, y0 = cy + (float) Math.sin(a0) * r;
            float x1 = cx + (float) Math.cos(a1) * r, y1 = cy + (float) Math.sin(a1) * r;
            v(cx, cy, center); v(cx, cy, center); v(x1, y1, edge); v(x0, y0, edge);
            count++;
        }
    }

    public static void circle(float cx, float cy, float r, int c) {
        circle(cx, cy, r, c, c);
    }

    public static void ring(float cx, float cy, float r0, float r1, int c) {
        int seg = Math.min(96, Math.max(16, (int) (r1 * 2.5f)));
        for (int i = 0; i < seg; i++) {
            double a0 = Math.PI * 2 * i / seg, a1 = Math.PI * 2 * (i + 1) / seg;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            v(cx + c0 * r0, cy + s0 * r0, c); v(cx + c0 * r1, cy + s0 * r1, c);
            v(cx + c1 * r1, cy + s1 * r1, c); v(cx + c1 * r0, cy + s1 * r0, c);
            count++;
        }
    }

    public static void roundRect(float x0, float y0, float x1, float y1, float rad, int c) {
        rad = Math.min(rad, Math.min((x1 - x0) / 2f, (y1 - y0) / 2f));
        rect(x0 + rad, y0, x1 - rad, y1, c);
        rect(x0, y0 + rad, x0 + rad, y1 - rad, c);
        rect(x1 - rad, y0 + rad, x1, y1 - rad, c);
        corner(x0 + rad, y0 + rad, rad, Math.PI, c);
        corner(x1 - rad, y0 + rad, rad, Math.PI * 1.5, c);
        corner(x1 - rad, y1 - rad, rad, 0, c);
        corner(x0 + rad, y1 - rad, rad, Math.PI * 0.5, c);
    }

    private static void corner(float cx, float cy, float r, double start, int c) {
        int seg = 6;
        for (int i = 0; i < seg; i++) {
            double a0 = start + Math.PI / 2 * i / seg, a1 = start + Math.PI / 2 * (i + 1) / seg;
            v(cx, cy, c); v(cx, cy, c);
            v(cx + (float) Math.cos(a1) * r, cy + (float) Math.sin(a1) * r, c);
            v(cx + (float) Math.cos(a0) * r, cy + (float) Math.sin(a0) * r, c);
            count++;
        }
    }

    /** Soft drop shadow made of a few stacked translucent rounded rects. */
    public static void shadow(float x0, float y0, float x1, float y1, float rad, float dy) {
        for (int i = 4; i >= 1; i--) {
            float g = i * 1.1f;
            roundRect(x0 - g + 0.5f, y0 - g + dy, x1 + g - 0.5f, y1 + g + dy, rad + g, (0x09) << 24);
        }
    }

    public static void line(float x0, float y0, float x1, float y1, float w0, float w1, int c0, int c1) {
        float dx = x1 - x0, dy = y1 - y0;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len < 1e-4f) return;
        float nx = -dy / len, ny = dx / len;
        v(x0 + nx * w0 / 2, y0 + ny * w0 / 2, c0);
        v(x0 - nx * w0 / 2, y0 - ny * w0 / 2, c0);
        v(x1 - nx * w1 / 2, y1 - ny * w1 / 2, c1);
        v(x1 + nx * w1 / 2, y1 + ny * w1 / 2, c1);
        count++;
    }

    public static int alpha(int argb, float a) {
        int al = (int) (((argb >>> 24) & 255) * Math.max(0f, Math.min(1f, a)));
        return (al << 24) | (argb & 0xFFFFFF);
    }
}

package com.shootingstar.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.shootingstar.ShootingStarMod;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/**
 * "THE SHOOTING STAR" interface opened with H while holding the Stellar Remote.
 * Everything is laid out on a virtual 320x220 canvas that is scaled to fit the window.
 */
public class StellarRemoteScreen extends Screen {
    // Decorative toggle; remembered while the game is open.
    public static boolean cutscenesEnabled = false;

    private static final float VW = 320f, VH = 220f;

    // Card (virtual coords)
    private static final float CX0 = 104, CY0 = 60, CX1 = 196, CY1 = 172;
    // Cutscenes toggle
    private static final float TX0 = 104, TY0 = 178, TX1 = 196, TY1 = 192;
    // Round remote badge to the right of the card
    private static final float BX = 216, BY = 117;

    private static final String[] DESCRIPTION = {
            "A random TV remote you found",
            "lying around. It probably does",
            "nothing... right?"
    };

    private ItemStack remote = ItemStack.EMPTY;
    private int ticks;
    private float scale = 1f, ox, oy;
    private float hoverAnim, toggleAnim, toggleHoverAnim;

    public StellarRemoteScreen() {
        super(Component.translatable("screen.shootingstar.remote"));
        toggleAnim = cutscenesEnabled ? 1f : 0f;
    }

    @Override
    protected void init() {
        remote = new ItemStack(ShootingStarMod.STELLAR_REMOTE.get());
        layout();
        if (minecraft != null) {
            GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_HIDDEN);
        }
    }

    @Override
    public void removed() {
        if (minecraft != null) {
            GLFW.glfwSetInputMode(minecraft.getWindow().getWindow(), GLFW.GLFW_CURSOR, GLFW.GLFW_CURSOR_NORMAL);
        }
        super.removed();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void tick() {
        ticks++;
    }

    private void layout() {
        scale = Math.min(width / VW, height / (VH + 4f));
        ox = (width - VW * scale) / 2f;
        oy = (height - VH * scale) / 2f;
    }

    private float toVX(double mx) { return (float) ((mx - ox) / scale); }
    private float toVY(double my) { return (float) ((my - oy) / scale); }

    private static boolean inside(float x, float y, float x0, float y0, float x1, float y1) {
        return x >= x0 && x <= x1 && y >= y0 && y <= y1;
    }

    private static float ease(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }

    // ------------------------------------------------------------------ render

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        layout();
        float t = ticks + partialTick;
        float open = ease(t / 6f);
        float vx = toVX(mouseX), vy = toVY(mouseY);

        hoverAnim += ((inside(vx, vy, CX0, CY0, CX1, CY1) ? 1f : 0f) - hoverAnim) * 0.25f;
        toggleHoverAnim += ((inside(vx, vy, TX0, TY0, TX1, TY1) ? 1f : 0f) - toggleHoverAnim) * 0.25f;
        toggleAnim += ((cutscenesEnabled ? 1f : 0f) - toggleAnim) * 0.3f;

        // White backdrop
        Draw.begin(g);
        Draw.gradientV(0, 0, width, height, Draw.alpha(0xFFFAFAFB, open), Draw.alpha(0xFFEDEDF0, open));
        Draw.end();

        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(ox, oy, 0);
        ps.scale(scale, scale, 1f);
        // small zoom-in when opening
        float z = 0.94f + 0.06f * open;
        ps.translate(VW / 2f, VH / 2f, 0);
        ps.scale(z, z, 1f);
        ps.translate(-VW / 2f, -VH / 2f, 0);

        drawTitle(g, open);
        drawCard(g, open);
        drawBadge(g, t);
        drawToggle(g, open);
        text(g, "Aim with the crosshair · Click to choose · H or Esc to leave",
                VW / 2f, 207, 0.6f, 0x6A6A6A, open, true);

        ps.popPose();

        drawCrosshair(g, mouseX, mouseY, t);
    }

    private void drawTitle(GuiGraphics g, float open) {
        PoseStack ps = g.pose();
        String title = "THE SHOOTING STAR";
        float step = 11f, spaceStep = 17f;
        float[] pos = new float[title.length()];
        float acc = 0;
        for (int i = 0; i < title.length(); i++) {
            pos[i] = acc;
            acc += title.charAt(i) == ' ' ? spaceStep : step;
        }
        float total = acc - step;
        float radius = 380f, cx = VW / 2f, baseY = 22f;
        float cy = baseY - radius; // centre above -> letters dip in the middle ("smile")
        int color = alphaColor(0x4A4A4A, open);
        for (int i = 0; i < title.length(); i++) {
            char ch = title.charAt(i);
            if (ch == ' ') continue;
            float th = (pos[i] - total / 2f) / radius;
            float px = cx + radius * (float) Math.sin(th);
            float py = cy + radius * (float) Math.cos(th);
            String s = String.valueOf(ch);
            ps.pushPose();
            ps.translate(px, py, 0);
            ps.mulPose(Axis.ZP.rotation(-th));
            ps.scale(1.35f, 1.35f, 1f);
            g.drawString(font, s, -font.width(s) / 2, -4, color, false);
            ps.popPose();
        }

        // curved hairline under the title, thick in the middle, fading at the ends
        Draw.begin(g);
        float r2 = 600f, lineY = 37f, lcy = lineY - r2;
        int segs = 48;
        float maxA = 0.2f;
        for (int i = 0; i < segs; i++) {
            float u0 = -1f + 2f * i / segs, u1 = -1f + 2f * (i + 1) / segs;
            float a0 = u0 * maxA, a1 = u1 * maxA;
            float x0 = cx + r2 * (float) Math.sin(a0), y0 = lcy + r2 * (float) Math.cos(a0);
            float x1 = cx + r2 * (float) Math.sin(a1), y1 = lcy + r2 * (float) Math.cos(a1);
            float w0 = 0.25f + 1.0f * (1f - Math.abs(u0)), w1 = 0.25f + 1.0f * (1f - Math.abs(u1));
            int c0 = Draw.alpha(0xFF9A9A9A, open * (1f - Math.abs(u0) * 0.6f));
            int c1 = Draw.alpha(0xFF9A9A9A, open * (1f - Math.abs(u1) * 0.6f));
            Draw.line(x0, y0, x1, y1, w0, w1, c0, c1);
        }
        Draw.end();
    }

    private void drawCard(GuiGraphics g, float open) {
        PoseStack ps = g.pose();
        float cx = (CX0 + CX1) / 2f, cyMid = (CY0 + CY1) / 2f;
        ps.pushPose();
        ps.translate(cx, cyMid, 0);
        ps.mulPose(Axis.ZP.rotationDegrees(-1.2f));
        ps.translate(-cx, -cyMid - 1.5f * hoverAnim, 0);

        float x0 = CX0, y0 = CY0, x1 = CX1, y1 = CY1;
        Draw.begin(g);
        Draw.shadow(x0, y0, x1, y1, 3f, 2f + 1.5f * hoverAnim);
        Draw.roundRect(x0, y0, x1, y1, 3f, Draw.alpha(0xFFE2E2E5, open));
        Draw.roundRect(x0 + 0.5f, y0 + 0.5f, x1 - 0.5f, y1 - 0.5f, 2.6f, Draw.alpha(0xFFFFFFFF, open));
        Draw.rect(x0 + 1.2f, y0 + 0.5f, x1 - 1.2f, y0 + 2f, Draw.alpha(0xFFE8424F, open)); // red top strip
        Draw.rect(x0 + 13, y0 + 26f, x1 - 13, y0 + 26.5f, Draw.alpha(0xFFD3D3D7, open)); // separator
        // icon bubble
        float icy = y0 + 44f;
        Draw.circle(cx, icy + 1.2f, 15f, 0x26000000, 0x00000000);
        Draw.circle(cx, icy, 13.2f, Draw.alpha(0xFFE0E0E3, open));
        Draw.circle(cx, icy, 12.6f, Draw.alpha(0xFFFFFFFF, open), Draw.alpha(0xFFF1F1F3, open));
        // "Carried" pill
        float by = y0 + 84f;
        Draw.roundRect(cx - 13.5f, by - 0.5f, cx + 13.5f, by + 7.5f, 4f, Draw.alpha(0xFFA9DBBB, open));
        Draw.roundRect(cx - 13f, by, cx + 13f, by + 7f, 3.5f, Draw.alpha(0xFFE7F6EC, open));
        Draw.end();

        spaced(g, "STELLAR", cx, y0 + 8f, 0.8f, 1.8f, 0x3A3A3A, open);
        spaced(g, "REMOTE", cx, y0 + 16f, 0.8f, 1.8f, 0x3A3A3A, open);

        float is = 1.45f;
        ps.pushPose();
        ps.translate(cx - 8f * is, icy - 8f * is, 0);
        ps.scale(is, is, 1f);
        g.renderItem(remote, 0, 0);
        ps.popPose();

        for (int i = 0; i < DESCRIPTION.length; i++) {
            text(g, DESCRIPTION[i], cx, y0 + 62f + i * 5.2f, 0.52f, 0x4E4E4E, open, true);
        }
        text(g, "Carried", cx, by + 1.8f, 0.5f, 0x3E8E5E, open, true);
        text(g, "4 skills", cx, y0 + 96f, 0.5f, 0x707070, open, true);

        ps.popPose();
    }

    private void drawBadge(GuiGraphics g, float t) {
        float pulse = 0.5f + 0.5f * (float) Math.sin(t * 0.15f);
        Draw.begin(g);
        Draw.circle(BX, BY + 1.2f, 11.5f, 0x30000000, 0x00000000);
        Draw.circle(BX, BY, 8.6f, 0xFFFFFFFF);
        Draw.ring(BX, BY, 8.6f, 9.0f, 0xFFE4E4E6);
        Draw.circle(BX, BY, 7f, 0xFFF8C651, 0xFFE59A2B);
        Draw.ring(BX, BY, 9.4f + pulse * 1.6f, 9.8f + pulse * 1.6f, Draw.alpha(0xFFF0B040, 0.55f * (1f - pulse)));
        Draw.end();

        PoseStack ps = g.pose();
        float is = 0.72f;
        ps.pushPose();
        ps.translate(BX - 8f * is, BY - 8f * is, 0);
        ps.scale(is, is, 1f);
        g.renderItem(remote, 0, 0);
        ps.popPose();
    }

    private void drawToggle(GuiGraphics g, float open) {
        PoseStack ps = g.pose();
        float cx = (TX0 + TX1) / 2f, cy = (TY0 + TY1) / 2f;
        ps.pushPose();
        ps.translate(cx, cy, 0);
        ps.mulPose(Axis.ZP.rotationDegrees(-1.2f));
        ps.translate(-cx, -cy - 0.8f * toggleHoverAnim, 0);

        float px1 = TX1 - 6f, px0 = px1 - 14f, pr = 3.2f;
        int track = lerpColor(0xFFDCDCDF, 0xFF5CC27A, toggleAnim);
        float knobX = px0 + pr + (px1 - px0 - 2 * pr) * toggleAnim;

        Draw.begin(g);
        Draw.shadow(TX0, TY0, TX1, TY1, 2.5f, 1.5f);
        Draw.roundRect(TX0, TY0, TX1, TY1, 2.5f, Draw.alpha(0xFFE2E2E5, open));
        Draw.roundRect(TX0 + 0.5f, TY0 + 0.5f, TX1 - 0.5f, TY1 - 0.5f, 2.1f, Draw.alpha(0xFFFFFFFF, open));
        Draw.roundRect(px0 - 0.4f, cy - pr - 0.4f, px1 + 0.4f, cy + pr + 0.4f, pr + 0.4f, Draw.alpha(0xFFC8C8CC, open));
        Draw.roundRect(px0, cy - pr, px1, cy + pr, pr, Draw.alpha(track, open));
        Draw.circle(knobX, cy + 0.4f, 2.9f, 0x33000000, 0x00000000);
        Draw.circle(knobX, cy, 2.6f, Draw.alpha(0xFFFFFFFF, open));
        Draw.end();

        text(g, "Cutscenes", TX0 + 6f, cy - 2.4f, 0.6f, 0x444444, open, false);
        text(g, cutscenesEnabled ? "On" : "Off", px0 - 9f, cy - 2.2f, 0.55f, 0x6A6A6A, open, false);
        ps.popPose();
    }

    private void drawCrosshair(GuiGraphics g, int mx, int my, float t) {
        int c = 0xDD3A3A3A;
        Draw.begin(g);
        Draw.ring(mx, my, 5.2f, 6.2f, c);
        Draw.circle(mx, my, 1.1f, c);
        Draw.rect(mx - 10f, my - 0.5f, mx - 7f, my + 0.5f, c);
        Draw.rect(mx + 7f, my - 0.5f, mx + 10f, my + 0.5f, c);
        Draw.rect(mx - 0.5f, my - 10f, mx + 0.5f, my - 7f, c);
        Draw.end();
    }

    // ------------------------------------------------------------------ text helpers

    private static int alphaColor(int rgb, float a) {
        int al = Math.max(5, Math.min(255, (int) (255 * a)));
        return (al << 24) | (rgb & 0xFFFFFF);
    }

    private static int lerpColor(int a, int b, float k) {
        int r = (int) (((a >> 16) & 255) + (((b >> 16) & 255) - ((a >> 16) & 255)) * k);
        int gg = (int) (((a >> 8) & 255) + (((b >> 8) & 255) - ((a >> 8) & 255)) * k);
        int bl = (int) ((a & 255) + ((b & 255) - (a & 255)) * k);
        return 0xFF000000 | (r << 16) | (gg << 8) | bl;
    }

    private void text(GuiGraphics g, String s, float x, float y, float sc, int rgb, float a, boolean center) {
        PoseStack ps = g.pose();
        ps.pushPose();
        ps.translate(x, y, 0);
        ps.scale(sc, sc, 1f);
        int w = center ? font.width(s) / 2 : 0;
        g.drawString(font, s, -w, 0, alphaColor(rgb, a), false);
        ps.popPose();
    }

    /** Letter-spaced, centred text (for "S T E L L A R"). */
    private void spaced(GuiGraphics g, String s, float cx, float y, float sc, float spacing, int rgb, float a) {
        float total = 0;
        for (int i = 0; i < s.length(); i++) {
            total += font.width(String.valueOf(s.charAt(i))) * sc + (i < s.length() - 1 ? spacing : 0);
        }
        float x = cx - total / 2f;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            text(g, ch, x, y, sc, rgb, a, false);
            x += font.width(ch) * sc + spacing;
        }
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        float vx = toVX(mouseX), vy = toVY(mouseY);
        if (button == 0 && inside(vx, vy, TX0, TY0, TX1, TY1)) {
            cutscenesEnabled = !cutscenesEnabled;
            if (minecraft != null) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientSetup.OPEN_REMOTE.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
}

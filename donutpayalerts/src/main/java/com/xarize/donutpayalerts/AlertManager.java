package com.xarize.donutpayalerts;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.random.Random;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public final class AlertManager {
    public static final double MIN_AMOUNT = 1e6;

    // Tier 0 = 1M+, 1 = 100M+, 2 = 1B+, 3 = 10B+, 4 = 100B+, 5 = 1T+
    private static final double[] MIN = {1e6, 1e8, 1e9, 1e10, 1e11, 1e12};
    private static final String[] NAME = {
            "PAYMENT RECEIVED", "BIG PAYMENT", "HUGE PAYMENT", "JACKPOT", "MEGA JACKPOT", "ULTIMATE JACKPOT"};
    private static final int[] LIFE = {100, 150, 210, 270, 350, 450};   // ticks on screen
    private static final int[] BURSTS = {0, 1, 2, 4, 8, 16};            // firework bursts per spawn step
    private static final int[] COLOR = {0xFF55FF55, 0xFFFFD700, 0xFFFF8800, 0xFFFF3030, 0xFFFF55FF, 0xFF55FFFF};

    private static final Random R = Random.create();
    private static final List<Toast> TOASTS = new ArrayList<>();

    private static final class Toast {
        final String from; final double amount; final int tier; final int life; int age;
        Toast(String from, double amount, int tier) {
            this.from = from; this.amount = amount; this.tier = tier; this.life = LIFE[tier];
        }
    }

    private AlertManager() {}

    public static int tierOf(double amount) {
        int t = 0;
        for (int i = 0; i < MIN.length; i++) if (amount >= MIN[i]) t = i;
        return t;
    }

    public static void trigger(String from, double amount) {
        MinecraftClient mc = MinecraftClient.getInstance();
        int tier = tierOf(amount);
        if (TOASTS.size() >= 6) TOASTS.remove(0);
        TOASTS.add(new Toast(from, amount, tier));

        sound(mc, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 1.0f, 1.0f);
        if (tier >= 1) sound(mc, SoundEvents.ENTITY_PLAYER_LEVELUP, 1.0f, 0.8f + tier * 0.05f);
        if (tier >= 2) sound(mc, SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST, 1.0f, 0.9f);
    }

    // ---------------------------------------------------------------- tick / effects

    public static void tick(MinecraftClient mc) {
        Iterator<Toast> it = TOASTS.iterator();
        while (it.hasNext()) {
            Toast t = it.next();
            t.age++;
            if (t.age > t.life) { it.remove(); continue; }
            if (t.tier >= 1 && t.age < t.life - 30) effects(mc, t);
        }
    }

    private static void effects(MinecraftClient mc, Toast t) {
        ClientWorld w = mc.world;
        if (w == null || mc.player == null) return;
        int interval = t.tier >= 4 ? 2 : (t.tier >= 2 ? 3 : 5);
        if (t.age % interval != 0) return;

        for (int b = 0; b < BURSTS[t.tier]; b++) {
            double x = mc.player.getX() + (R.nextDouble() - 0.5) * 14;
            double y = mc.player.getY() + 2 + R.nextDouble() * 7;
            double z = mc.player.getZ() + (R.nextDouble() - 0.5) * 14;

            burst(w, ParticleTypes.FIREWORK, x, y, z, 18 + t.tier * 8, 0.35);
            if (t.tier >= 2) w.addParticleClient(ParticleTypes.EXPLOSION, x, y, z, 0, 0, 0);
            if (t.tier >= 3) burst(w, ParticleTypes.FLAME, x, y, z, 14 + t.tier * 4, 0.25);
            if (t.tier >= 4) {
                burst(w, ParticleTypes.TOTEM_OF_UNDYING, x, y, z, 20, 0.5);
                burst(w, ParticleTypes.END_ROD, x, y, z, 16, 0.3);
            }
            if (t.tier >= 5 && R.nextInt(4) == 0) w.addParticleClient(ParticleTypes.EXPLOSION_EMITTER, x, y, z, 0, 0, 0);
        }

        float vol = 0.4f + t.tier * 0.1f;
        sound(mc, t.tier >= 3 ? SoundEvents.ENTITY_FIREWORK_ROCKET_LARGE_BLAST : SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST,
                vol, 0.8f + R.nextFloat() * 0.5f);
        if (t.tier >= 4) sound(mc, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, vol, 0.9f + R.nextFloat() * 0.4f);
    }

    private static void burst(ClientWorld w, ParticleEffect p, double x, double y, double z, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double dx = R.nextGaussian(), dy = R.nextGaussian(), dz = R.nextGaussian();
            double len = Math.max(0.001, Math.sqrt(dx * dx + dy * dy + dz * dz));
            double s = speed * (0.4 + R.nextDouble() * 0.6) / len;
            w.addParticleClient(p, x, y, z, dx * s, dy * s, dz * s);
        }
    }

    private static void sound(MinecraftClient mc, SoundEvent e, float vol, float pitch) {
        mc.getSoundManager().play(PositionedSoundInstance.master(e, pitch, vol));
    }

    // ---------------------------------------------------------------- HUD

    public static void render(DrawContext ctx, RenderTickCounter tc) {
        if (TOASTS.isEmpty()) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        float pt = tc.getTickProgress(true);
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();

        Toast top = null;
        for (Toast t : TOASTS) if (top == null || t.tier >= top.tier) top = t;

        if (top != null) {
            drawFlash(ctx, top, sw, sh);
            drawBanner(ctx, mc, top, pt, sw, sh);
        }

        int i = 0;
        for (Toast t : TOASTS) drawToast(ctx, mc, t, i++, pt, sw);
    }

    private static int tierColor(Toast t, float age) {
        if (t.tier >= 3) return 0xFF000000 | MathHelper.hsvToRgb(((age * 0.025f) % 1f), 0.75f, 1f);
        return COLOR[t.tier];
    }

    private static void drawFlash(DrawContext ctx, Toast t, int sw, int sh) {
        if (t.tier < 2 || t.age >= t.life - 30) return;
        int period = t.tier >= 4 ? 15 : 1000;
        float local = t.age % period;
        float a = Math.max(0f, 1f - local / 10f) * (0.18f + 0.04f * t.tier);
        int alpha = (int) (a * 255);
        if (alpha < 8) return;
        int rgb = tierColor(t, t.age) & 0xFFFFFF;
        ctx.fill(0, 0, sw, sh, (alpha << 24) | rgb);
    }

    private static void drawBanner(DrawContext ctx, MinecraftClient mc, Toast t, float pt, int sw, int sh) {
        if (t.tier < 1) return;
        float age = t.age + pt;
        int fadeIn = 8, fadeOut = 25;
        float a = Math.min(1f, age / fadeIn) * Math.min(1f, (t.life - age) / fadeOut);
        int alpha = (int) (MathHelper.clamp(a, 0f, 1f) * 255);
        if (alpha < 12) return;

        float bounce = 1f + 0.12f * (float) Math.sin(age * 0.5f) * (t.tier / 5f + 0.4f);
        float scale = (2.0f + t.tier * 0.6f) * bounce;
        String title = NAME[t.tier] + "!";
        int color = (alpha << 24) | (tierColor(t, age) & 0xFFFFFF);

        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(sw / 2f, sh * 0.22f);
        ctx.getMatrices().scale(scale, scale);
        int tw = mc.textRenderer.getWidth(title);
        ctx.drawText(mc.textRenderer, Text.literal(title), -tw / 2, 0, color, true);
        ctx.getMatrices().popMatrix();

        String amt = "+$" + format(t.amount);
        float s2 = scale * 0.8f;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(sw / 2f, sh * 0.22f + 12 * scale);
        ctx.getMatrices().scale(s2, s2);
        int aw = mc.textRenderer.getWidth(amt);
        ctx.drawText(mc.textRenderer, Text.literal(amt), -aw / 2, 0, (alpha << 24) | 0xFFFFFF, true);
        ctx.getMatrices().popMatrix();
    }

    private static void drawToast(DrawContext ctx, MinecraftClient mc, Toast t, int index, float pt, int sw) {
        float age = t.age + pt;
        float in = MathHelper.clamp(age / 10f, 0f, 1f);
        float out = MathHelper.clamp((t.life - age) / 10f, 0f, 1f);
        float p = Math.min(in, out);
        p = 1f - (1f - p) * (1f - p) * (1f - p); // ease-out cubic

        int w = 190 + t.tier * 6, h = 44;
        int x = (int) (sw - (w + 6) * p);
        int y = 24 + index * (h + 6);
        int col = tierColor(t, age + index * 12);
        int dark = (0xC0 << 24) | 0x101010;

        ctx.fill(x, y, x + w, y + h, dark);
        ctx.fill(x, y, x + 3, y + h, col);                 // left accent
        ctx.fill(x, y, x + w, y + 1, col);                 // top line
        ctx.fill(x, y + h - 1, x + w, y + h, col);         // bottom line

        // moving shine
        int shineX = x + (int) ((age * 4) % (w + 40)) - 20;
        if (shineX > x + 3 && shineX < x + w - 6) ctx.fill(shineX, y + 1, shineX + 6, y + h - 1, 0x22FFFFFF);

        ctx.drawText(mc.textRenderer, Text.literal(NAME[t.tier]), x + 9, y + 6, col, true);

        String amt = "+$" + format(t.amount);
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x + 9, y + 17);
        ctx.getMatrices().scale(1.5f, 1.5f);
        ctx.drawText(mc.textRenderer, Text.literal(amt), 0, 0, 0xFFFFFFFF, true);
        ctx.getMatrices().popMatrix();

        ctx.drawText(mc.textRenderer, Text.literal("from " + t.from), x + 9, y + 32, 0xFFAAAAAA, false);
    }

    // ---------------------------------------------------------------- formatting

    public static String format(double v) {
        String[] suf = {"", "K", "M", "B", "T", "Q"};
        int i = 0;
        while (v >= 1000 && i < suf.length - 1) { v /= 1000; i++; }
        String s = String.format(Locale.ROOT, "%.2f", v);
        if (s.contains(".")) s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s + suf[i];
    }
}

package com.sonriente.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sonriente.SonrienteMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/** Susto a pantalla completa (al verlo) y PANTALLA DE MUERTE (cuando te mata). */
@Mod.EventBusSubscriber(modid = SonrienteMod.MODID, value = Dist.CLIENT)
public class ClientScare {
    private static final ResourceLocation FACE = new ResourceLocation(SonrienteMod.MODID, "textures/gui/jumpscare.png");
    private static final Random RAND = new Random();
    private static long start = 0L, duration = 0L;
    private static boolean death = false;

    public static void start(int ticks, boolean isDeath) {
        start = System.currentTimeMillis();
        duration = ticks * 50L;
        death = isDeath;
    }

    @SubscribeEvent
    public static void onScreen(ScreenEvent.Render.Post e) {
        draw(e.getGuiGraphics());
    }

    @SubscribeEvent
    public static void onHud(RenderGuiEvent.Post e) {
        if (Minecraft.getInstance().screen != null) return;   // en pantallas lo dibuja onScreen
        draw(e.getGuiGraphics());
    }

    private static void draw(GuiGraphics g) {
        if (duration <= 0L) return;
        long el = System.currentTimeMillis() - start;
        if (el < 0L || el > duration) return;
        float p = (float) el / (float) duration;
        Minecraft mc = Minecraft.getInstance();
        int w = mc.getWindow().getGuiScaledWidth();
        int h = mc.getWindow().getGuiScaledHeight();

        float alpha = death ? (p < 0.75F ? 1F : 1F - (p - 0.75F) / 0.25F) : 1F - p;
        if (RAND.nextInt(6) == 0) alpha *= 0.35F;               // parpadeo
        alpha = Mth.clamp(alpha, 0F, 1F);

        if (death) g.fill(0, 0, w, h, ((int) (alpha * 255F)) << 24);
        float zoom = 1.0F + (death ? 0.35F : 0.2F) * p;
        int side = (int) (Math.max(w, h) * 1.15F * zoom);
        float shake = death ? 14F : 8F;
        int x = (w - side) / 2 + (int) ((RAND.nextFloat() - 0.5F) * shake * 2F);
        int y = (h - side) / 2 + (int) ((RAND.nextFloat() - 0.5F) * shake * 2F);

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1F, 1F, 1F, alpha);
        g.blit(FACE, x, y, side, side, 0F, 0F, 512, 512, 512, 512);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);
        if (RAND.nextInt(4) == 0) g.fill(0, 0, w, h, (((int) (alpha * 90F)) << 24) | 0x00AA0000);
    }
}

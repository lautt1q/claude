package com.sonriente.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sonriente.SonrienteMod;
import com.sonriente.entity.SonrienteEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/** Efecto "analog horror" en pantalla: estatica de TV, scanlines, barra de tracking y texto de VHS cuando la criatura esta cerca. */
@Mod.EventBusSubscriber(modid = SonrienteMod.MODID, value = Dist.CLIENT)
public class AnalogOverlay {
    private static final ResourceLocation STATIC = new ResourceLocation(SonrienteMod.MODID, "textures/gui/static.png");
    private static final Random RAND = new Random();
    private static float target = 0F, intensity = 0F;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) { target = 0F; intensity = 0F; return; }
        if (mc.player.tickCount % 5 == 0) {
            double best = 1.0E9D;
            for (SonrienteEntity s : mc.level.getEntitiesOfClass(SonrienteEntity.class, mc.player.getBoundingBox().inflate(30.0D))) {
                best = Math.min(best, s.distanceTo(mc.player));
            }
            target = best < 30.0D ? (float) (1.0D - best / 30.0D) : 0F;
        }
        intensity += (target - intensity) * 0.15F;
    }

    @SubscribeEvent
    public static void hud(RenderGuiEvent.Post e) {
        if (intensity < 0.02F) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null) return;
        GuiGraphics g = e.getGuiGraphics();
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();
        float flick = 0.7F + RAND.nextFloat() * 0.6F;
        float a = Math.min(0.6F, intensity * 0.55F * flick);

        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1F, 1F, 1F, a);
        g.blit(STATIC, 0, 0, w, h, RAND.nextInt(128), RAND.nextInt(128), 128, 128, 256, 256);
        RenderSystem.setShaderColor(1F, 1F, 1F, 1F);

        for (int y = 0; y < h; y += 3) g.fill(0, y, w, y + 1, ((int) (intensity * 40F) << 24));          // scanlines
        if (RAND.nextInt(5) == 0) {                                                                       // barra de tracking
            int by = RAND.nextInt(h);
            g.fill(0, by, w, by + 2 + RAND.nextInt(5), ((int) (intensity * 120F) << 24) | 0x00FFFFFF);
        }
        if (intensity > 0.12F && (mc.player.tickCount / 10) % 3 != 0) {
            g.drawString(mc.font, "PLAY \u25BA", 18, h - 24, 0xFFE0E0E0);
            g.drawString(mc.font, "\u25CF REC", w - 52, 14, 0xFFFF2020);
        }
    }
}

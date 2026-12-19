package com.sonriente.client;

import com.sonriente.SonrienteMod;
import com.sonriente.entity.SonrienteEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SonrienteRenderer extends MobRenderer<SonrienteEntity, SonrienteModel<SonrienteEntity>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(SonrienteMod.MODID, "textures/entity/sonriente.png");

    public SonrienteRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SonrienteModel<>(ctx.bakeLayer(SonrienteModel.LAYER)), 0.8F);
        this.addLayer(new SonrienteGlowLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(SonrienteEntity entity) {
        return TEXTURE;
    }
}

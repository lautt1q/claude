package com.sonriente.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sonriente.SonrienteMod;
import com.sonriente.entity.SonrienteEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SonrienteRenderer extends MobRenderer<SonrienteEntity, SonrienteModel<SonrienteEntity>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(SonrienteMod.MODID, "textures/entity/sonriente.png");

    public SonrienteRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new SonrienteModel<>(ctx.bakeLayer(SonrienteModel.LAYER)), 1.0F);
        this.addLayer(new SonrienteGlowLayer(this));
        this.addLayer(new SonrienteFaceLayer(this));
    }

    /** Gigante: 4.2 bloques de alto. */
    @Override
    protected void scale(SonrienteEntity entity, PoseStack ps, float partialTick) {
        ps.scale(1.3F, 1.3F, 1.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(SonrienteEntity entity) {
        return TEXTURE;
    }
}

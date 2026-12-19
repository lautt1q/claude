package com.sonriente.client;

import com.sonriente.SonrienteMod;
import com.sonriente.entity.SonrienteEntity;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;

/** Brillo tenue de la cara palida: se ve en la oscuridad, tipo "te esta mirando". */
public class SonrienteGlowLayer extends EyesLayer<SonrienteEntity, SonrienteModel<SonrienteEntity>> {
    private static final RenderType GLOW = RenderType.eyes(
            new ResourceLocation(SonrienteMod.MODID, "textures/entity/sonriente_glow.png"));

    public SonrienteGlowLayer(RenderLayerParent<SonrienteEntity, SonrienteModel<SonrienteEntity>> parent) {
        super(parent);
    }

    @Override
    public RenderType renderType() {
        return GLOW;
    }
}

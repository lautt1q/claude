package com.sonriente.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sonriente.SonrienteMod;
import com.sonriente.entity.SonrienteEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * Dibuja la CARA en alta resolucion (estilo analog horror) como dos planos:
 * uno fijo en la cabeza (ojos, nariz, boca deformada con dientes) y otro en la mandibula,
 * asi la boca se abre de verdad. Se ve un poco aunque este oscuro.
 */
public class SonrienteFaceLayer extends RenderLayer<SonrienteEntity, SonrienteModel<SonrienteEntity>> {
    private static final ResourceLocation UPPER = new ResourceLocation(SonrienteMod.MODID, "textures/entity/face_upper.png");
    private static final ResourceLocation JAW = new ResourceLocation(SonrienteMod.MODID, "textures/entity/face_jaw.png");

    public SonrienteFaceLayer(RenderLayerParent<SonrienteEntity, SonrienteModel<SonrienteEntity>> parent) {
        super(parent);
    }

    @Override
    public void render(PoseStack ps, MultiBufferSource buffer, int light, SonrienteEntity e, float limbSwing,
                       float limbSwingAmount, float partialTick, float age, float netHeadYaw, float headPitch) {
        if (e.isInvisible()) return;
        int lt = LightTexture.pack(Math.max(LightTexture.block(light), 9), LightTexture.sky(light));
        int ov = LivingEntityRenderer.getOverlayCoords(e, 0.0F);
        SonrienteModel<SonrienteEntity> model = this.getParentModel();

        ps.pushPose();
        model.applyHeadTransform(ps);
        quad(ps, buffer.getBuffer(RenderType.entityCutoutNoCull(UPPER)), -8F, -14F, 16F, 12F, -5.2F, lt, ov);
        ps.pushPose();
        model.applyJawTransform(ps);
        quad(ps, buffer.getBuffer(RenderType.entityCutoutNoCull(JAW)), -5F, 0F, 10F, 9F, -9.2F, lt, ov);
        ps.popPose();
        ps.popPose();
    }

    /** Plano vertical mirando hacia el frente de la entidad (-Z). Medidas en unidades de modelo (1/16 bloque). */
    private static void quad(PoseStack ps, VertexConsumer vc, float x, float y, float w, float h, float z, int light, int overlay) {
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        float x0 = x / 16F, x1 = (x + w) / 16F, y0 = y / 16F, y1 = (y + h) / 16F, zz = z / 16F;
        vertex(vc, m, n, x0, y1, zz, 0F, 1F, light, overlay);
        vertex(vc, m, n, x1, y1, zz, 1F, 1F, light, overlay);
        vertex(vc, m, n, x1, y0, zz, 1F, 0F, light, overlay);
        vertex(vc, m, n, x0, y0, zz, 0F, 0F, light, overlay);
    }

    private static void vertex(VertexConsumer vc, Matrix4f m, Matrix3f n, float x, float y, float z,
                               float u, float v, int light, int overlay) {
        vc.vertex(m, x, y, z).color(255, 255, 255, 255).uv(u, v).overlayCoords(overlay).uv2(light)
                .normal(n, 0F, 0F, -1F).endVertex();
    }
}

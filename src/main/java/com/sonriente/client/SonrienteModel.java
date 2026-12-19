package com.sonriente.client;

import com.sonriente.SonrienteMod;
import com.sonriente.entity.SonrienteEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * Gusano negro segmentado con espinas (5 segmentos ondulantes, ~3.2 bloques),
 * brazos delgados con dedos, y cabeza de carne roja con craneo ensanchado, orejas,
 * ojos saltones, mandibula articulada con dientes, agujas radiales y pelos colgantes.
 */
public class SonrienteModel<T extends SonrienteEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(SonrienteMod.MODID, "sonriente"), "main");

    private static final int[] SEG_U = {0, 50, 96, 138, 172};
    private static final float[] SEG_W = {12, 11, 10, 8, 6};

    private final ModelPart root, head, jaw, armL, armR, foreL, foreR;
    private final ModelPart[] seg = new ModelPart[5];
    private final ModelPart[] strands = new ModelPart[8];

    public SonrienteModel(ModelPart root) {
        this.root = root;
        seg[0] = root.getChild("seg1");
        for (int i = 1; i < 5; i++) seg[i] = seg[i - 1].getChild("seg" + (i + 1));
        head = seg[4].getChild("head");
        jaw = head.getChild("jaw");
        armL = seg[2].getChild("arm_l");
        armR = seg[2].getChild("arm_r");
        foreL = armL.getChild("fore");
        foreR = armR.getChild("fore");
        for (int i = 0; i < 8; i++) strands[i] = head.getChild("strand" + i);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition parent = mesh.getRoot();

        for (int i = 0; i < 5; i++) {
            float w = SEG_W[i];
            PartPose pose = i == 0 ? PartPose.offset(0F, 24F, 0F) : PartPose.offset(0F, -8F, 0F);
            PartDefinition s = parent.addOrReplaceChild("seg" + (i + 1), CubeListBuilder.create()
                    .texOffs(SEG_U[i], 0).addBox(-w / 2F, -8F, -w / 2F, w, 8F, w), pose);
            float r = w / 2F;
            for (int k = 0; k < 6; k++) {                       // espinas en dos anillos
                float y = (k % 2 == 0) ? -6F : -2F;
                s.addOrReplaceChild("sp" + k, CubeListBuilder.create().texOffs(190, 22)
                        .addBox(r - 1F, -0.5F, -0.5F, 6F, 1F, 1F),
                        PartPose.offsetAndRotation(0F, y, 0F, 0F, (float) Math.toRadians(k * 60), 0F));
            }
            if (i == 2) addArms(s);
            if (i == 4) addHead(s);
            parent = s;
        }
        return LayerDefinition.create(mesh, 256, 64);
    }

    private static void addArms(PartDefinition seg3) {
        for (int side = 0; side < 2; side++) {
            float sx = side == 0 ? 5.2F : -5.2F;
            PartDefinition arm = seg3.addOrReplaceChild(side == 0 ? "arm_l" : "arm_r", CubeListBuilder.create()
                    .texOffs(168, 22).addBox(-1F, 0F, -1F, 2F, 9F, 2F), PartPose.offset(sx, -6F, 0F));
            PartDefinition fore = arm.addOrReplaceChild("fore", CubeListBuilder.create()
                    .texOffs(168, 22).addBox(-1F, 0F, -1F, 2F, 10F, 2F), PartPose.offset(0F, 9F, 0F));
            for (int f = 0; f < 3; f++) {
                fore.addOrReplaceChild("f" + f, CubeListBuilder.create().texOffs(178, 22)
                        .addBox(-0.5F, 0F, -0.5F, 1F, 4F, 1F),
                        PartPose.offsetAndRotation(-0.9F + 0.9F * f, 10F, 0F, 0.3F, 0F, (f - 1) * 0.25F));
            }
        }
    }

    private static void addHead(PartDefinition seg5) {
        PartDefinition head = seg5.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-6F, -12F, -5F, 12F, 5F, 10F)           // craneo ancho (respaldo de la cara)
                .texOffs(46, 22).addBox(-4.5F, -7F, -4.5F, 9F, 4F, 9F)         // cara media
                .texOffs(122, 22).addBox(6F, -11F, -2.5F, 2F, 6F, 5F)          // oreja
                .texOffs(122, 22).addBox(-8F, -11F, -2.5F, 2F, 6F, 5F),        // oreja
                PartPose.offset(0F, -8F, 0F));

        PartDefinition jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(86, 22).addBox(-4F, 0F, -9F, 8F, 8F, 9F),
                PartPose.offset(0F, -3F, 3.5F));

        // agujas radiales (como en la imagen): salen del centro de la cabeza
        float[] zAng = {0.0F, 0.45F, -0.45F, -0.9F, -1.35F, -1.75F, 3.14F, 2.7F, 3.6F, 4.05F, 4.5F, 2.25F};
        for (int i = 0; i < zAng.length; i++) {
            head.addOrReplaceChild("needle" + i, CubeListBuilder.create().texOffs(206, 22)
                    .addBox(4F, -0.5F, -0.5F, 16F, 1F, 1F), PartPose.offsetAndRotation(0F, -8F, 0F, 0F, 0F, zAng[i]));
        }
        float[] yAng = {1.57F, -1.57F, 2.2F, -2.2F};
        for (int i = 0; i < yAng.length; i++) {
            head.addOrReplaceChild("needleY" + i, CubeListBuilder.create().texOffs(206, 22)
                    .addBox(4F, -0.5F, -0.5F, 16F, 1F, 1F), PartPose.offsetAndRotation(0F, -9F + i, 0F, 0F, yAng[i], 0F));
        }
        // pelos colgantes
        float[][] sp = {{-6, -8, -3}, {-6, -8, 2}, {6, -8, -3}, {6, -8, 2}, {-3, -11, 4.5F}, {3, -11, 4.5F}, {-5, -6, 4}, {5, -6, 4}};
        for (int i = 0; i < 8; i++) {
            head.addOrReplaceChild("strand" + i, CubeListBuilder.create().texOffs(184, 22)
                    .addBox(-0.5F, 0F, -0.5F, 1F, 13F, 1F), PartPose.offset(sp[i][0], sp[i][1], sp[i][2]));
        }
    }

    /** Aplica la cadena de transformaciones hasta la cabeza (para dibujar la cara hi-res). */
    public void applyHeadTransform(PoseStack ps) {
        for (ModelPart s : seg) s.translateAndRotate(ps);
        head.translateAndRotate(ps);
    }

    public void applyJawTransform(PoseStack ps) {
        jaw.translateAndRotate(ps);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        boolean watched = e.isWatched();
        boolean stunned = e.isStunned();
        boolean staring = e.isStaring();
        boolean aggro = e.isAggressive() && !watched && !stunned && !staring;

        // ondulacion del cuerpo de gusano
        float spd = stunned ? 0.9F : aggro ? 0.34F : 0.07F;
        float amp = stunned ? 0.32F : aggro ? 0.20F : 0.09F;
        if (watched || staring) { spd = 0.0F; amp = 0.03F; }
        amp += limbSwingAmount * 0.15F;
        for (int i = 0; i < 5; i++) {
            float ph = age * spd + limbSwing * 0.9F - i * 0.9F;
            seg[i].zRot = Mth.sin(ph) * amp * (i == 0 ? 0.5F : 1F);
            seg[i].xRot = Mth.cos(ph * 0.8F) * amp * 0.6F + (aggro ? 0.07F : 0F);
        }

        // cabeza
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD + (watched ? 0.2F : 0F) + (aggro ? Mth.sin(age * 1.7F) * 0.06F : 0F);
        head.zRot = Mth.sin(age * 0.9F) * (stunned ? 0.25F : aggro ? 0.06F : 0.02F)
                + (watched && Mth.sin(age * 0.37F) > 0.6F ? Mth.sin(age * 2.9F) * 0.06F : 0F);

        // mandibula: boca siempre entreabierta, desencajada al gritar
        float open = 0.45F + Mth.sin(age * 0.06F) * 0.05F;
        if (staring) open = 0.6F + Mth.sin(age * 0.3F) * 0.03F;
        else if (watched) open = 1.0F;
        else if (stunned) open = 1.1F + Mth.sin(age * 1.6F) * 0.2F;
        else if (aggro) open = 0.85F + Mth.sin(age * 1.1F) * 0.35F;
        jaw.xRot = open;

        // pelos
        for (int i = 0; i < 8; i++) {
            strands[i].xRot = Mth.sin(age * 0.1F + i) * 0.15F + (aggro ? -0.5F : 0F);
            strands[i].zRot = Mth.sin(age * 0.08F + i * 1.3F) * 0.15F;
        }

        // brazos delgados
        if (aggro) {
            armL.xRot = -1.3F + Mth.sin(age * 0.6F) * 0.12F; armL.zRot = -0.15F;
            armR.xRot = -1.3F - Mth.sin(age * 0.6F) * 0.12F; armR.zRot = 0.15F;
            foreL.xRot = -0.2F; foreR.xRot = -0.2F;
        } else if (stunned) {
            armL.xRot = Mth.sin(age * 1.3F) * 0.9F; armL.zRot = -0.8F;
            armR.xRot = Mth.cos(age * 1.3F) * 0.9F; armR.zRot = 0.8F;
            foreL.xRot = -0.8F; foreR.xRot = -0.8F;
        } else {
            armL.xRot = Mth.sin(age * 0.05F) * 0.05F; armL.zRot = -0.45F + Mth.sin(age * 0.06F) * 0.06F;
            armR.xRot = Mth.sin(age * 0.05F + 2F) * 0.05F; armR.zRot = 0.45F + Mth.sin(age * 0.06F + 1F) * 0.06F;
            foreL.xRot = -0.6F + Mth.sin(age * 0.12F) * 0.1F; foreR.xRot = -0.6F + Mth.sin(age * 0.12F + 2F) * 0.1F;
        }
    }
}

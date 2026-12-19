package com.sonriente.client;

import com.sonriente.SonrienteMod;
import com.sonriente.entity.SonrienteEntity;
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
 * Modelo 3D del Sonriente: cuello larguisimo, cabeza enorme palida con ojos saltones,
 * mandibula articulada (grito), brazos larguisimos y cuerpo negro.
 * Solo ~12 cubos => muy liviano para el render.
 */
public class SonrienteModel<T extends SonrienteEntity> extends HierarchicalModel<T> {
    public static final ModelLayerLocation LAYER =
            new ModelLayerLocation(new ResourceLocation(SonrienteMod.MODID, "sonriente"), "main");

    private final ModelPart root, body, neck, head, jaw, armL, armR, legL, legR;

    public SonrienteModel(ModelPart root) {
        this.root = root;
        this.body = root.getChild("body");
        this.legL = root.getChild("leg_l");
        this.legR = root.getChild("leg_r");
        this.neck = body.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.armL = body.getChild("arm_l");
        this.armR = body.getChild("arm_r");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("leg_l", CubeListBuilder.create().texOffs(72, 22)
                .addBox(-1.5F, 0F, -1.5F, 3, 14, 3), PartPose.offset(2.5F, 10F, 0F));
        root.addOrReplaceChild("leg_r", CubeListBuilder.create().texOffs(72, 22).mirror()
                .addBox(-1.5F, 0F, -1.5F, 3, 14, 3), PartPose.offset(-2.5F, 10F, 0F));

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 22)
                .addBox(-6F, 0F, -3F, 12, 10, 6), PartPose.ZERO);

        body.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(56, 22)
                .addBox(-1.5F, -1F, -1.5F, 3, 22, 3), PartPose.offset(7.5F, 1F, 0F));
        body.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(56, 22).mirror()
                .addBox(-1.5F, -1F, -1.5F, 3, 22, 3), PartPose.offset(-7.5F, 1F, 0F));

        PartDefinition neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(40, 22)
                .addBox(-1.5F, -8F, -1.5F, 3, 8, 3), PartPose.ZERO);

        PartDefinition head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5F, -12F, -4.5F, 10, 9, 9)
                // ojos saltones (sobresalen de la cara)
                .texOffs(80, 0).addBox(-4.5F, -11F, -6F, 4, 4, 2)
                .texOffs(80, 0).addBox(0.5F, -11F, -6F, 4, 4, 2),
                PartPose.offset(0F, -8F, 0F));

        // mandibula articulada (bisagra atras y abajo de la cabeza)
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-5F, 0F, -8F, 10, 4, 9), PartPose.offset(0F, -3F, 3.5F));

        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(T e, float limbSwing, float limbSwingAmount, float age, float netHeadYaw, float headPitch) {
        boolean watched = e.isWatched();
        boolean aggro = e.isAggressive();

        // cabeza sigue al jugador + tics nerviosos / inclinacion creepy
        head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
        head.xRot = headPitch * Mth.DEG_TO_RAD + (watched ? 0.12F : 0F);
        head.zRot = Mth.sin(age * 0.07F) * 0.10F
                + (watched ? Mth.sin(age * 2.9F) * 0.05F * (Mth.sin(age * 0.37F) > 0.6F ? 1F : 0F) : 0F);
        neck.xRot = Mth.sin(age * 0.04F) * 0.03F + (aggro ? 0.25F : 0F);
        neck.zRot = Mth.sin(age * 0.05F + 1F) * 0.03F;

        // mandibula: sonrisa entreabierta -> grito desencajado
        float open = 0.10F + Mth.sin(age * 0.05F) * 0.03F;
        if (watched) open = 0.75F;
        else if (aggro) open = 0.55F + Mth.sin(age * 0.9F) * 0.30F;
        jaw.xRot = open;

        // cuerpo
        body.xRot = aggro ? 0.28F : 0.04F;
        body.yRot = 0F;

        // piernas largas
        float sw = Mth.cos(limbSwing * 0.6662F) * 1.1F * limbSwingAmount;
        legL.xRot = sw;
        legR.xRot = -sw;

        // brazos: cuelgan balanceandose; al cazar se estiran hacia adelante
        if (aggro && !watched) {
            armL.xRot = -1.45F + Mth.sin(age * 0.6F) * 0.15F;
            armR.xRot = -1.45F - Mth.sin(age * 0.6F) * 0.15F;
            armL.zRot = -0.08F;
            armR.zRot = 0.08F;
        } else {
            armL.xRot = Mth.sin(age * 0.05F) * 0.05F - sw * 0.6F;
            armR.xRot = Mth.sin(age * 0.05F + 2F) * 0.05F + sw * 0.6F;
            armL.zRot = -0.06F - Mth.sin(age * 0.04F) * 0.03F;
            armR.zRot = 0.06F + Mth.sin(age * 0.04F + 1F) * 0.03F;
        }
    }
}

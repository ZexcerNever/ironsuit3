package com.ironsuits;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;

/** Кастомные 3D-модели брони (тонкий силуэт + наплечники, пластины, ранец и т.д.). Только клиент. */
public final class SuitModels {
    private static final Map<String, HumanoidModel<LivingEntity>> CACHE = new HashMap<>();

    public static HumanoidModel<LivingEntity> get(Suit suit, EquipmentSlot slot) {
        int idx = switch (slot) {
            case HEAD -> 0;
            case CHEST -> 1;
            case LEGS -> 2;
            default -> 3;
        };
        return CACHE.computeIfAbsent(suit.id + "_" + idx, k -> build(suit, idx));
    }

    private static HumanoidModel<LivingEntity> build(Suit suit, int slot) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Map<String, PartDefinition> parts = new HashMap<>();
        parts.put("head", root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.ZERO));
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        parts.put("body", root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO));
        parts.put("right_arm", root.addOrReplaceChild("right_arm", CubeListBuilder.create(), PartPose.offset(-5f, 2f, 0f)));
        parts.put("left_arm", root.addOrReplaceChild("left_arm", CubeListBuilder.create(), PartPose.offset(5f, 2f, 0f)));
        parts.put("right_leg", root.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offset(-1.9f, 12f, 0f)));
        parts.put("left_leg", root.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offset(1.9f, 12f, 0f)));

        int n = 0;
        for (SuitCubes.C c : SuitCubes.ALL) {
            if (c.slot != slot || !c.usedBy(suit.id)) continue;
            parts.get(c.part).addOrReplaceChild("c" + (n++),
                    CubeListBuilder.create()
                            .texOffs(c.u, c.v)
                            .mirror(c.mirror)
                            .addBox(c.x, c.y, c.z, c.w, c.h, c.d, new CubeDeformation(c.def)),
                    PartPose.offsetAndRotation(c.ox, c.oy, c.oz, c.rx, c.ry, c.rz));
        }
        return new HumanoidModel<>(LayerDefinition.create(mesh, SuitCubes.TEX, SuitCubes.TEX).bakeRoot());
    }
}

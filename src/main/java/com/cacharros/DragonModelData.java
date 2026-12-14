package com.cacharros;

// GENERADO por tools/dragon_model.py. No editar a mano.
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

final class DragonModelData {
    static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition p_body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 0).mirror(false).addBox(-7, -6, -12, 14, 12, 24)
                        .texOffs(140, 0).mirror(false).addBox(-8, -6.5F, -13, 16, 13, 10)
                        .texOffs(76, 0).mirror(false).addBox(-5, 6, -11, 10, 1, 22),
                PartPose.offsetAndRotation(0, 6, 0, 0, 0, 0));
        PartDefinition p_back_spike0 = p_body.addOrReplaceChild("back_spike0",
                CubeListBuilder.create()
                        .texOffs(66, 114).mirror(false).addBox(-0.5F, -4, -1, 1, 4, 3),
                PartPose.offsetAndRotation(0, -6, -9, -0.25F, 0, 0));
        PartDefinition p_back_spike1 = p_body.addOrReplaceChild("back_spike1",
                CubeListBuilder.create()
                        .texOffs(66, 114).mirror(false).addBox(-0.5F, -4, -1, 1, 4, 3),
                PartPose.offsetAndRotation(0, -6, -4, -0.25F, 0, 0));
        PartDefinition p_back_spike2 = p_body.addOrReplaceChild("back_spike2",
                CubeListBuilder.create()
                        .texOffs(66, 114).mirror(false).addBox(-0.5F, -4, -1, 1, 4, 3),
                PartPose.offsetAndRotation(0, -6, 7, -0.25F, 0, 0));
        PartDefinition p_saddle = p_body.addOrReplaceChild("saddle",
                CubeListBuilder.create()
                        .texOffs(0, 104).mirror(false).addBox(-5, -1.5F, -4, 10, 2, 8)
                        .texOffs(206, 114).mirror(false).addBox(-4, -3, 2, 8, 2, 2)
                        .texOffs(236, 114).mirror(false).addBox(-1, -3, -4.5F, 2, 2, 2)
                        .texOffs(246, 36).mirror(false).addBox(-8.4F, 0, -1, 1, 11, 2)
                        .texOffs(246, 36).mirror(false).addBox(7.4F, 0, -1, 1, 11, 2)
                        .texOffs(156, 114).mirror(false).addBox(-8.8F, 7, -1.5F, 1, 3, 3)
                        .texOffs(156, 114).mirror(false).addBox(7.8F, 7, -1.5F, 1, 3, 3),
                PartPose.offsetAndRotation(0, -6, -1, 0, 0, 0));
        PartDefinition p_neck1 = p_body.addOrReplaceChild("neck1",
                CubeListBuilder.create()
                        .texOffs(102, 58).mirror(false).addBox(-4, -4, -8, 8, 8, 9)
                        .texOffs(36, 104).mirror(false).addBox(-3, 4, -8, 6, 1, 9)
                        .texOffs(164, 114).mirror(false).addBox(-0.5F, -7, -6, 1, 3, 3),
                PartPose.offsetAndRotation(0, -3, -12, 0, 0, 0));
        PartDefinition p_neck2 = p_neck1.addOrReplaceChild("neck2",
                CubeListBuilder.create()
                        .texOffs(170, 58).mirror(false).addBox(-3.5F, -3.5F, -8, 7, 7, 9)
                        .texOffs(66, 104).mirror(false).addBox(-2.5F, 3.5F, -8, 5, 1, 9)
                        .texOffs(164, 114).mirror(false).addBox(-0.5F, -6.5F, -6, 1, 3, 3),
                PartPose.offsetAndRotation(0, 0, -7.5F, 0, 0, 0));
        PartDefinition p_neck3 = p_neck2.addOrReplaceChild("neck3",
                CubeListBuilder.create()
                        .texOffs(0, 77).mirror(false).addBox(-3, -3, -8, 6, 6, 9)
                        .texOffs(94, 104).mirror(false).addBox(-2, 3, -8, 4, 1, 9)
                        .texOffs(164, 114).mirror(false).addBox(-0.5F, -6, -6, 1, 3, 3),
                PartPose.offsetAndRotation(0, 0, -7.5F, 0, 0, 0));
        PartDefinition p_head = p_neck3.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(28, 58).mirror(false).addBox(-5, -5, -8, 10, 8, 9)
                        .texOffs(158, 77).mirror(false).addBox(-4, -2.5F, -17, 8, 4, 9)
                        .texOffs(226, 114).mirror(false).addBox(-3.5F, -3.5F, -17, 2, 1, 3)
                        .texOffs(226, 114).mirror(false).addBox(1.5F, -3.5F, -17, 2, 1, 3)
                        .texOffs(116, 114).mirror(false).addBox(-5.5F, -4, -8, 3, 1, 5)
                        .texOffs(116, 114).mirror(false).addBox(2.5F, -4, -8, 3, 1, 5)
                        .texOffs(120, 104).mirror(false).addBox(-3.8F, 1.5F, -16.5F, 1, 2, 8)
                        .texOffs(120, 104).mirror(false).addBox(2.8F, 1.5F, -16.5F, 1, 2, 8)
                        .texOffs(158, 122).mirror(false).addBox(-2.5F, 1.5F, -16.8F, 5, 1, 1)
                        .texOffs(192, 114).mirror(false).addBox(-5.3F, -3, -7, 1, 2, 3)
                        .texOffs(192, 114).mirror(false).addBox(4.3F, -3, -7, 1, 2, 3),
                PartPose.offsetAndRotation(0, 0, -7.5F, 0, 0, 0));
        PartDefinition p_lids = p_head.addOrReplaceChild("lids",
                CubeListBuilder.create()
                        .texOffs(244, 77).mirror(false).addBox(-5.5F, -3.2F, -7.2F, 1, 3, 4)
                        .texOffs(244, 77).mirror(false).addBox(4.5F, -3.2F, -7.2F, 1, 3, 4),
                PartPose.offsetAndRotation(0, 0, 0, 0, 0, 0));
        PartDefinition p_jaw = p_head.addOrReplaceChild("jaw",
                CubeListBuilder.create()
                        .texOffs(202, 58).mirror(false).addBox(-4, 0, -13, 8, 2, 13)
                        .texOffs(224, 104).mirror(false).addBox(-3.4F, -1, -12.5F, 1, 1, 7)
                        .texOffs(224, 104).mirror(false).addBox(2.4F, -1, -12.5F, 1, 1, 7)
                        .texOffs(0, 92).mirror(false).addBox(-3, -0.2F, -12, 6, 1, 11)
                        .texOffs(244, 114).mirror(false).addBox(-1, 2, -11, 2, 2, 2),
                PartPose.offsetAndRotation(0, 1.5F, -3, 0, 0, 0));
        PartDefinition p_left_horn = p_head.addOrReplaceChild("left_horn",
                CubeListBuilder.create()
                        .texOffs(198, 92).mirror(false).addBox(-1.5F, -1.5F, 0, 3, 3, 8),
                PartPose.offsetAndRotation(3.2F, -4.5F, -2, 0.45F, 0.28F, 0));
        PartDefinition p_left_horn_tip = p_left_horn.addOrReplaceChild("left_horn_tip",
                CubeListBuilder.create()
                        .texOffs(206, 104).mirror(false).addBox(-1, -1, 0, 2, 2, 7),
                PartPose.offsetAndRotation(0, 0, 7.5F, 0.35F, 0, 0));
        PartDefinition p_left_frill = p_head.addOrReplaceChild("left_frill",
                CubeListBuilder.create()
                        .texOffs(144, 77).mirror(false).addBox(0, -3, 0, 0, 7, 7),
                PartPose.offsetAndRotation(4.8F, 0, -1, 0, 0.55F, 0));
        PartDefinition p_right_horn = p_head.addOrReplaceChild("right_horn",
                CubeListBuilder.create()
                        .texOffs(198, 92).mirror(false).addBox(-1.5F, -1.5F, 0, 3, 3, 8),
                PartPose.offsetAndRotation(-3.2F, -4.5F, -2, 0.45F, -0.28F, 0));
        PartDefinition p_right_horn_tip = p_right_horn.addOrReplaceChild("right_horn_tip",
                CubeListBuilder.create()
                        .texOffs(206, 104).mirror(false).addBox(-1, -1, 0, 2, 2, 7),
                PartPose.offsetAndRotation(0, 0, 7.5F, 0.35F, 0, 0));
        PartDefinition p_right_frill = p_head.addOrReplaceChild("right_frill",
                CubeListBuilder.create()
                        .texOffs(144, 77).mirror(false).addBox(0, -3, 0, 0, 7, 7),
                PartPose.offsetAndRotation(-4.8F, 0, -1, 0, -0.55F, 0));
        PartDefinition p_side_scute0 = p_body.addOrReplaceChild("side_scute0",
                CubeListBuilder.create()
                        .texOffs(172, 114).mirror(false).addBox(-7.5F, -1.5F, 0, 2, 2, 3)
                        .texOffs(172, 114).mirror(false).addBox(5.5F, -1.5F, 0, 2, 2, 3),
                PartPose.offsetAndRotation(0, -5, -12, -0.2F, 0, 0));
        PartDefinition p_side_scute1 = p_body.addOrReplaceChild("side_scute1",
                CubeListBuilder.create()
                        .texOffs(172, 114).mirror(false).addBox(-7.5F, -1.5F, 0, 2, 2, 3)
                        .texOffs(172, 114).mirror(false).addBox(5.5F, -1.5F, 0, 2, 2, 3),
                PartPose.offsetAndRotation(0, -5, -1, -0.2F, 0, 0));
        PartDefinition p_side_scute2 = p_body.addOrReplaceChild("side_scute2",
                CubeListBuilder.create()
                        .texOffs(172, 114).mirror(false).addBox(-7.5F, -1.5F, 0, 2, 2, 3)
                        .texOffs(172, 114).mirror(false).addBox(5.5F, -1.5F, 0, 2, 2, 3),
                PartPose.offsetAndRotation(0, -5, 10, -0.2F, 0, 0));
        PartDefinition p_chest_plate = p_body.addOrReplaceChild("chest_plate",
                CubeListBuilder.create()
                        .texOffs(162, 104).mirror(false).addBox(-5, -5, -1, 10, 8, 1)
                        .texOffs(58, 122).mirror(false).addBox(-1, -3, -1.5F, 2, 2, 1),
                PartPose.offsetAndRotation(0, 3, -13, 0, 0, 0));
        PartDefinition p_neck1_fin = p_neck1.addOrReplaceChild("neck1_fin",
                CubeListBuilder.create()
                        .texOffs(244, 58).mirror(false).addBox(0, -5, -1, 0, 5, 6),
                PartPose.offsetAndRotation(0, -4, -2, -0.35F, 0, 0));
        PartDefinition p_neck2_fin = p_neck2.addOrReplaceChild("neck2_fin",
                CubeListBuilder.create()
                        .texOffs(244, 58).mirror(false).addBox(0, -5, -1, 0, 5, 6),
                PartPose.offsetAndRotation(0, -3.5F, -2, -0.35F, 0, 0));
        PartDefinition p_neck3_fin = p_neck3.addOrReplaceChild("neck3_fin",
                CubeListBuilder.create()
                        .texOffs(244, 58).mirror(false).addBox(0, -5, -1, 0, 5, 6),
                PartPose.offsetAndRotation(0, -3, -2, -0.35F, 0, 0));
        PartDefinition p_tongue = p_jaw.addOrReplaceChild("tongue",
                CubeListBuilder.create()
                        .texOffs(184, 104).mirror(false).addBox(-1.5F, -0.5F, -7, 3, 1, 8)
                        .texOffs(64, 122).mirror(false).addBox(-1.5F, -0.5F, -9, 1, 1, 2)
                        .texOffs(64, 122).mirror(false).addBox(0.5F, -0.5F, -9, 1, 1, 2),
                PartPose.offsetAndRotation(0, -0.3F, -4, 0, 0, 0));
        PartDefinition p_fangs = p_head.addOrReplaceChild("fangs",
                CubeListBuilder.create()
                        .texOffs(252, 36).mirror(false).addBox(-3.6F, 0, -0.6F, 1, 3, 1)
                        .texOffs(252, 36).mirror(false).addBox(2.6F, 0, -0.6F, 1, 3, 1),
                PartPose.offsetAndRotation(0, 1.5F, -16, 0, 0, 0));
        PartDefinition p_crest = p_head.addOrReplaceChild("crest",
                CubeListBuilder.create()
                        .texOffs(200, 114).mirror(false).addBox(-0.5F, -3, 0, 1, 3, 2)
                        .texOffs(52, 122).mirror(false).addBox(-0.5F, -2, 3, 1, 2, 2),
                PartPose.offsetAndRotation(0, -5, -5, -0.3F, 0, 0));
        PartDefinition p_left_cheek = p_head.addOrReplaceChild("left_cheek",
                CubeListBuilder.create()
                        .texOffs(242, 92).mirror(false).addBox(-0.5F, -0.5F, 0, 1, 1, 6),
                PartPose.offsetAndRotation(4.5F, 1, -3, -0.1F, 0.55F, 0));
        PartDefinition p_left_chin = p_jaw.addOrReplaceChild("left_chin",
                CubeListBuilder.create()
                        .texOffs(132, 114).mirror(false).addBox(-0.5F, -0.5F, 0, 1, 1, 5),
                PartPose.offsetAndRotation(3.2F, 2, -5, -0.35F, 0.3F, 0));
        PartDefinition p_left_small_horn = p_head.addOrReplaceChild("left_small_horn",
                CubeListBuilder.create()
                        .texOffs(240, 104).mirror(false).addBox(-1, -1, 0, 2, 2, 6),
                PartPose.offsetAndRotation(4.2F, -3, -1, 0.15F, 0.6F, 0));
        PartDefinition p_right_cheek = p_head.addOrReplaceChild("right_cheek",
                CubeListBuilder.create()
                        .texOffs(242, 92).mirror(false).addBox(-0.5F, -0.5F, 0, 1, 1, 6),
                PartPose.offsetAndRotation(-4.5F, 1, -3, -0.1F, -0.55F, 0));
        PartDefinition p_right_chin = p_jaw.addOrReplaceChild("right_chin",
                CubeListBuilder.create()
                        .texOffs(132, 114).mirror(false).addBox(-0.5F, -0.5F, 0, 1, 1, 5),
                PartPose.offsetAndRotation(-3.2F, 2, -5, -0.35F, -0.3F, 0));
        PartDefinition p_right_small_horn = p_head.addOrReplaceChild("right_small_horn",
                CubeListBuilder.create()
                        .texOffs(240, 104).mirror(false).addBox(-1, -1, 0, 2, 2, 6),
                PartPose.offsetAndRotation(-4.2F, -3, -1, 0.15F, -0.6F, 0));
        PartDefinition p_left_wing = p_body.addOrReplaceChild("left_wing",
                CubeListBuilder.create()
                        .texOffs(0, 114).mirror(false).addBox(0, -2, -2, 17, 4, 4)
                        .texOffs(170, 36).mirror(false).addBox(0, 0, 1, 16, 0, 22),
                PartPose.offsetAndRotation(7, -3, -8, 0, 0, 0));
        PartDefinition p_left_forearm = p_left_wing.addOrReplaceChild("left_forearm",
                CubeListBuilder.create()
                        .texOffs(74, 114).mirror(false).addBox(0, -1.5F, -1.5F, 18, 3, 3)
                        .texOffs(92, 36).mirror(false).addBox(0, 0.05F, 1, 17, 0, 22)
                        .texOffs(172, 114).mirror(false).addBox(-1, -2.5F, -4, 2, 2, 3),
                PartPose.offsetAndRotation(16, 0, 0, 0, 0, 0));
        PartDefinition p_left_hand = p_left_forearm.addOrReplaceChild("left_hand",
                CubeListBuilder.create()
                        .texOffs(0, 122).mirror(false).addBox(0, -1, -1, 24, 2, 2)
                        .texOffs(0, 36).mirror(false).addBox(0, 0.1F, 0.5F, 24, 0, 22)
                        .texOffs(144, 114).mirror(false).addBox(-1, -1.5F, -5, 2, 2, 4),
                PartPose.offsetAndRotation(17, 0, 0, 0, 0, 0));
        PartDefinition p_left_finger1 = p_left_hand.addOrReplaceChild("left_finger1",
                CubeListBuilder.create()
                        .texOffs(76, 122).mirror(false).addBox(0, -0.6F, -0.5F, 21, 1, 1),
                PartPose.offsetAndRotation(0, 0, 0, 0, -0.42F, 0));
        PartDefinition p_left_finger2 = p_left_hand.addOrReplaceChild("left_finger2",
                CubeListBuilder.create()
                        .texOffs(120, 122).mirror(false).addBox(0, -0.4F, -0.5F, 18, 1, 1),
                PartPose.offsetAndRotation(0, 0, 0, 0, -0.85F, 0));
        PartDefinition p_right_wing = p_body.addOrReplaceChild("right_wing",
                CubeListBuilder.create()
                        .texOffs(0, 114).mirror(true).addBox(-17, -2, -2, 17, 4, 4)
                        .texOffs(170, 36).mirror(true).addBox(-16, 0, 1, 16, 0, 22),
                PartPose.offsetAndRotation(-7, -3, -8, 0, 0, 0));
        PartDefinition p_right_forearm = p_right_wing.addOrReplaceChild("right_forearm",
                CubeListBuilder.create()
                        .texOffs(74, 114).mirror(true).addBox(-18, -1.5F, -1.5F, 18, 3, 3)
                        .texOffs(92, 36).mirror(true).addBox(-17, 0.05F, 1, 17, 0, 22)
                        .texOffs(172, 114).mirror(true).addBox(-1, -2.5F, -4, 2, 2, 3),
                PartPose.offsetAndRotation(-16, 0, 0, 0, 0, 0));
        PartDefinition p_right_hand = p_right_forearm.addOrReplaceChild("right_hand",
                CubeListBuilder.create()
                        .texOffs(0, 122).mirror(true).addBox(-24, -1, -1, 24, 2, 2)
                        .texOffs(0, 36).mirror(true).addBox(-24, 0.1F, 0.5F, 24, 0, 22)
                        .texOffs(144, 114).mirror(true).addBox(-1, -1.5F, -5, 2, 2, 4),
                PartPose.offsetAndRotation(-17, 0, 0, 0, 0, 0));
        PartDefinition p_right_finger1 = p_right_hand.addOrReplaceChild("right_finger1",
                CubeListBuilder.create()
                        .texOffs(76, 122).mirror(true).addBox(-21, -0.6F, -0.5F, 21, 1, 1),
                PartPose.offsetAndRotation(0, 0, 0, 0, 0.42F, 0));
        PartDefinition p_right_finger2 = p_right_hand.addOrReplaceChild("right_finger2",
                CubeListBuilder.create()
                        .texOffs(120, 122).mirror(true).addBox(-18, -0.4F, -0.5F, 18, 1, 1),
                PartPose.offsetAndRotation(0, 0, 0, 0, 0.85F, 0));
        PartDefinition p_left_elbow = p_left_forearm.addOrReplaceChild("left_elbow",
                CubeListBuilder.create()
                        .texOffs(132, 114).mirror(false).addBox(-0.5F, -1, 1, 1, 1, 5),
                PartPose.offsetAndRotation(0, -1, 0, 0.35F, -0.25F, 0));
        PartDefinition p_right_elbow = p_right_forearm.addOrReplaceChild("right_elbow",
                CubeListBuilder.create()
                        .texOffs(132, 114).mirror(false).addBox(-0.5F, -1, 1, 1, 1, 5),
                PartPose.offsetAndRotation(0, -1, 0, 0.35F, 0.25F, 0));
        PartDefinition p_left_front_leg = root.addOrReplaceChild("left_front_leg",
                CubeListBuilder.create()
                        .texOffs(232, 0).mirror(false).addBox(-2.5F, -3, -3, 5, 10, 6),
                PartPose.offsetAndRotation(7, 10, -8, 0, 0, 0));
        PartDefinition p_left_front_shin = p_left_front_leg.addOrReplaceChild("left_front_shin",
                CubeListBuilder.create()
                        .texOffs(34, 92).mirror(false).addBox(-2, -1, -2, 4, 8, 4),
                PartPose.offsetAndRotation(0, 6, 0, 0, 0, 0));
        PartDefinition p_left_front_foot = p_left_front_shin.addOrReplaceChild("left_front_foot",
                CubeListBuilder.create()
                        .texOffs(138, 104).mirror(false).addBox(-2.5F, 0, -5, 5, 2, 7)
                        .texOffs(70, 122).mirror(false).addBox(-2.5F, 0.5F, -7, 1, 1, 2)
                        .texOffs(70, 122).mirror(false).addBox(-0.5F, 0.5F, -7, 1, 1, 2)
                        .texOffs(70, 122).mirror(false).addBox(1.5F, 0.5F, -7, 1, 1, 2),
                PartPose.offsetAndRotation(0, 6, 0, 0, 0, 0));
        PartDefinition p_right_front_leg = root.addOrReplaceChild("right_front_leg",
                CubeListBuilder.create()
                        .texOffs(232, 0).mirror(false).addBox(-2.5F, -3, -3, 5, 10, 6),
                PartPose.offsetAndRotation(-7, 10, -8, 0, 0, 0));
        PartDefinition p_right_front_shin = p_right_front_leg.addOrReplaceChild("right_front_shin",
                CubeListBuilder.create()
                        .texOffs(34, 92).mirror(false).addBox(-2, -1, -2, 4, 8, 4),
                PartPose.offsetAndRotation(0, 6, 0, 0, 0, 0));
        PartDefinition p_right_front_foot = p_right_front_shin.addOrReplaceChild("right_front_foot",
                CubeListBuilder.create()
                        .texOffs(138, 104).mirror(false).addBox(-2.5F, 0, -5, 5, 2, 7)
                        .texOffs(70, 122).mirror(false).addBox(-2.5F, 0.5F, -7, 1, 1, 2)
                        .texOffs(70, 122).mirror(false).addBox(-0.5F, 0.5F, -7, 1, 1, 2)
                        .texOffs(70, 122).mirror(false).addBox(1.5F, 0.5F, -7, 1, 1, 2),
                PartPose.offsetAndRotation(0, 6, 0, 0, 0, 0));
        PartDefinition p_left_hind_leg = root.addOrReplaceChild("left_hind_leg",
                CubeListBuilder.create()
                        .texOffs(0, 58).mirror(false).addBox(-3, -3, -4, 6, 11, 8),
                PartPose.offsetAndRotation(7.5F, 9, 8, 0, 0, 0));
        PartDefinition p_left_hind_shin = p_left_hind_leg.addOrReplaceChild("left_hind_shin",
                CubeListBuilder.create()
                        .texOffs(34, 92).mirror(false).addBox(-2, -1, -2, 4, 8, 4),
                PartPose.offsetAndRotation(0, 7, 0, 0, 0, 0));
        PartDefinition p_left_hind_foot = p_left_hind_shin.addOrReplaceChild("left_hind_foot",
                CubeListBuilder.create()
                        .texOffs(138, 104).mirror(false).addBox(-2.5F, 0, -5, 5, 2, 7)
                        .texOffs(70, 122).mirror(false).addBox(-2.5F, 0.5F, -7, 1, 1, 2)
                        .texOffs(70, 122).mirror(false).addBox(-0.5F, 0.5F, -7, 1, 1, 2)
                        .texOffs(70, 122).mirror(false).addBox(1.5F, 0.5F, -7, 1, 1, 2),
                PartPose.offsetAndRotation(0, 6, 0, 0, 0, 0));
        PartDefinition p_right_hind_leg = root.addOrReplaceChild("right_hind_leg",
                CubeListBuilder.create()
                        .texOffs(0, 58).mirror(false).addBox(-3, -3, -4, 6, 11, 8),
                PartPose.offsetAndRotation(-7.5F, 9, 8, 0, 0, 0));
        PartDefinition p_right_hind_shin = p_right_hind_leg.addOrReplaceChild("right_hind_shin",
                CubeListBuilder.create()
                        .texOffs(34, 92).mirror(false).addBox(-2, -1, -2, 4, 8, 4),
                PartPose.offsetAndRotation(0, 7, 0, 0, 0, 0));
        PartDefinition p_right_hind_foot = p_right_hind_shin.addOrReplaceChild("right_hind_foot",
                CubeListBuilder.create()
                        .texOffs(138, 104).mirror(false).addBox(-2.5F, 0, -5, 5, 2, 7)
                        .texOffs(70, 122).mirror(false).addBox(-2.5F, 0.5F, -7, 1, 1, 2)
                        .texOffs(70, 122).mirror(false).addBox(-0.5F, 0.5F, -7, 1, 1, 2)
                        .texOffs(70, 122).mirror(false).addBox(1.5F, 0.5F, -7, 1, 1, 2),
                PartPose.offsetAndRotation(0, 6, 0, 0, 0, 0));
        PartDefinition p_left_front_spur = p_left_front_shin.addOrReplaceChild("left_front_spur",
                CubeListBuilder.create()
                        .texOffs(182, 114).mirror(false).addBox(-0.5F, -1, 0, 1, 1, 4),
                PartPose.offsetAndRotation(0, 0, 2, 0.5F, 0, 0));
        PartDefinition p_right_front_spur = p_right_front_shin.addOrReplaceChild("right_front_spur",
                CubeListBuilder.create()
                        .texOffs(182, 114).mirror(false).addBox(-0.5F, -1, 0, 1, 1, 4),
                PartPose.offsetAndRotation(0, 0, 2, 0.5F, 0, 0));
        PartDefinition p_left_hind_spur = p_left_hind_shin.addOrReplaceChild("left_hind_spur",
                CubeListBuilder.create()
                        .texOffs(182, 114).mirror(false).addBox(-0.5F, -1, 0, 1, 1, 4),
                PartPose.offsetAndRotation(0, 0, 2, 0.5F, 0, 0));
        PartDefinition p_right_hind_spur = p_right_hind_shin.addOrReplaceChild("right_hind_spur",
                CubeListBuilder.create()
                        .texOffs(182, 114).mirror(false).addBox(-0.5F, -1, 0, 1, 1, 4),
                PartPose.offsetAndRotation(0, 0, 2, 0.5F, 0, 0));
        PartDefinition p_tail1 = p_body.addOrReplaceChild("tail1",
                CubeListBuilder.create()
                        .texOffs(192, 0).mirror(false).addBox(-5, -4.5F, 0, 10, 9, 10)
                        .texOffs(50, 92).mirror(false).addBox(-4, 4.5F, 0, 8, 1, 10)
                        .texOffs(164, 114).mirror(false).addBox(-0.5F, -7, 3, 1, 3, 3),
                PartPose.offsetAndRotation(0, -2, 11, 0, 0, 0));
        PartDefinition p_tail2 = p_tail1.addOrReplaceChild("tail2",
                CubeListBuilder.create()
                        .texOffs(66, 58).mirror(false).addBox(-4, -3.5F, 0, 8, 7, 10)
                        .texOffs(86, 92).mirror(false).addBox(-3, 3.5F, 0, 6, 1, 10)
                        .texOffs(164, 114).mirror(false).addBox(-0.5F, -6, 3, 1, 3, 3),
                PartPose.offsetAndRotation(0, 0, 9, 0, 0, 0));
        PartDefinition p_tail3 = p_tail2.addOrReplaceChild("tail3",
                CubeListBuilder.create()
                        .texOffs(136, 58).mirror(false).addBox(-3.5F, -3, 0, 7, 6, 10)
                        .texOffs(118, 92).mirror(false).addBox(-2.5F, 3, 0, 5, 1, 10)
                        .texOffs(164, 114).mirror(false).addBox(-0.5F, -5.5F, 3, 1, 3, 3),
                PartPose.offsetAndRotation(0, 0, 9, 0, 0, 0));
        PartDefinition p_tail4 = p_tail3.addOrReplaceChild("tail4",
                CubeListBuilder.create()
                        .texOffs(30, 77).mirror(false).addBox(-2.5F, -2.5F, 0, 5, 5, 10)
                        .texOffs(148, 92).mirror(false).addBox(-1.5F, 2.5F, 0, 3, 1, 10)
                        .texOffs(164, 114).mirror(false).addBox(-0.5F, -5, 3, 1, 3, 3),
                PartPose.offsetAndRotation(0, 0, 9, 0, 0, 0));
        PartDefinition p_tail5 = p_tail4.addOrReplaceChild("tail5",
                CubeListBuilder.create()
                        .texOffs(116, 77).mirror(false).addBox(-2, -2, 0, 4, 4, 10)
                        .texOffs(174, 92).mirror(false).addBox(-1, 2, 0, 2, 1, 10)
                        .texOffs(164, 114).mirror(false).addBox(-0.5F, -4.5F, 3, 1, 3, 3),
                PartPose.offsetAndRotation(0, 0, 9, 0, 0, 0));
        PartDefinition p_tail6 = p_tail5.addOrReplaceChild("tail6",
                CubeListBuilder.create()
                        .texOffs(192, 77).mirror(false).addBox(-1.5F, -1.5F, 0, 3, 3, 10)
                        .texOffs(220, 92).mirror(false).addBox(-0.5F, 1.5F, 0, 1, 1, 10)
                        .texOffs(164, 114).mirror(false).addBox(-0.5F, -4, 3, 1, 3, 3),
                PartPose.offsetAndRotation(0, 0, 9, 0, 0, 0));
        PartDefinition p_tail_tip = p_tail6.addOrReplaceChild("tail_tip",
                CubeListBuilder.create()
                        .texOffs(60, 77).mirror(false).addBox(-7, 0, -1, 14, 0, 14)
                        .texOffs(218, 77).mirror(false).addBox(-0.5F, -0.5F, 0, 1, 1, 12),
                PartPose.offsetAndRotation(0, 0, 9, 0, 0, 0));
        PartDefinition p_tail4_fins = p_tail4.addOrReplaceChild("tail4_fins",
                CubeListBuilder.create()
                        .texOffs(42, 114).mirror(false).addBox(-7, 0, 0, 5, 0, 7)
                        .texOffs(42, 114).mirror(false).addBox(2, 0, 0, 5, 0, 7),
                PartPose.offsetAndRotation(0, 0, 2, 0, 0, 0));
        PartDefinition p_tail5_fins = p_tail5.addOrReplaceChild("tail5_fins",
                CubeListBuilder.create()
                        .texOffs(42, 114).mirror(false).addBox(-7, 0, 0, 5, 0, 7)
                        .texOffs(42, 114).mirror(false).addBox(2, 0, 0, 5, 0, 7),
                PartPose.offsetAndRotation(0, 0, 2, 0, 0, 0));
        return LayerDefinition.create(mesh, 256, 256);
    }
}

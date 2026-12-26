package com.voley.mixin;

import com.voley.Vulture;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Con un buitre posado, el jugador extiende el brazo para sostenerlo. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin<T extends LivingEntity> {
    @Shadow @Final public ModelPart rightArm;
    @Shadow @Final public ModelPart leftArm;
    @Shadow @Final public ModelPart rightLeg;
    @Shadow @Final public ModelPart leftLeg;

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void voley$falconArm(T entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch,
            CallbackInfo ci) {
        if (!(entity instanceof Player player)) return;
        // Colgado de un buitre: brazos arriba agarrando las patas y piernas sueltas.
        if (player.getVehicle() instanceof Vulture vulture && vulture.carrying()) {
            rightArm.xRot = leftArm.xRot = -3.0f;
            rightArm.yRot = leftArm.yRot = 0;
            rightArm.zRot = -0.1f;
            leftArm.zRot = 0.1f;
            rightLeg.xRot = leftLeg.xRot = 0.1f;
            rightLeg.yRot = leftLeg.yRot = 0;
            return;
        }
        if (!Vulture.onArm(player)) return;
        boolean left = Vulture.arm(player) == HumanoidArm.LEFT;
        ModelPart arm = left ? leftArm : rightArm;
        arm.xRot = -1.5f;
        arm.yRot = left ? -0.5f : 0.5f;
        arm.zRot = 0f;
    }
}

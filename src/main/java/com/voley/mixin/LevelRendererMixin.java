package com.voley.mixin;

import com.voley.Pegasus;
import com.voley.Phoenix;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * El juego no dibuja una entidad (ni su caja) hasta que ha preparado el trozo de mundo donde están sus pies. Volando
 * eso falla a menudo y el fénix o el pegaso desaparecen enteros. Para ellos se responde con una altura fuera del
 * mundo, que se dibuja siempre.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Redirect(method = "renderLevel", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;blockPosition()Lnet/minecraft/core/BlockPos;"))
    private BlockPos voley$alwaysDraw(Entity entity) {
        BlockPos pos = entity.blockPosition();
        if (entity instanceof Phoenix || entity instanceof Pegasus) {
            return new BlockPos(pos.getX(), entity.level().getMaxBuildHeight() + 16, pos.getZ());
        }
        return pos;
    }
}

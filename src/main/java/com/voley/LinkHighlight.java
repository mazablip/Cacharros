package com.voley;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Con un silbato en la mano se marca lo que tiene asociado: el delfín, la red y la pelota brillan; el gorrión
 * también, y alrededor del botón o la palanca se dibuja un marco.
 */
@Environment(EnvType.CLIENT)
public final class LinkHighlight {
    private LinkHighlight() {
    }

    public static boolean glows(Entity entity) {
        var player = Minecraft.getInstance().player;
        if (player == null) return false;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = player.getItemInHand(hand);
            if (held.getItem() instanceof WhistleItem) {
                if (entity instanceof VoleyDolphin && entity.getUUID().equals(WhistleItem.dolphinOf(held))) return true;
                if (entity instanceof NetEntity && entity.getUUID().equals(WhistleItem.netOf(held))) return true;
                if (entity instanceof BallEntity ball && ball.mark() != null && ball.mark().equals(WhistleItem.ballOf(held))) return true;
            } else if (held.getItem() instanceof TubeWhistleItem) {
                if (entity instanceof Sparrow && entity.getUUID().equals(TubeWhistleItem.sparrowOf(held))) return true;
            }
        }
        return false;
    }

    public static void register() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(LinkHighlight::frame);
    }

    /** El botón o la palanca asociados a un silbato de tubo en la mano, o null. */
    public static BlockPos marked() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return null;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack held = mc.player.getItemInHand(hand);
            if (!(held.getItem() instanceof TubeWhistleItem)) continue;
            BlockPos pos = TubeWhistleItem.buttonOf(held);
            if (pos != null && mc.level.dimension().location().toString().equals(Links.data(held).getString("Dimension"))
                    && TubeWhistleItem.presses(mc.level.getBlockState(pos))) {
                return pos;
            }
        }
        return null;
    }

    private static void frame(WorldRenderContext context) {
        BlockPos pos = marked();
        if (pos == null || context.consumers() == null) return;
        Minecraft mc = Minecraft.getInstance();
        VoxelShape shape = mc.level.getBlockState(pos).getShape(mc.level, pos);
        AABB box = (shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds()).inflate(0.03).move(pos);
        Vec3 camera = context.camera().getPosition();
        LevelRenderer.renderLineBox(context.matrixStack(), context.consumers().getBuffer(RenderType.lines()),
                box.move(-camera.x, -camera.y, -camera.z), 1f, 1f, 0.35f, 1f);
    }
}

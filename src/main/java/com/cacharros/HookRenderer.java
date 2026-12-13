package com.cacharros;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class HookRenderer extends EntityRenderer<HookEntity> {
    private static final int SEGMENTS = 24;
    private final ItemRenderer items;

    public HookRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public boolean shouldRender(HookEntity hook, Frustum frustum, double x, double y, double z) {
        return true; // la cuerda se ve aunque la punta quede fuera de pantalla
    }

    @Override
    public void render(HookEntity hook, float yaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        items.renderStatic(new ItemStack(Items.TRIPWIRE_HOOK), ItemDisplayContext.GROUND, light,
                OverlayTexture.NO_OVERLAY, pose, buffers, hook.level(), hook.getId());
        pose.popPose();

        if (hook.level().getEntity(hook.getOwnerId()) instanceof Player player) {
            Vec3 delta = handPosition(player, partialTick).subtract(hook.getPosition(partialTick));
            Vec3 side = delta.cross(new Vec3(0, 1, 0));
            side = side.lengthSqr() < 1.0E-6 ? new Vec3(0.025, 0, 0) : side.normalize().scale(0.025);
            VertexConsumer vertices = buffers.getBuffer(RenderType.leash());
            Matrix4f matrix = pose.last().pose();
            for (int i = 0; i <= SEGMENTS; i++) rope(vertices, matrix, delta, side, i, light);
            for (int i = SEGMENTS; i >= 0; i--) rope(vertices, matrix, delta, new Vec3(0, 0.025, 0), i, light);
        }
        super.render(hook, yaw, partialTick, pose, buffers, light);
    }

    private static void rope(VertexConsumer vertices, Matrix4f matrix, Vec3 delta, Vec3 width, int i, int light) {
        Vec3 p = delta.scale(i / (double) SEGMENTS);
        float shade = i % 2 == 0 ? 1f : 0.7f;
        for (int s = -1; s <= 1; s += 2) {
            vertices.addVertex(matrix, (float) (p.x + width.x * s), (float) (p.y + width.y * s),
                            (float) (p.z + width.z * s))
                    .setColor(0.55f * shade, 0.55f * shade, 0.6f * shade, 1f)
                    .setLight(light);
        }
    }

    private static Vec3 handPosition(Player player, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (player != mc.player || !mc.options.getCameraType().isFirstPerson()) {
            return player.getRopeHoldPosition(partialTick);
        }
        int side = player.getMainArm() == HumanoidArm.RIGHT ? 1 : -1;
        if (!player.getItemInHand(InteractionHand.MAIN_HAND).is(Cacharros.GANCHO)) side = -side;
        Vec3 look = player.getViewVector(partialTick);
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        return player.getEyePosition(partialTick)
                .add(look.scale(0.6)).add(right.scale(0.35 * side)).add(0, -0.25, 0);
    }

    @Override
    public ResourceLocation getTextureLocation(HookEntity hook) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}

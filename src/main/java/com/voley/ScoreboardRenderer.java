package com.voley;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.item.DyeColor;

/** Dibuja las dos puntuaciones sobre la cara delantera. */
public class ScoreboardRenderer implements BlockEntityRenderer<ScoreboardBlockEntity> {
    private final Font font;

    public ScoreboardRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    private void text(PoseStack pose, MultiBufferSource buffers, String text, float cx, float y, int color) {
        font.drawInBatch(text, cx - font.width(text) / 2f, y, color, false, pose.last().pose(), buffers, Font.DisplayMode.NORMAL, 0, 0xF000F0);
    }

    @Override
    public boolean shouldRenderOffScreen(ScoreboardBlockEntity be) {
        // El marcador mide dos bloques: se dibuja aunque solo se vea la mitad derecha.
        return true;
    }

    @Override
    public void render(ScoreboardBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Direction facing = be.getBlockState().getValue(ScoreboardBlock.FACING);
        long time = be.getLevel() == null ? 0 : be.getLevel().getGameTime();
        boolean flash = (time / 5) % 2 == 0;
        pose.pushPose();
        pose.translate(0.5, 0.375, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
        pose.translate(0.5, 0, 0.1875 + 0.003);
        int[] scores = {be.left, be.right};
        int[] colors = {0xFF000000 | Voley.rgb(DyeColor.byId(be.colorL)), 0xFF000000 | Voley.rgb(DyeColor.byId(be.colorR))};
        for (int i = 0; i < 2; i++) {
            pose.pushPose();
            float s = scores[i] >= 10 ? 0.06f : 0.08f;
            pose.scale(s, -s, s);
            int color = (be.winner == i + 1 && flash) ? 0xFFFFFFFF : colors[i];
            text(pose, buffers, String.valueOf(scores[i]), (i == 0 ? -0.5f : 0.5f) / s, -4.5f, color);
            pose.popPose();
        }
        pose.pushPose();
        float m = 0.06f;
        pose.scale(m, -m, m);
        if (be.winner != 0) text(pose, buffers, "*", 0, -4.5f, flash ? 0xFFFFD83D : 0xFFFFFFFF);
        else text(pose, buffers, "-", 0, -4.5f, 0xFF8A93A8);
        pose.popPose();
        pose.pushPose();
        pose.translate(0, -0.27f, 0);
        float t = 0.035f;
        pose.scale(t, -t, t);
        String info = be.target > 0 ? "/" + be.target + (be.winByTwo ? " +2" : "") : "";
        if (!info.isEmpty()) text(pose, buffers, info, 0, -4.5f, 0xFF8A93A8);
        pose.popPose();
        pose.popPose();
    }
}

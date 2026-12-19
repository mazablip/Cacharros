package com.voley;

import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Partículas y avisos al tender una red: anillo en el poste elegido y previsualización hacia donde miras. */
public final class NetEffects {
    private static final Vector3f GREEN = new Vector3f(0.3f, 1f, 0.45f);
    private static final Vector3f RED = new Vector3f(1f, 0.25f, 0.25f);
    private static final Vector3f CYAN = new Vector3f(0.35f, 0.9f, 1f);

    private NetEffects() {
    }

    private static Vector3f rgb(int color) {
        return new Vector3f(((color >> 16) & 255) / 255f, ((color >> 8) & 255) / 255f, (color & 255) / 255f);
    }

    private static DustParticleOptions dust(Vector3f color, float size) {
        return new DustParticleOptions(color, size);
    }

    /** Destello al elegir el primer poste. */
    public static void select(ServerLevel level, BlockPos pos, int color) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 1.1;
        double z = pos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.END_ROD, x, y, z, 14, 0.22, 0.15, 0.22, 0.04);
        level.sendParticles(dust(rgb(color), 1.2f), x, y, z, 12, 0.3, 0.2, 0.3, 0.0);
    }

    /** Estallido a lo largo de la red (al tenderla o al caerse). */
    public static void burst(ServerLevel level, BlockPos a, BlockPos b, int color, double spread, int density) {
        Vec3 from = Vec3.atCenterOf(a).add(0, -0.5, 0);
        Vec3 to = Vec3.atCenterOf(b).add(0, -0.5, 0);
        double length = from.distanceTo(to);
        int steps = (int) Math.max(2, length * 2 * density);
        for (int i = 0; i <= steps; i++) {
            Vec3 p = from.lerp(to, i / (double) steps);
            for (double h : new double[]{0.1, 0.5, 0.95}) {
                level.sendParticles(dust(rgb(color), 1f), p.x, p.y + h, p.z, 1, 0.05 * spread, 0.05, 0.05 * spread, 0);
            }
            if (i % 3 == 0) level.sendParticles(ParticleTypes.END_ROD, p.x, p.y + 0.6, p.z, 1, 0.1, 0.3, 0.1, 0.03);
        }
    }

    private static NetItem heldNet(ServerPlayer player) {
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = player.getItemInHand(hand);
            if (stack.getItem() instanceof NetItem item) return item;
        }
        return null;
    }

    private static void ring(ServerLevel level, ServerPlayer player, BlockPos pos, Vector3f color, long time) {
        double angle = time * 0.35;
        for (int k = 0; k < 3; k++) {
            double a = angle + k * Math.PI * 2 / 3;
            double r = 0.55;
            level.sendParticles(player, dust(color, 1.1f), true, pos.getX() + 0.5 + Math.cos(a) * r,
                    pos.getY() + 1.1 + 0.12 * Math.sin(time * 0.2 + k), pos.getZ() + 0.5 + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
        if (time % 6 == 0) {
            level.sendParticles(player, ParticleTypes.END_ROD, true, pos.getX() + 0.5, pos.getY() + 1.25, pos.getZ() + 0.5, 1, 0.05, 0.1, 0.05, 0.01);
        }
        // Columna de luz sobre el poste, para verlo de lejos.
        if (time % 2 == 0) {
            double h = (time % 20) / 20.0 * 2.5;
            level.sendParticles(player, dust(color, 0.8f), true, pos.getX() + 0.5, pos.getY() + 1.3 + h, pos.getZ() + 0.5, 1, 0.04, 0, 0.04, 0);
        }
    }

    private static void preview(ServerLevel level, ServerPlayer player, BlockPos a, BlockPos b, Vector3f color, long time) {
        Vec3 from = Vec3.atCenterOf(a).add(0, -0.5, 0);
        Vec3 to = Vec3.atCenterOf(b).add(0, -0.5, 0);
        double length = from.distanceTo(to);
        int steps = (int) Math.max(2, length * 2);
        int phase = (int) (time % 3);
        for (int i = 0; i <= steps; i++) {
            if (i % 3 != phase) continue;
            Vec3 p = from.lerp(to, i / (double) steps);
            // borde superior, hilo del medio y base, como una red "fantasma"
            level.sendParticles(player, dust(color, 0.9f), true, p.x, p.y + 1.0, p.z, 1, 0, 0, 0, 0);
            level.sendParticles(player, dust(color, 0.7f), true, p.x, p.y + 0.5, p.z, 1, 0, 0, 0, 0);
            level.sendParticles(player, dust(color, 0.7f), true, p.x, p.y + 0.05, p.z, 1, 0, 0, 0, 0);
            if (i % 6 == phase) {
                for (double h = 0.15; h < 1.0; h += 0.28) {
                    level.sendParticles(player, dust(color, 0.6f), true, p.x, p.y + h, p.z, 1, 0, 0, 0, 0);
                }
            }
        }
    }

    public static void tick(MinecraftServer server) {
        long time = server.getTickCount();
        for (Map.Entry<java.util.UUID, Voley.Selection> entry : Voley.SELECTIONS.entrySet().toArray(new Map.Entry[0])) {
            ServerPlayer player = server.getPlayerList().getPlayer(entry.getKey());
            if (player == null) {
                Voley.SELECTIONS.remove(entry.getKey());
                continue;
            }
            Voley.Selection selection = entry.getValue();
            if (!(player.level() instanceof ServerLevel level) || !level.dimension().equals(selection.level())) continue;
            NetItem item = heldNet(player);
            Vector3f base = item != null ? rgb(Voley.rgb(item.color())) : CYAN;
            ring(level, player, selection.pos(), base, time);
            if (item == null) continue;

            HitResult hit = player.pick(8.0, 0f, false);
            BlockPos target = null;
            if (hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK && NetItem.isPost(level.getBlockState(block.getBlockPos()))) {
                target = block.getBlockPos();
            }
            if (target == null) {
                if (time % 20 == 0) {
                    player.displayClientMessage(Component.translatable("message.voley.apunta").withStyle(ChatFormatting.AQUA), true);
                }
                continue;
            }
            NetItem.Check result = NetItem.check(selection.pos(), target);
            if (result == NetItem.Check.SAME) {
                if (time % 20 == 0) {
                    player.displayClientMessage(Component.translatable("message.voley.cancelar").withStyle(ChatFormatting.YELLOW), true);
                }
                continue;
            }
            boolean ok = result == NetItem.Check.OK;
            Vector3f color = ok ? GREEN : RED;
            ring(level, player, target, color, time + 7);
            if (ok) {
                preview(level, player, selection.pos(), target, color, time);
                if (time % 10 == 0) {
                    int length = Math.abs(selection.pos().getX() - target.getX()) + Math.abs(selection.pos().getZ() - target.getZ());
                    player.displayClientMessage(Component.translatable("message.voley.listo", length).withStyle(ChatFormatting.GREEN), true);
                }
            } else {
                // Línea roja entrecortada hasta el poste, para ver qué falla.
                if (time % 4 == 0) {
                    Vec3 from = Vec3.atCenterOf(selection.pos()).add(0, 0.55, 0);
                    Vec3 to = Vec3.atCenterOf(target).add(0, 0.55, 0);
                    int steps = (int) Math.max(2, from.distanceTo(to) * 2);
                    for (int i = 0; i <= steps; i += 2) {
                        Vec3 p = from.lerp(to, i / (double) steps);
                        level.sendParticles(player, dust(RED, 0.6f), true, p.x, p.y, p.z, 1, 0, 0, 0, 0);
                    }
                }
                if (time % 10 == 0) {
                    String key = result == NetItem.Check.ALIGN ? "alineadas" : result == NetItem.Check.NEAR ? "cerca" : "lejos";
                    player.displayClientMessage(Component.translatable("message.voley." + key).withStyle(ChatFormatting.RED), true);
                }
            }
        }
    }
}

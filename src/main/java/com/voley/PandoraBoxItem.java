package com.voley;

import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

/** La guía del mod. Clic derecho la abre; clic en una criatura del mod abre su ficha. */
public class PandoraBoxItem extends Item {
    /** Abre la pantalla (la pone el cliente). El argumento es la criatura pulsada, o null. */
    public static Consumer<EntityType<?>> open = mob -> {
    };

    public PandoraBoxItem() {
        super(new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) open.accept(null);
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (Guide.find(target.getType()) == null) return InteractionResult.PASS;
        if (player.level().isClientSide) open.accept(target.getType());
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.voley.pandora_box.ayuda").withStyle(ChatFormatting.GRAY));
    }
}

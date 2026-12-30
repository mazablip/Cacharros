package com.voley;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;

/**
 * Editor de genes (solo creativo): clic derecho a un pegaso abre un menú para cambiar estadísticas y colores; a un
 * fénix, su aspecto.
 */
public class GeneEditorItem extends Item {
    public GeneEditorItem() {
        super(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (!Voley.SHIFT.getAsBoolean()) {
            lines.add(Component.translatable("item.voley.shift").withStyle(ChatFormatting.DARK_GRAY));
            return;
        }
        lines.add(Component.translatable("item.voley.gene_editor.ayuda1").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.voley.gene_editor.ayuda2").withStyle(ChatFormatting.DARK_PURPLE));
    }

    /** Valores que el menú comparte con el cliente: 4 colores, 4 estadísticas y el id de la entidad. */
    static ContainerData dataFor(Pegasus pegasus) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index < 4) return pegasus.color(index);
                if (index < 8) return pegasus.stat(index - 4);
                if (index == 9) return pegasus.wingType();
                if (index == 10) return pegasus.skin();
                return pegasus.getId();
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return PegasusEditorMenu.COUNT;
            }
        };
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
        if (!(target instanceof Pegasus || target instanceof Phoenix)) return InteractionResult.PASS;
        if (player.level().isClientSide) return InteractionResult.SUCCESS;
        if (!player.getAbilities().instabuild) {
            player.displayClientMessage(Component.translatable("message.voley.editor.creativo").withStyle(ChatFormatting.RED), true);
            return InteractionResult.SUCCESS;
        }
        if (target instanceof Phoenix phoenix) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new PhoenixSkinMenu(id, inventory, phoenix),
                    Component.translatable("container.voley.phoenix_editor")));
        } else if (target instanceof Pegasus pegasus) {
            player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new PegasusEditorMenu(id, inventory, pegasus),
                    Component.translatable("container.voley.pegasus_editor")));
        }
        return InteractionResult.SUCCESS;
    }
}

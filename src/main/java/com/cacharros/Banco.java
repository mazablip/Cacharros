package com.cacharros;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;

/** Banco de reparación: repara cualquier objeto con su material, o con chispas y esencias, sin XP. */
public final class Banco {
    public static final Block BLOCK = Registry.register(BuiltInRegistries.BLOCK, Cacharros.id("banco"),
            new BancoBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(3.5f)
                    .sound(SoundType.ANVIL).lightLevel(state -> 5)));
    public static final Item ITEM = Registry.register(BuiltInRegistries.ITEM, Cacharros.id("banco"),
            new BlockItem(BLOCK, new Item.Properties().rarity(Rarity.UNCOMMON)));
    public static final MenuType<BancoMenu> MENU = Registry.register(BuiltInRegistries.MENU, Cacharros.id("banco"),
            new MenuType<>(BancoMenu::new, FeatureFlags.VANILLA_SET));

    static void init() {
    }

    public static MenuProvider provider(Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) ->
                new BancoMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
                Component.translatable("container.cacharros.banco"));
    }

    private static final class BancoBlock extends Block {
        BancoBlock(Properties properties) {
            super(properties);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                                   BlockHitResult hit) {
            if (!level.isClientSide) player.openMenu(provider(level, pos));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}

package com.shootingstar;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class StellarRemoteItem extends Item {
    public static final String KEY_NAME = "key.shootingstar.open_remote";

    public StellarRemoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.shootingstar.stellar_remote.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.shootingstar.stellar_remote.hint", Component.keybind(KEY_NAME))
                .withStyle(ChatFormatting.GOLD));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("msg.shootingstar.press_key", Component.keybind(KEY_NAME))
                    .withStyle(ChatFormatting.GOLD), true);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    /** True if the player holds a Stellar Remote in either hand. */
    public static boolean isHolding(Player player) {
        Item item = ShootingStarMod.STELLAR_REMOTE.get();
        return player.getMainHandItem().is(item) || player.getOffhandItem().is(item);
    }
}

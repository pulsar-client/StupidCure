package com.stupidcure;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class UltimateCureItem extends LoreItem {
    public UltimateCureItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            sp.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160, 0));
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 2));
            sp.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 160, 0));
            sp.server.getPlayerList().broadcastSystemMessage(
                    Component.translatable("message.stupidcure.warning_label", sp.getDisplayName()), false);
            sp.getCooldowns().addCooldown(this, 200);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}

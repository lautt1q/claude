package com.sonriente.item;

import com.sonriente.entity.SonrienteEntity;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Rosario.
 * Pasivo: si lo llevas en la mano, la criatura no puede acercarse (la repele y la quema).
 * Click derecho = oracion: paraliza a todas las criaturas en 20 bloques por 10 s y te da resistencia.
 */
public class RosaryItem extends Item {
    public RosaryItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            for (SonrienteEntity s : sl.getEntitiesOfClass(SonrienteEntity.class, player.getBoundingBox().inflate(20.0D))) {
                s.stun(200);
            }
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0D, player.getZ(), 50, 1.2D, 1.0D, 1.2D, 0.05D);
            sl.playSound(null, player.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 2.0F, 0.7F);
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
        }
        player.getCooldowns().addCooldown(this, 400);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}

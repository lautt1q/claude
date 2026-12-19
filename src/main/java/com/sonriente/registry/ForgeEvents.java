package com.sonriente.registry;

import com.sonriente.SonrienteMod;
import com.sonriente.entity.SonrienteEntity;
import com.sonriente.network.ModNetwork;
import com.sonriente.network.ScarePacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.PacketDistributor;

@Mod.EventBusSubscriber(modid = SonrienteMod.MODID)
public class ForgeEvents {

    /** Si la criatura te mata: corta todo el audio, grito brutal y jumpscare a pantalla completa. */
    @SubscribeEvent
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp && e.getSource().getEntity() instanceof SonrienteEntity) {
            sp.connection.send(new ClientboundStopSoundPacket(null, null));
            sp.playNotifySound(ModSounds.DEATH_SCREAM.get(), SoundSource.MASTER, 1.0F, 1.0F);
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), new ScarePacket(120, true));
        }
    }
}

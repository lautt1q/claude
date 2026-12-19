package com.sonriente.registry;

import com.sonriente.SonrienteMod;
import com.sonriente.entity.SonrienteEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, SonrienteMod.MODID);

    public static final RegistryObject<EntityType<SonrienteEntity>> SONRIENTE = ENTITIES.register("sonriente",
            () -> EntityType.Builder.of(SonrienteEntity::new, MobCategory.MONSTER)
                    .sized(0.7F, 2.8F)
                    .clientTrackingRange(10)
                    .build("sonriente"));
}

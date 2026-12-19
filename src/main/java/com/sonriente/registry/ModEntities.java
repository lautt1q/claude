package com.sonriente.registry;

import com.sonriente.SonrienteMod;
import com.sonriente.entity.HolyWaterProjectile;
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
                    .sized(0.9F, 3.2F)
                    .clientTrackingRange(10)
                    .build("sonriente"));

    public static final RegistryObject<EntityType<HolyWaterProjectile>> HOLY_WATER = ENTITIES.register("holy_water",
            () -> EntityType.Builder.<HolyWaterProjectile>of(HolyWaterProjectile::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("holy_water"));
}

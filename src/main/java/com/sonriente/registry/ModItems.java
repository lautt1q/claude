package com.sonriente.registry;

import com.sonriente.SonrienteMod;
import com.sonriente.item.HolyWaterItem;
import com.sonriente.item.RosaryItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SonrienteMod.MODID);

    public static final RegistryObject<Item> SONRIENTE_SPAWN_EGG = ITEMS.register("sonriente_spawn_egg",
            () -> new ForgeSpawnEggItem(ModEntities.SONRIENTE, 0x0B0B0E, 0x8A1A1E, new Item.Properties()));

    public static final RegistryObject<Item> HOLY_WATER = ITEMS.register("holy_water",
            () -> new HolyWaterItem(new Item.Properties().stacksTo(16)));

    public static final RegistryObject<Item> ROSARY = ITEMS.register("rosary",
            () -> new RosaryItem(new Item.Properties().durability(24)));
}

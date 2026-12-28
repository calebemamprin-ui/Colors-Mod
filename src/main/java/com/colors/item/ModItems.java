package com.colors.item;

import com.colors.ColorsMod;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, ColorsMod.MODID);

    public static final RegistryObject<Item> RED_SWORD = ITEMS.register("red_sword",
            () -> new RedSwordItem(new Item.Properties().stacksTo(1).fireResistant()));

    public static final RegistryObject<Item> BLUE_GUN = ITEMS.register("blue_gun",
            () -> new BlueGunItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> GREEN_AXE = ITEMS.register("green_axe",
            () -> new GreenAxeItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> RED_SHIELD = ITEMS.register("red_shield",
            () -> new RedShieldItem(new Item.Properties().stacksTo(1).fireResistant()));
}

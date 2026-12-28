package com.colors.item;

import com.colors.ColorsMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ColorsMod.MODID);

    public static final RegistryObject<CreativeModeTab> COLORS_TAB = TABS.register("colors",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.colors"))
                    .icon(() -> new ItemStack(ModItems.RED_SWORD.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.RED_SWORD.get());
                        output.accept(ModItems.RED_SHIELD.get());
                        output.accept(ModItems.BLUE_GUN.get());
                        output.accept(ModItems.GREEN_AXE.get());
                    })
                    .build());
}

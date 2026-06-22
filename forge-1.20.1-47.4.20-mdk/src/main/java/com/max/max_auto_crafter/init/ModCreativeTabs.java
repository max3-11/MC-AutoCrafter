package com.max.max_auto_crafter.init;

import com.max.max_auto_crafter.MaxAutoCrafterMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;
public class ModCreativeTabs {
    // 创建一个专门存放物品的延时注册
    public static final  DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MaxAutoCrafterMod.MODID);

    // 注册一个名为max_auto_crafter_tab的物品栏
    public static final RegistryObject<CreativeModeTab> AUTO_CRAFTER_TAB = CREATIVE_MODE_TABS.register("max_auto_crafter_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("creativetab.max_auto_crafter_tab"))
                    .icon(() -> new ItemStack(ModItems.CRAFTING_FURNACE.get()))
                    .displayItems((parameters, output) -> {
                        // 在这里放入合成台方块
                        output.accept(ModItems.CRAFTING_FURNACE.get());
                    }).build());
}

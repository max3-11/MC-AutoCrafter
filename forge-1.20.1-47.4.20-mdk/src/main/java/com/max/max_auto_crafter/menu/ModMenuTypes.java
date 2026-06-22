package com.max.max_auto_crafter.menu;

import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModMenuTypes {
    // 1. 创建菜单类型的专属注册表
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, "max_auto_crafter");

    // 2. 注册我们的 CraftingFurnaceMenu
    public static final RegistryObject<MenuType<CraftingFurnaceMenu>> CRAFTING_FURNACE_MENU =
            MENUS.register("crafting_furnace_menu",
                    // 使用 Forge 提供的扩展方法来创建带有网络数据的菜单
                    () -> IForgeMenuType.create(CraftingFurnaceMenu::new));

    // 3. 提供给主类的注册方法
    public static void register(IEventBus eventBus) {
        MENUS.register(eventBus);
    }
}
package com.max.max_auto_crafter;

import com.max.max_auto_crafter.blockentity.ModBlockEntities;
import com.max.max_auto_crafter.menu.ModMenuTypes;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

// 引入我们自己写的注册表
import com.max.max_auto_crafter.init.ModBlocks;
import com.max.max_auto_crafter.init.ModItems;
import com.max.max_auto_crafter.init.ModCreativeTabs;

import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraft.client.gui.screens.MenuScreens;
import com.max.max_auto_crafter.screen.CraftingFurnaceScreen;

@Mod(MaxAutoCrafterMod.MODID)
public class MaxAutoCrafterMod {

    // 模组的全局身份证
    public static final String MODID = "max_auto_crafter";
    // 日志记录器
    private static final Logger LOGGER = LogUtils.getLogger();

    // 模组构造函数（引擎点火器）
    public MaxAutoCrafterMod(FMLJavaModLoadingContext context) {
        // 获取模组专用的事件总线
        IEventBus modEventBus = context.getModEventBus();

        // 1. 注册方块
        ModBlocks.BLOCKS.register(modEventBus);

        // 2. 注册物品
        ModItems.ITEMS.register(modEventBus);

        // 3. 注册物品栏
        ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);

        // 4. 把大脑和菜单的注册表也加进 Forge 的启动总线里！
        ModBlockEntities.register(modEventBus);
        ModMenuTypes.register(modEventBus);

        // 监听客户端专用的启动事件
        modEventBus.addListener(this::clientSetup);

        // 在控制台打印一条绿色的启动成功信息
        LOGGER.info("最大化自动合成工作台 (Max Auto Crafter) - 底层引擎点火成功！");
    }

    // 这个方法只会在玩家打开游戏客户端时执行！
    private void clientSetup(final FMLClientSetupEvent event) {
        // 把“物流大网(Menu)”和“显示器(Screen)”连上数据线
        MenuScreens.register(ModMenuTypes.CRAFTING_FURNACE_MENU.get(), CraftingFurnaceScreen::new);
    }
}
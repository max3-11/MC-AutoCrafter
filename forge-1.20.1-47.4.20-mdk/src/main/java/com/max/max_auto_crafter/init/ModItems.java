package com.max.max_auto_crafter.init;

import com.max.max_auto_crafter.MaxAutoCrafterMod;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 模组物品注册表类 (Item Registry)
 * 负责管理所有普通物品以及方块的物品形态 (BlockItem)。
 */
public class ModItems {

    /**
     * 物品延迟注册总线
     */
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MaxAutoCrafterMod.MODID);

    /**
     * 自动合成熔炉 - 物品形态 (BlockItem)
     * <p>
     * 核心逻辑：获取在 ModBlocks 中注册的方块实例，将其包装为可以在背包中存放的 Item。
     */

    public static final RegistryObject<Item> CRAFTING_FURNACE = ITEMS.register("crafting_furnace",
            // 此处通过.get()获得真正的方块
            () -> new BlockItem(ModBlocks.CRAFTING_FURNACE.get(), new Item.Properties()));
}

package com.max.max_auto_crafter.blockentity;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
// 注意：这里需要导入你之前写的方块类，比如 ModBlocks
import com.max.max_auto_crafter.init.ModBlocks;

public class ModBlockEntities {
    // 1. 创建方块实体的专属注册表
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, "max_auto_crafter");

    // 2. 注册我们的 CraftingFurnaceBlockEntity
    public static final RegistryObject<BlockEntityType<CraftingFurnaceBlockEntity>> CRAFTING_FURNACE_BE =
            BLOCK_ENTITIES.register("crafting_furnace_be",
                    // ⚠️ 注意：这里的 ModBlocks.CRAFTING_FURNACE.get() 必须改成你实际注册的那个方块变量名！
                    () -> BlockEntityType.Builder.of(CraftingFurnaceBlockEntity::new,
                            ModBlocks.CRAFTING_FURNACE.get()).build(null));

    // 3. 提供给主类的注册方法
    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
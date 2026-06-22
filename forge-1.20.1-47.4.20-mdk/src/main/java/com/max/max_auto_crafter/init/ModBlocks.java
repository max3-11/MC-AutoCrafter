package com.max.max_auto_crafter.init;

import com.max.max_auto_crafter.MaxAutoCrafterMod;
import com.max.max_auto_crafter.block.CraftingFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * 模组方块注册表类 (Block Registry)
 * 负责集中管理并向 Forge 事件总线延迟注册所有自定义方块。
 */
public class ModBlocks {
    /**
     * 方块延迟注册总线 (Deferred Register for Blocks)
     * 绑定原版方块注册表实例与当前模组的命名空间 (Namespace)。
     */
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS,MaxAutoCrafterMod.MODID);

    /**
     * 自动合成熔炉方块 (Crafting Furnace Block)
     * <p>
     * 使用 RegistryObject 包装以实现懒加载 (Lazy Initialization)。
     * 方块属性：
     * - 材质基底：石头 (STONE)
     * - 方块硬度：3.5f (与原版熔炉一致)
     * - 挖掘限制：需要对应的采集工具（镐）才能掉落自身
     */

    public static final RegistryObject<Block> CRAFTING_FURNACE = BLOCKS.register("crafting_furnace",
            () -> new CraftingFurnaceBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .strength(3.5f)
                    .requiresCorrectToolForDrops()));
}

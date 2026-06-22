package com.max.max_auto_crafter.block;

import com.max.max_auto_crafter.blockentity.CraftingFurnaceBlockEntity;
import com.max.max_auto_crafter.blockentity.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;

// 继承 BaseEntityBlock，告诉游戏这不再是一块死石头，而是带大脑的机器
public class CraftingFurnaceBlock extends BaseEntityBlock {

    public CraftingFurnaceBlock(Properties properties) {
        super(properties);
    }

    // 1. 灵魂绑定：告诉游戏，把我们写的那个“机器大脑”塞进这个方块里
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new CraftingFurnaceBlockEntity(pos, state);
    }

    // 2. 安装门铃：当玩家右键点击这个方块时，执行以下逻辑
    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        // 必须在服务端执行界面打开逻辑
        if (!level.isClientSide()) {
            BlockEntity entity = level.getBlockEntity(pos);
            if (entity instanceof CraftingFurnaceBlockEntity) {
                // 通过 Forge 的网络钩子，向客户端发送打开界面的指令！
                NetworkHooks.openScreen(((ServerPlayer) player), (CraftingFurnaceBlockEntity) entity, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    // 3. 视觉修复：BaseEntityBlock 默认是透明的，必须重写这个方法，方块才会有正常的模型
    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    // 4. 防熊孩子机制：如果玩家拿镐子把方块敲碎了，要把里面的物品全爆出来，不能吞东西！
    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (state.getBlock() != newState.getBlock()) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof CraftingFurnaceBlockEntity) {
                // 原版自带的一键爆装备神技
                Containers.dropContents(level, pos, (CraftingFurnaceBlockEntity) blockEntity);
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }

    // 激活心跳：告诉游戏引擎，每 1/20 秒来调用一次我们写的 tick 方法
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        if (level.isClientSide()) {
            return null; // 客户端不需要跑运算
        }

        // 把引擎引擎的回调，转接到我们刚才写的 CraftingFurnaceBlockEntity.tick 上
        return createTickerHelper(type, ModBlockEntities.CRAFTING_FURNACE_BE.get(),
                (pLevel, pPos, pState, pBlockEntity) -> pBlockEntity.tick(pLevel, pPos, pState));
    }
}
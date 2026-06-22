package com.max.max_auto_crafter.menu;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.network.FriendlyByteBuf;

public class CraftingFurnaceMenu extends AbstractContainerMenu {
    private final Container container;
    private final ContainerData data;

    // ================= 1. 客户端构造函数 (玩家刚打开界面时调用) =================
    // 当客户端还没拿到服务端的真实方块数据时，先用一个空的 SimpleContainer 垫着，防止崩溃
    public CraftingFurnaceMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(20), new SimpleContainerData(2));
    }

    // ================= 1.5 专门给 Forge 网络注册表用的构造函数 =================
    // 当服务端要求打开界面时，Forge 会调用这个方法，并可能带上 extraData 数据包
    public CraftingFurnaceMenu(int containerId, Inventory playerInventory, FriendlyByteBuf extraData) {
        this(containerId, playerInventory); // 直接转交给我们之前写的 2 参数构造函数
    }

    // ================= 2. 服务端构造函数 (真实的物流核心) =================
    public CraftingFurnaceMenu(int containerId, Inventory playerInventory, Container container, ContainerData data) {
        // ⚠️ 极其重要：第一个参数暂时写 null，因为我们还没写注册表。
        // 等下一节我们写了 ModMenuTypes 后，要回来把它改掉！
        super(ModMenuTypes.CRAFTING_FURNACE_MENU.get(), containerId);

        checkContainerSize(container, 20); // 严谨的防崩溃检查：必须是 19 个格子
        checkContainerDataCount(data, 2);  // 进度条数据必须是 2 个

        this.container = container;
        this.data = data;
        container.startOpen(playerInventory.player); // 告诉方块“有人打开你了”

        // 【槽位绑定核心区域：定义每个格子在屏幕上的 XY 坐标】

        // 1. 绑定：9个输入槽 (3x3 网格) -> 索引 0 到 8
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 3; ++col) {
                this.addSlot(new Slot(container, col + row * 3, 30 + col * 18, 17 + row * 18){
                    @Override
                    public boolean mayPlace(ItemStack stack) {
                        // 永远返回 false！玩家鼠标和外部漏斗绝对塞不进东西！
                        // 只有机器大脑 (BlockEntity) 的内部代码才有权限操作这里
                        return false;
                    }
                });

            }
        }

        // 2. 绑定：1个输出槽 -> 索引 9
        this.addSlot(new Slot(container, 9, 124, 35));

        // 3. 绑定：9个储存槽 (水平排成一排) -> 索引 10 到 18
        for (int i = 0; i < 9; ++i) {
            // Y 坐标 70 只是暂定，后面画 UI 贴图时可以随时修改
            this.addSlot(new Slot(container, 10 + i, 8 + i * 18, 78));
        }

        // 5. 绑定：全新增设的第 20 个槽位——“配方模板槽” (Index 19)
        this.addSlot(new Slot(container, 19, 7, 36) {
            @Override
            public int getMaxStackSize() {
                // 核心优化：强制这个格子最多只能容纳 1 个物品！
                // 当玩家拿着一组物品右键或左键点击时，引擎会自动只剥离 1 个放进去，剩下的保留在玩家鼠标上。
                return 1;
            }
        });

        // 4. 绑定：玩家自己的 36 个背包格子
        // (1) 玩家主背包 (3x9)
        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 102 + row * 18));
            }
        }
        // (2) 玩家底部的快捷栏 (1x9)
        for (int i = 0; i < 9; ++i) {
            this.addSlot(new Slot(playerInventory, i, 8 + i * 18, 160));
        }



        // 绑定对讲机：开始同步进度条数据
        this.addDataSlots(data);
    }

    // ================= 3. 基础安全检查与交互逻辑 =================
    @Override
    public boolean stillValid(Player player) {
        return this.container.stillValid(player); // 距离检测：走太远会自动关闭界面
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        this.container.stopOpen(player); // 告诉方块“玩家关掉界面了”
    }

    // ================= Shift 快捷移动物品的终极路由逻辑 =================
    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack resultStack = ItemStack.EMPTY;
        Slot slot = this.slots.get(index); // 获取玩家按 Shift 点击的那个格子

        // 如果这个格子存在，并且里面确实有物品
        if (slot != null && slot.hasItem()) {
            ItemStack stackInSlot = slot.getItem();
            resultStack = stackInSlot.copy(); // 备份一份，用于最后对比数量有没有变化

            // ---------------- 场景 1：玩家点击的是机器内部的格子 (0 到 19) ----------------
            if (index < 20) {
                // 目标：将物品从机器里，转移到玩家的背包或快捷栏 (索引 20 到 55)
                // 最后的 true 代表“倒序填充”（优先填满屏幕最下方的快捷栏），这是纯正的原版手感！
                if (!this.moveItemStackTo(stackInSlot, 20, 56, true)) {
                    return ItemStack.EMPTY; // 如果玩家背包也满了，就不动
                }
                slot.onQuickCraft(stackInSlot, resultStack); // 触发可能的合成事件
            }
            // ---------------- 场景 2：玩家点击的是自己背包/快捷栏里的物品 (20 到 55) ----------------
            else {
                // 🌟 核心路由 A：优先尝试飞进机器的储物槽 (索引 10 到 18)
                // 注意：这里故意避开了 19 号模板槽，防止玩家手滑把配方图纸给弄乱了！
                if (!this.moveItemStackTo(stackInSlot, 10, 19, false)) {

                    // 🌟 核心路由 B (兜底机制)：如果机器满了塞不进去，就在主背包和快捷栏之间互传
                    if (index < 47) {
                        // 点的是主背包，就飞去快捷栏 (47 到 55)
                        if (!this.moveItemStackTo(stackInSlot, 47, 56, false)) {
                            return ItemStack.EMPTY;
                        }
                    } else if (index >= 47 && index < 56) {
                        // 点的是快捷栏，就飞回主背包 (20 到 46)
                        if (!this.moveItemStackTo(stackInSlot, 20, 47, false)) {
                            return ItemStack.EMPTY;
                        }
                    }
                }
            }

            // ---------------- 善后处理：更新原格子的状态 ----------------
            if (stackInSlot.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY); // 如果东西全飞走了，把原来的格子彻底设为空气
            } else {
                slot.setChanged(); // 如果只飞走了一部分（比如机器只剩2个空位），刷新格子显示
            }

            // 如果折腾了一顿，发现物品数量根本没变（说明哪都塞不进去），直接终止
            if (stackInSlot.getCount() == resultStack.getCount()) {
                return ItemStack.EMPTY;
            }

            slot.onTake(player, stackInSlot);
        }

        return resultStack;
    }

    // ================= UI 动画辅助方法 =================
    // 计算当前进度条应该画多少个像素宽 (0 到 24 像素)
    public int getScaledProgress() {
        int progress = this.data.get(0);      // 当前进度
        int maxProgress = this.data.get(1);   // 总所需时间 (默认是 100)
        int arrowPixelWidth = 24;             // 我们的箭头贴图的完整宽度是 24 像素

        // 防止除以 0 导致崩溃的严谨检查
        if (maxProgress == 0 || progress == 0) {
            return 0;
        }

        // 数学比例转换：当前进度 * 箭头总宽 / 总时间
        return progress * arrowPixelWidth / maxProgress;
    }
}
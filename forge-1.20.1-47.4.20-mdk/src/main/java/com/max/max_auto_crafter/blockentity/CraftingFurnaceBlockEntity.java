package com.max.max_auto_crafter.blockentity;

import com.max.max_auto_crafter.menu.CraftingFurnaceMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.SimpleContainer;
import java.util.Optional;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

public class CraftingFurnaceBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {

    // 1. 定义 20 个物品槽位 (9输入 + 1输出 + 9储存 + 1模板)
    private NonNullList<ItemStack> items = NonNullList.withSize(20, ItemStack.EMPTY);

    // 2. 进度条核心数据
    public int craftingProgress = 0;
    public int craftingTotalTime = 100; // 默认合成所需时间 (100 Ticks = 5秒)

    // 🌟 Forge 物流包裹器：它会自动读取咱们写的 getSlotsForFace 等规则，生成 6 个方向的智能接口
    private final LazyOptional<? extends IItemHandler>[] handlers = SidedInvWrapper.create(this, Direction.values());

    // 3. 数据同步器：负责把服务端的进度数字“实时直播”给客户端画面
    protected final ContainerData dataAccess = new ContainerData() {
        @Override
        public int get(int index) {
            return switch (index) {
                case 0 -> CraftingFurnaceBlockEntity.this.craftingProgress;
                case 1 -> CraftingFurnaceBlockEntity.this.craftingTotalTime;
                default -> 0;
            };
        }

        @Override
        public void set(int index, int value) {
            switch (index) {
                case 0 -> CraftingFurnaceBlockEntity.this.craftingProgress = value;
                case 1 -> CraftingFurnaceBlockEntity.this.craftingTotalTime = value;
            }
        }

        @Override
        public int getCount() {
            return 2; // 我们有 2 个变量需要同步
        }
    };

    // 4. 构造函数
    public CraftingFurnaceBlockEntity(BlockPos pos, BlockState state) {
        // ⚠️ 注意：这里会爆红，因为我们还没去注册表里给它“上户口”，下一步搞定
        super(ModBlockEntities.CRAFTING_FURNACE_BE.get(), pos, state);
    }

    // ================= NBT 持久化 (存读档不丢数据) =================
    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        // 保存 19 个格子的物品
        ContainerHelper.saveAllItems(tag, this.items);
        // 保存进度条数据
        tag.putInt("CraftingProgress", this.craftingProgress);
        tag.putInt("CraftingTotalTime", this.craftingTotalTime);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.items = NonNullList.withSize(this.getContainerSize(), ItemStack.EMPTY);
        // 读取 19 个格子的物品
        ContainerHelper.loadAllItems(tag, this.items);
        // 读取进度条数据
        this.craftingProgress = tag.getInt("CraftingProgress");
        this.craftingTotalTime = tag.getInt("CraftingTotalTime");
    }

    // ================= Container 接口必须实现的基础物流规则 =================
    @Override
    public int getContainerSize() {
        return 20; // 告诉游戏我们有 20 个格子
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack itemstack : this.items) {
            if (!itemstack.isEmpty()) return false;
        }
        return true;
    }

    @Override
    public ItemStack getItem(int index) {
        return this.items.get(index);
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        ItemStack result = ContainerHelper.removeItem(this.items, index, count);
        if (!result.isEmpty()) this.setChanged(); // 触发脏标记
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        return ContainerHelper.takeItem(this.items, index);
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        this.items.set(index, stack);
        if (stack.getCount() > this.getMaxStackSize()) {
            stack.setCount(this.getMaxStackSize());
        }
        this.setChanged(); // 触发脏标记
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        this.items.clear();
    }

    // ================= GUI 与名字 =================
    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.max_auto_crafter.crafting_furnace");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory player) {
        // 我们之后写了 Menu 菜单再回来填这里
        return new CraftingFurnaceMenu(id, player, this, this.dataAccess);
    }

    // ================= 核心逻辑：每一 Tick (1/20秒) 执行一次 =================
    public void tick(Level level, BlockPos pos, BlockState state) {
        if (level.isClientSide()) return;

        boolean isDirty = false;
        ItemStack template = this.items.get(19); // 获取第 20 格的模板

        // 🚨 工业铁律：没有模板，全厂停机！
        if (template.isEmpty()) {
            // 如果跑到一半拔了模板，进度清零
            if (this.craftingProgress > 0) {
                resetProgress();
                isDirty = true;
            }
            // 机器急停，把九宫格里正在加工的材料退回下方的储物槽
            for (int i = 0; i < 9; i++) {
                if (!this.items.get(i).isEmpty()) {
                    backToStorage(i);
                    isDirty = true;
                }
            }
            if (isDirty) setChanged(level, pos, state);
            return; // 结束运算，不再合成
        }

        // 🤖 智能机械臂：只要有模板，就尝试从储物槽抽取物资，补满九宫格
        if (autoFillGridFromTemplate(template)) {
            isDirty = true;
        }

        // ⚙️ 质检与压制：检查现在的九宫格是否符合配方
        if (hasRecipe()) {
            this.craftingProgress++;
            isDirty = true;

            if (this.craftingProgress >= this.craftingTotalTime) {
                craftItem(); // 我们之前写的完美原子消耗法
                resetProgress();
            }
        } else {
            // 物资短缺或者配方不对，读条中断
            if (this.craftingProgress > 0) {
                resetProgress();
                isDirty = true;
            }
        }

        if (isDirty) setChanged(level, pos, state);
    }

    // ================= 自动化辅助 1：智能抓取算法 =================
    // ================= 自动化辅助 1：智能抓取算法 (防崩溃装甲版) =================
    // ================= 自动化辅助 1：智能抓取算法 (真·3x3空间映射版) =================
    private boolean autoFillGridFromTemplate(ItemStack templateItem) {
        boolean changed = false;

        // 1. 高级安全查询配方 (软隔离版：完美兼容拔刀剑等 NBT 配方)
        CraftingRecipe targetRecipe = null;
        for (CraftingRecipe recipe : this.level.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING)) {
            try {
                // 🌟 删掉了原来的 if (recipe.isSpecial()) continue;
                // 我们现在允许机器去尝试读取动态配方的产物

                ItemStack recipeResult = recipe.getResultItem(this.level.registryAccess());

                // 使用 isSameItem (只比对物品ID，忽略NBT)
                // 这样哪怕拔刀剑配方返回的是“白板刀”，只要模板也是这把刀，就能配对成功！
                if (ItemStack.isSameItem(recipeResult, templateItem)) {
                    targetRecipe = recipe;
                    break;
                }
            } catch (Exception e) {
                // 🛡️ 软兜底：如果原版染色配方或其他毒瘤模组在这里抛出崩溃报错，
                // catch 会默默吃掉这个异常，假装无事发生，继续看下一个配方。
            }
        }

        if (targetRecipe != null) {
            NonNullList<Ingredient> ingredients = targetRecipe.getIngredients();

            // 🌟 核心升级：将紧凑的材料列表，精准还原到 3x3 (9格) 的坐标系中
            Ingredient[] mappedIngredients = new Ingredient[9];
            for (int i = 0; i < 9; i++) mappedIngredients[i] = Ingredient.EMPTY; // 先全部填成空气

            // 如果是有序配方，按真实的宽高进行二维到一维的映射转换
            if (targetRecipe instanceof ShapedRecipe shapedRecipe) {
                int width = shapedRecipe.getWidth();
                int height = shapedRecipe.getHeight();
                for (int y = 0; y < height; y++) {
                    for (int x = 0; x < width; x++) {
                        int recipeIndex = x + y * width; // 压缩表里的真实索引
                        int gridIndex = x + y * 3;       // 咱们机器九宫格里的真实索引
                        if (recipeIndex < ingredients.size()) {
                            mappedIngredients[gridIndex] = ingredients.get(recipeIndex);
                        }
                    }
                }
            } else {
                // 如果是无序配方 (ShapelessRecipe)，位置无所谓，按顺序填入即可
                for (int i = 0; i < ingredients.size() && i < 9; i++) {
                    mappedIngredients[i] = ingredients.get(i);
                }
            }

            // 3. 严格质检与流水线抓取
            for (int i = 0; i < 9; i++) {
                Ingredient required = mappedIngredients[i];
                ItemStack currentGridItem = this.items.get(i);

                // 🌟 核心修复 A：只要这格有东西，就必须严查它是不是图纸要的材料！
                if (!currentGridItem.isEmpty()) {
                    // 如果图纸要求这格是空的，或者 现有的东西跟图纸要求的不匹配
                    if (required.isEmpty() || !required.test(currentGridItem)) {
                        backToStorage(i);
                        changed = true;
                        // 退货之后，这格就空了，我们需要刷新一下变量，方便下面继续补货
                        currentGridItem = this.items.get(i);
                    }
                }

                // 🌟 核心修复 B：如果这格空了，而且图纸确实需要材料，去底部翻找
                if (currentGridItem.isEmpty() && !required.isEmpty()) {
                    for (int s = 10; s <= 18; s++) { // 遍历 9 个储物槽
                        ItemStack storage = this.items.get(s);
                        if (!storage.isEmpty() && required.test(storage)) {
                            // 找到了合适的原材料！抽走 1 个放到九宫格！
                            ItemStack extracted = storage.split(1);
                            this.items.set(i, extracted);

                            // 清理幽灵物品
                            if (storage.isEmpty()) {
                                this.items.set(s, ItemStack.EMPTY);
                            }

                            changed = true;
                            break; // 这个格子补货完毕，跳到下个格子
                        }
                    }
                }
            }
        } else {
            // 🌟 核心修复 C：放进来了没有配方的东西（比如玻璃、泥土）
            // 既然不能合成，就直接急停，把九宫格里残留的材料全部扫回仓库！
            for (int i = 0; i < 9; i++) {
                if (!this.items.get(i).isEmpty()) {
                    backToStorage(i);
                    changed = true;
                }
            }
        }
        return changed;
    }
    // ================= 自动化辅助 2：智能退货算法 (防碎片化版) =================
    private void backToStorage(int gridIndex) {
        ItemStack gridItem = this.items.get(gridIndex);
        if (gridItem.isEmpty()) return;

        // 第一轮遍历：优先寻找“同类物品”，尽最大努力叠加上去！
        for (int s = 10; s <= 18; s++) {
            ItemStack storageItem = this.items.get(s);
            if (!storageItem.isEmpty() && ItemStack.isSameItemSameTags(storageItem, gridItem)) {
                int room = storageItem.getMaxStackSize() - storageItem.getCount();
                if (room > 0) {
                    int toMove = Math.min(room, gridItem.getCount());
                    storageItem.grow(toMove);
                    gridItem.shrink(toMove);

                    if (gridItem.isEmpty()) {
                        this.items.set(gridIndex, ItemStack.EMPTY);
                        return; // 全部叠加成功，完美退场！
                    }
                }
            }
        }

        // 第二轮遍历：如果第一轮没退完（没有同类，或同类堆满了），再去占领新的空槽！
        for (int s = 10; s <= 18; s++) {
            ItemStack storageItem = this.items.get(s);
            if (storageItem.isEmpty()) {
                this.items.set(s, gridItem.copy());
                this.items.set(gridIndex, ItemStack.EMPTY);
                return; // 成功占领空槽，退场！
            }
        }

        // 🚨 如果两轮都跑完了还没 return，说明什么？说明底部的储物槽已经彻底爆仓满了！
        // 此时退货失败，物品只能被迫残留在九宫格里，等待玩家清理（非常符合物理现实）。
    }

    private void resetProgress() {
        this.craftingProgress = 0;
    }

    // ================= 算法 1：检测 3x3 槽位中是否有合法配方 =================
    private boolean hasRecipe() {
        // 1. 伪造一个 3x3 的原版工作台容器
        TransientCraftingContainer dummyCraftingGrid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player pPlayer, int pIndex) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player pPlayer) { return false; }
        }, 3, 3);

        // 2. 把我们 0-8 号槽位的物品，复制进这个伪造的工作台里
        for (int i = 0; i < 9; i++) {
            dummyCraftingGrid.setItem(i, this.items.get(i).copy());
        }

        // 3. 拿着这个伪造的工作台，去问 Minecraft 的全局配方管家：“这能合成吗？”
        Optional<CraftingRecipe> match = this.level.getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, dummyCraftingGrid, this.level);

        // 如果根本没这个配方，直接返回 false
        if (match.isEmpty()) return false;

        // 4. 如果有配方，查一下产物是什么
        // assemble 会触发拔刀剑的自定义代码，把材料的杀敌数等 NBT 转移到产物上！
        ItemStack recipeResult = match.get().assemble(dummyCraftingGrid, this.level.registryAccess());
        ItemStack outputSlotStack = this.items.get(9); // 我们的第 9 号槽位是输出槽

        // 核心质检：读取第 20 格的模板
        ItemStack templateItem = this.items.get(19);
        //  防伪锁：如果放了模板，那么产物必须和模板是同一种物品！
        if (!templateItem.isEmpty() && !ItemStack.isSameItem(recipeResult, templateItem)) {
            return false; // 产物对不上图纸，直接亮红灯罢工！
        }

        // 5. 检查输出槽：必须是空的，或者里面装的是同一种物品，且堆叠数量不能超过 64
        return canInsertItemIntoOutputSlot(outputSlotStack, recipeResult)
                && canInsertAmountIntoOutputSlot(outputSlotStack);
    }

    // ================= 算法 2：执行合成与物品消耗 =================
    private void craftItem() {
        // 再查一次配方，获取真实的产物（双重保险）
        TransientCraftingContainer dummyCraftingGrid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override public ItemStack quickMoveStack(Player pPlayer, int pIndex) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(Player pPlayer) { return false; }
        }, 3, 3);

        for (int i = 0; i < 9; i++) {
            dummyCraftingGrid.setItem(i, this.items.get(i).copy());
        }

        Optional<CraftingRecipe> match = this.level.getRecipeManager()
                .getRecipeFor(RecipeType.CRAFTING, dummyCraftingGrid, this.level);

        if (match.isPresent()) {
            ItemStack recipeResult = match.get().assemble(dummyCraftingGrid, this.level.registryAccess());
            ItemStack outputSlotStack = this.items.get(9);

            // 1. 消耗 0-8 号格子里的材料 (每个格子精准减 1)
            for (int i = 0; i < 9; i++) {
                ItemStack currentSlotItem = this.items.get(i);
                if (!currentSlotItem.isEmpty()) {
                    currentSlotItem.shrink(1); // 扣除 1 个

                    // 如果扣除后数量变成 0，必须显式地把它变成“空气”，清理幽灵物品！
                    if (currentSlotItem.isEmpty()) {
                        this.items.set(i, ItemStack.EMPTY);
                    }
                }
            }

            // 2. 在 9 号输出槽生成产物
            if (outputSlotStack.isEmpty()) {
                this.items.set(9, recipeResult.copy());
            } else {
                outputSlotStack.grow(recipeResult.getCount());
            }
        }
    }

    // --- 辅助安全检查方法 ---
    private boolean canInsertItemIntoOutputSlot(ItemStack currentOutput, ItemStack recipeResult) {
        return currentOutput.isEmpty() || ItemStack.isSameItemSameTags(currentOutput, recipeResult);
    }

    private boolean canInsertAmountIntoOutputSlot(ItemStack currentOutput) {
        return currentOutput.getCount() < currentOutput.getMaxStackSize();
    }

    // ================= 原版漏斗与物流管网接口 (WorldlyContainer) =================

    // 问题 1：漏斗问“我贴着你的哪个面，你能给我看哪些格子？”
    @Override
    public int[] getSlotsForFace(Direction side) {
        if (side == Direction.DOWN) {
            // 如果漏斗在机器【正下方】（抽东西用的）
            // 我们只把 9 号格子（产物槽）暴露给它
            return new int[]{9};
        } else {
            // 如果漏斗在机器的【上方】或【侧面】（塞材料用的）
            // 我们把 10 到 18 号格子（储物槽）全部暴露给它
            return new int[]{10, 11, 12, 13, 14, 15, 16, 17, 18};
        }
    }

    // 问题 2：漏斗问“我能往这个格子里塞东西吗？”
    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack itemStack, @Nullable Direction direction) {
        // 铁面无私：只允许往 10 到 18 号格子（储物槽）里塞材料！
        // 想往九宫格 (0-8)、产物槽 (9)、模板槽 (19) 塞东西？门都没有！
        return index >= 10 && index <= 18;
    }

    // 问题 3：漏斗问“我能从这个格子里把东西抽走吗？”
    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        // 铁面无私：只允许从 9 号格子（产物槽）里抽走做好的产物！
        // 哪怕储物槽里堆满了材料，下方的漏斗也绝对抽不出来！
        return index == 9;
    }

    // ================= Forge 能力系统 (Capability) 接入 =================

    // 当外接漏斗、工业管道想要插进机器时，Forge 会调用这个方法索要权限
    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction facing) {
        // 如果管道索要的是“物品物流控制权”，并且机器还活着，并且明确了是从哪个面插进来的
        if (!this.isRemoved() && facing != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            // 把我们带有六面防火墙的智能机械臂接口交给它！
            return handlers[facing.ordinal()].cast();
        }
        return super.getCapability(capability, facing);
    }

    // 防内存泄漏：当玩家把机器敲碎时，立刻切断所有连接的管道接口
    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        for (LazyOptional<? extends IItemHandler> handler : handlers) {
            handler.invalidate();
        }
    }
}

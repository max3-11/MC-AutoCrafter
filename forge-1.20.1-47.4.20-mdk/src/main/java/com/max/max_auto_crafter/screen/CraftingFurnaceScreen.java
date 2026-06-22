package com.max.max_auto_crafter.screen;

import com.max.max_auto_crafter.MaxAutoCrafterMod;
import com.max.max_auto_crafter.menu.CraftingFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public class CraftingFurnaceScreen extends AbstractContainerScreen<CraftingFurnaceMenu> {

    // 1. 定义 GUI 贴图的位置 (注意：这里指向了 resources 文件夹)
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(MaxAutoCrafterMod.MODID, "textures/gui/crafting_furnace_gui.png");

    public CraftingFurnaceScreen(CraftingFurnaceMenu pMenu, Inventory pPlayerInventory, Component pTitle) {
        super(pMenu, pPlayerInventory, pTitle);
        // 设定这块“背景板”的真实像素宽高 (MC 标准尺寸)
        this.imageWidth = 176;
        this.imageHeight = 184;
    }

    @Override
    protected void init() {
        super.init();
        // 如果你的界面有按钮，这里是把按钮加进屏幕的地方。今天我们先不用。
        // 将标题居中显示 (这里控制的是机器名字在界面上的 Y 坐标)
        this.titleLabelY = 5;
        this.inventoryLabelY = 72; // 玩家背包四个字的 Y 坐标
    }

    // ================= 核心渲染逻辑 =================

    // 2. 渲染每一帧的图层顺序 (必须按顺序写，否则物品可能被背景挡住)
    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float delta) {
        renderBackground(guiGraphics); // 先画游戏背景的半透明黑框 (变暗效果)
        super.render(guiGraphics, mouseX, mouseY, delta); // 再画机器贴图和槽位
        renderTooltip(guiGraphics, mouseX, mouseY); // 最后画鼠标悬停时的物品属性提示框
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float pPartialTick, int pMouseX, int pMouseY) {
        int x = (width - imageWidth) / 2;
        int y = (height - imageHeight) / 2;

        // 1. 先画出我们的主面板底图
        // ⚠️ 注意最后两个参数变成了 176, 205，这是告诉引擎我们图片的总大小变大了！
        guiGraphics.blit(TEXTURE, x, y, 0.0F, 0.0F, imageWidth, imageHeight, 176, 205);

        // 2. 问菜单要一下当前该画多少像素的进度条
        int scaledProgress = this.menu.getScaledProgress();

        if (scaledProgress > 0) {
            // 3. 施展“刮刮乐”魔法：把底部的橙色箭头切下来，贴到 UI 上
            // 参数解释：blit(贴图, 屏幕目标X, 屏幕目标Y, 贴图上的源X, 贴图上的源Y, 实际要画的宽, 实际要画的高, 贴图总宽, 贴图总高)

            // 屏幕目标 X=x+93, Y=y+35：这是咱们算好的九宫格和输出槽中间的空白位置。
            // 贴图源 X=0, Y=184：就是你刚才在图片最底部画的那个橙色方块的坐标！
            guiGraphics.blit(TEXTURE,
                    x + 91, y + 35,
                    0, 184,
                    scaledProgress, 17,
                    176, 205);
        }
    }

    // 重写文本渲染逻辑
    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // 我们只保留机器顶部名字的渲染（颜色 4210752 是原版的深灰色）
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 4210752, false);

        // 注意：我们故意不写画 playerInventoryTitle（物品栏） 的代码
        // 这样它就彻底消失了！
    }
}
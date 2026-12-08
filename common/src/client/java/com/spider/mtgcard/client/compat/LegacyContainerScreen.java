package com.spider.mtgcard.client.compat;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

public abstract class LegacyContainerScreen<T extends AbstractContainerMenu> extends AbstractContainerScreen<T> {
    protected LegacyContainerScreen(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    protected LegacyContainerScreen(T menu, Inventory inventory, Component title, int width, int height) {
        super(menu, inventory, title, width, height);
    }

    @Override
    public final void extractRenderState(GuiGraphicsExtractor graphics) {
        if (slotOriginX != leftPos || slotOriginY != topPos) updateSlotWidgets();
        render(new GuiGraphics(graphics), graphics.mouseX(), graphics.mouseY(), graphics.partialTicks());
    }

    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        GuiGraphicsExtractor extractor = graphics.unwrap();
        renderBg(graphics, delta, mouseX, mouseY);
        super.extractContents(extractor);
        super.extractCarriedItem(extractor);
    }

    protected void renderBg(GuiGraphics graphics, float delta, int mouseX, int mouseY) {
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics) {
        renderLabels(new GuiGraphics(graphics), graphics.mouseX(), graphics.mouseY());
    }

    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics.unwrap());
    }

    protected void renderTooltip(GuiGraphics graphics, int mouseX, int mouseY) {
        // Slot widgets schedule their own tooltips in 26.4.
    }

    protected void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.extractBackground(graphics.unwrap());
    }

    private Runnable vanillaSlotRender;
    private int slotOriginX = Integer.MIN_VALUE;
    private int slotOriginY = Integer.MIN_VALUE;

    protected net.minecraft.world.inventory.Slot hoveredSlot() {
        var widget = getHoveredSlot();
        return widget == null ? null : widget.slot();
    }

    @Override
    protected void updateSlotWidgets() {
        slotOriginX = leftPos;
        slotOriginY = topPos;
        java.util.List<SlotWidget> widgets = new java.util.ArrayList<>();
        var tooltip = SlotWidget.defaultTooltip(minecraft);
        for (var slot : menu.slots) {
            widgets.add(new SlotWidget(slot, minecraft, imageWidth, leftPos, topPos, tooltip) {
                @Override
                protected void extractWidgetRenderState(GuiGraphicsExtractor graphics) {
                    vanillaSlotRender = () -> super.extractWidgetRenderState(graphics);
                    graphics.pose().pushMatrix();
                    graphics.pose().translate(leftPos, topPos);
                    try {
                        LegacyContainerScreen.this.extractSlot(graphics, slot(), graphics.mouseX(), graphics.mouseY());
                    } finally {
                        graphics.pose().popMatrix();
                        vanillaSlotRender = null;
                    }
                }
            });
        }
        setSlotWidgets(widgets);
    }

    protected void extractSlot(GuiGraphicsExtractor graphics, net.minecraft.world.inventory.Slot slot, int mouseX, int mouseY) {
        // Vanilla widgets use screen coordinates; custom card art uses menu coordinates.
        graphics.pose().translate(-leftPos, -topPos);
        try {
            vanillaSlotRender.run();
        } finally {
            graphics.pose().translate(leftPos, topPos);
        }
    }

    protected final boolean applyDefaultGuiScale() {
        return MtgGuiScaleHelper.applyPreferredGuiScale(this, MtgGuiScaleHelper.BLOCK_GUI_SCALE);
    }

    protected final boolean applyPreferredGuiScale(int preferredScale) {
        return MtgGuiScaleHelper.applyPreferredGuiScale(this, preferredScale);
    }

    protected final boolean applyFixedGuiScale(int fixedScale) {
        return MtgGuiScaleHelper.applyFixedGuiScale(this, fixedScale);
    }

    protected final boolean applyAutoFitGuiScale(int guiWidth, int guiHeight) {
        return MtgGuiScaleHelper.applyAutoFitGuiScale(this, MtgGuiScaleHelper.BLOCK_GUI_SCALE, guiWidth, guiHeight);
    }

    protected final boolean applyAutoFitGuiScaleWithSidePreview(int guiWidth, int guiHeight, int previewWidth, int previewHeight) {
        return MtgGuiScaleHelper.applyAutoFitGuiScaleWithSidePreview(
                this,
                MtgGuiScaleHelper.BLOCK_GUI_SCALE,
                guiWidth,
                guiHeight,
                previewWidth,
                previewHeight
        );
    }

    @Override
    public void removed() {
        MtgGuiScaleHelper.restoreGuiScale(this);
        super.removed();
    }
}

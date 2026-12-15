package com.ds76s.client;

import net.minecraft.block.Block;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class BlockScreen extends Screen {
    private static final int CELL = 20;
    private final List<Block> shown = new ArrayList<>();
    private int columns, rows, left, top, scroll;
    private String query = "";

    public BlockScreen() {
        super(Text.literal("DS76S Client - Blok sec"));
    }

    @Override
    protected void init() {
        columns = Math.max(1, (width - 40) / CELL);
        rows = Math.max(1, (height - 90) / CELL);
        left = (width - columns * CELL) / 2;
        top = 52;

        TextFieldWidget search = new TextFieldWidget(textRenderer, width / 2 - 100, 26, 200, 18, Text.literal("Ara"));
        search.setText(query);
        search.setChangedListener(value -> {
            query = value;
            scroll = 0;
            filter();
        });
        addDrawableChild(search);
        setInitialFocus(search);

        addDrawableChild(ButtonWidget.builder(Text.literal("Onizleme"), b -> {
            Ds76sClient.show("TEST", "0");
            close();
        }).dimensions(width / 2 - 50, height - 28, 100, 20).build());

        filter();
    }

    private void filter() {
        shown.clear();
        String q = query.toLowerCase(Locale.ROOT);
        for (Block block : Registries.BLOCK) {
            if (block.asItem() == Items.AIR) continue;
            String id = Registries.BLOCK.getId(block).getPath();
            String local = block.getName().getString().toLowerCase(Locale.ROOT);
            if (id.contains(q) || local.contains(q)) shown.add(block);
        }
    }

    private Block blockAt(double mouseX, double mouseY) {
        if (mouseX < left || mouseY < top) return null;
        int col = (int) (mouseX - left) / CELL;
        int row = (int) (mouseY - top) / CELL;
        if (col >= columns || row >= rows) return null;
        int index = (row + scroll) * columns + col;
        return index < shown.size() ? shown.get(index) : null;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 10, 0xFF55FFFF);

        for (int i = scroll * columns; i < shown.size() && i < (scroll + rows) * columns; i++) {
            int x = left + (i % columns) * CELL;
            int y = top + (i / columns - scroll) * CELL;
            Block block = shown.get(i);
            if (block == Ds76sClient.selected) context.fill(x, y, x + CELL, y + CELL, 0x8055FF55);
            context.drawItem(new ItemStack(block), x + 2, y + 2);
        }

        Block hovered = blockAt(mouseX, mouseY);
        if (hovered != null) context.drawTooltip(textRenderer, hovered.getName(), mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        Block block = blockAt(click.x(), click.y());
        if (block != null) {
            Ds76sClient.select(block);
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        int maxScroll = Math.max(0, (shown.size() + columns - 1) / columns - rows);
        scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}

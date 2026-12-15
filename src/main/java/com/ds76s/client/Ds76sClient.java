package com.ds76s.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class Ds76sClient implements ClientModInitializer {
    // Sunucudaki odeme mesaji, ornek: "Steve paid you $1M."
    // Sunucu farkli yaziyorsa bu satiri degistir.
    private static final Pattern PAYMENT = Pattern.compile(
            "^(\\.?\\w{2,16}) (?:paid|sent) you \\$?([\\d.,]*\\d[KMBkmb]?)");
    private static final long SHOW_MS = 5000;

    static Block selected = Blocks.GILDED_BLACKSTONE;
    private static String name;
    private static String amount;
    private static long until;

    private static Path configFile() {
        return FabricLoader.getInstance().getConfigDir().resolve("ds76s-block.txt");
    }

    static void select(Block block) {
        selected = block;
        try {
            Files.writeString(configFile(), Registries.BLOCK.getId(block).toString());
        } catch (IOException ignored) {
        }
    }

    static void show(String who, String money) {
        name = who;
        amount = money;
        until = System.currentTimeMillis() + SHOW_MS;
    }

    @Override
    public void onInitializeClient() {
        try {
            Identifier id = Identifier.tryParse(Files.readString(configFile()).trim());
            if (id != null && Registries.BLOCK.containsId(id)) selected = Registries.BLOCK.get(id);
        } catch (IOException ignored) {
        }

        KeyBinding menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "DS76S blok menusu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT,
                KeyBinding.Category.create(Identifier.of("ds76s", "main"))));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) client.setScreen(new BlockScreen());
        });

        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            String text = message.getString().replaceAll("§.", "").trim();
            Matcher m = PAYMENT.matcher(text);
            if (m.find()) show(m.group(1), m.group(2));
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            if (System.currentTimeMillis() < until) drawAlert(context);
        });

        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof TitleScreen)) return;
            ScreenEvents.afterRender(screen).register((s, context, mouseX, mouseY, delta) ->
                    context.drawTextWithShadow(Screens.getTextRenderer(s), "DS76S Client | YT: DS76S", 4, 4, 0xFF55FFFF));
        });
    }

    private static void drawAlert(DrawContext context) {
        TextRenderer font = MinecraftClient.getInstance().textRenderer;
        int cx = context.getScaledWindowWidth() / 2;
        int y = context.getScaledWindowHeight() / 5;

        context.getMatrices().pushMatrix();
        context.getMatrices().translate(cx - 32, y);
        context.getMatrices().scale(4.0f, 4.0f); // blok 4 kat buyuk
        context.drawItem(new ItemStack(selected), 0, 0);
        context.getMatrices().popMatrix();

        context.drawCenteredTextWithShadow(font, name, cx, y + 70, 0xFF55FFFF);
        context.drawCenteredTextWithShadow(font, "$" + amount, cx, y + 84, 0xFF55FF55);
    }
}

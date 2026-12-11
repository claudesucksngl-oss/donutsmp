package dev.donuthud;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;

public class DonutHud implements ClientModInitializer {
	public static final String MOD_ID = "donuthud";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	// Colours picked from the DonutSMP screenshots (ARGB).
	static final int GREEN = 0xFF55FF55;
	static final int PURPLE = 0xFFB65CFF;
	static final int RED = 0xFFFF4040;
	static final int YELLOW = 0xFFFFD233;
	static final int WHITE = 0xFFFFFFFF;
	static final int BACKGROUND = 0x70000000;

	@Override
	public void onInitializeClient() {
		HudConfig.load();

		// 1) "$ 1.7K" line under the item name.
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			Component worth = worthLine(stack);
			if (worth != null) {
				lines.add(lines.isEmpty() ? 0 : 1, worth);
			}
		});

		// 2) Sidebar on the right side of the screen.
		HudElementRegistry.attachElementAfter(VanillaHudElements.SCOREBOARD,
				Identifier.fromNamespaceAndPath(MOD_ID, "board"), DonutHud::drawBoard);

		// Hide the server's sidebar while ours is on, so they don't overlap.
		HudElementRegistry.replaceElement(VanillaHudElements.SCOREBOARD, original -> (graphics, delta) -> {
			HudConfig c = HudConfig.INSTANCE;
			if (c.boardEnabled && c.hideServerBoard) return;
			original.extractRenderState(graphics, delta);
		});

		// 3) /dworth and /dboard to edit everything.
		ClientCommandRegistrationCallback.EVENT.register(Commands::register);
	}

	public static String itemId(ItemStack stack) {
		return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
	}

	private static Component worthLine(ItemStack stack) {
		HudConfig c = HudConfig.INSTANCE;
		if (!c.worthEnabled || stack.isEmpty()) return null;
		Double price = c.prices.get(itemId(stack));
		if (price == null) price = c.defaultPrice;
		if (price < 0) return null;
		double total = c.worthMultiplyByCount ? price * stack.getCount() : price;
		return Component.literal("$ ").withStyle(ChatFormatting.GREEN)
				.append(Component.literal(HudConfig.formatAmount(total)).withStyle(ChatFormatting.WHITE));
	}

	private record Row(String icon, int iconColor, String value) { }

	private static void drawBoard(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		HudConfig c = HudConfig.INSTANCE;
		Minecraft mc = Minecraft.getInstance();
		if (!c.boardEnabled || mc.player == null) return;
		Font font = mc.font;

		String title = c.title.isBlank() ? mc.player.getName().getString() : c.title;
		if (c.smallCapsTitle) title = SmallCaps.convert(title);

		List<Row> rows = new ArrayList<>();
		rows.add(new Row("$", GREEN, HudConfig.displayValue(c.money)));
		rows.add(new Row("★", PURPLE, HudConfig.displayValue(c.shards)));   // ★
		rows.add(new Row("🗡", RED, HudConfig.displayValue(c.kills)));  // 🗡
		rows.add(new Row("⌚", YELLOW, c.playtime));                         // ⌚

		int pad = 3;
		int lineH = font.lineHeight + 1;
		int iconW = 0;
		for (Row r : rows) iconW = Math.max(iconW, font.width(r.icon()));
		int contentW = font.width(title);
		for (Row r : rows) contentW = Math.max(contentW, iconW + 3 + font.width(r.value()));

		int boxW = contentW + pad * 2;
		int boxH = lineH * (rows.size() + 1) + pad * 2;
		int right = graphics.guiWidth() - 2;
		int left = right - boxW;
		int top = graphics.guiHeight() / 2 - boxH / 2;

		graphics.fill(left, top, right, top + boxH, BACKGROUND);

		int y = top + pad;
		graphics.text(font, title, left + (boxW - font.width(title)) / 2, y, WHITE, false);
		y += lineH;
		for (Row r : rows) {
			int x = left + pad;
			graphics.text(font, r.icon(), x + (iconW - font.width(r.icon())) / 2, y, r.iconColor(), false);
			graphics.text(font, r.value(), x + iconW + 3, y, WHITE, false);
			y += lineH;
		}
	}

	static MutableComponent msg(String text) {
		return Component.literal("[Donut HUD] ").withStyle(ChatFormatting.LIGHT_PURPLE)
				.append(Component.literal(text).withStyle(ChatFormatting.GRAY));
	}
}

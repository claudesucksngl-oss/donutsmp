package dev.donuthud;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

import java.util.Map;
import java.util.function.BiConsumer;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;

import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.world.item.ItemStack;

import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;

/**
 * /dworth set <price>              price of the item in your hand
 * /dworth item <item> <price>      price of any item
 * /dworth remove [item]            remove a price
 * /dworth default <price|off>      price for items you haven't set
 * /dworth stack <true|false>       multiply by stack size
 * /dworth toggle | list
 *
 * /dboard money|shards|kills|playtime <value>
 * /dboard title <text|reset>
 * /dboard toggle | hideserver <true|false> | smallcaps <true|false>
 */
public final class Commands {
	private Commands() { }

	private static HudConfig cfg() {
		return HudConfig.INSTANCE;
	}

	private static int ok(CommandContext<FabricClientCommandSource> ctx, String text) {
		HudConfig.save();
		ctx.getSource().sendFeedback(DonutHud.msg(text));
		return 1;
	}

	private static int fail(CommandContext<FabricClientCommandSource> ctx, String text) {
		ctx.getSource().sendError(DonutHud.msg(text));
		return 0;
	}

	public static void register(CommandDispatcher<FabricClientCommandSource> d, CommandBuildContext build) {
		// ---------------- /dworth ----------------
		d.register(literal("dworth")
				.then(literal("set")
						.then(argument("price", StringArgumentType.word())
								.executes(ctx -> {
									ItemStack held = ctx.getSource().getPlayer().getMainHandItem();
									if (held.isEmpty()) return fail(ctx, "Hold an item, or use /dworth item <item> <price>.");
									return setPrice(ctx, DonutHud.itemId(held), StringArgumentType.getString(ctx, "price"));
								})))
				.then(literal("item")
						.then(argument("item", ItemArgument.item(build))
								.then(argument("price", StringArgumentType.word())
										.executes(ctx -> {
											ItemInput in = ctx.getArgument("item", ItemInput.class);
											String id = DonutHud.itemId(in.createItemStack(1));
											return setPrice(ctx, id, StringArgumentType.getString(ctx, "price"));
										}))))
				.then(literal("remove")
						.executes(ctx -> {
							ItemStack held = ctx.getSource().getPlayer().getMainHandItem();
							if (held.isEmpty()) return fail(ctx, "Hold an item, or use /dworth remove <item>.");
							return removePrice(ctx, DonutHud.itemId(held));
						})
						.then(argument("item", ItemArgument.item(build))
								.executes(ctx -> removePrice(ctx,
										DonutHud.itemId(ctx.getArgument("item", ItemInput.class).createItemStack(1))))))
				.then(literal("default")
						.then(argument("price", StringArgumentType.word())
								.executes(ctx -> {
									String raw = StringArgumentType.getString(ctx, "price");
									if (raw.equalsIgnoreCase("off")) {
										cfg().defaultPrice = -1;
										return ok(ctx, "Items without a price now show no worth.");
									}
									double v = HudConfig.parseAmount(raw);
									if (Double.isNaN(v) || v < 0) return fail(ctx, "Not a price: " + raw);
									cfg().defaultPrice = v;
									return ok(ctx, "Default worth is now $" + HudConfig.formatAmount(v));
								})))
				.then(literal("stack")
						.then(argument("on", BoolArgumentType.bool())
								.executes(ctx -> {
									cfg().worthMultiplyByCount = BoolArgumentType.getBool(ctx, "on");
									return ok(ctx, cfg().worthMultiplyByCount
											? "Worth now multiplies by stack size."
											: "Worth now shows the price of one item.");
								})))
				.then(literal("toggle")
						.executes(ctx -> {
							cfg().worthEnabled = !cfg().worthEnabled;
							return ok(ctx, "Worth tooltips " + (cfg().worthEnabled ? "on." : "off."));
						}))
				.then(literal("list")
						.executes(ctx -> {
							if (cfg().prices.isEmpty()) return ok(ctx, "No prices set yet.");
							ctx.getSource().sendFeedback(DonutHud.msg(cfg().prices.size() + " prices:"));
							for (Map.Entry<String, Double> e : cfg().prices.entrySet()) {
								ctx.getSource().sendFeedback(DonutHud.msg(e.getKey() + " = $" + HudConfig.formatAmount(e.getValue())));
							}
							return 1;
						})));

		// ---------------- /dboard ----------------
		LiteralArgumentBuilder<FabricClientCommandSource> board = literal("dboard");
		addValue(board, "money", (c, v) -> c.money = v);
		addValue(board, "shards", (c, v) -> c.shards = v);
		addValue(board, "kills", (c, v) -> c.kills = v);
		addValue(board, "playtime", (c, v) -> c.playtime = v);
		board.then(literal("title")
				.then(argument("text", StringArgumentType.greedyString())
						.executes(ctx -> {
							String t = StringArgumentType.getString(ctx, "text");
							cfg().title = t.equalsIgnoreCase("reset") ? "" : t;
							return ok(ctx, cfg().title.isEmpty() ? "Title reset to your username." : "Title set to " + t);
						})));
		board.then(literal("toggle")
				.executes(ctx -> {
					cfg().boardEnabled = !cfg().boardEnabled;
					return ok(ctx, "Scoreboard " + (cfg().boardEnabled ? "on." : "off."));
				}));
		board.then(literal("hideserver")
				.then(argument("on", BoolArgumentType.bool())
						.executes(ctx -> {
							cfg().hideServerBoard = BoolArgumentType.getBool(ctx, "on");
							return ok(ctx, cfg().hideServerBoard ? "Server sidebar hidden." : "Server sidebar shown.");
						})));
		board.then(literal("smallcaps")
				.then(argument("on", BoolArgumentType.bool())
						.executes(ctx -> {
							cfg().smallCapsTitle = BoolArgumentType.getBool(ctx, "on");
							return ok(ctx, "Small-caps title " + (cfg().smallCapsTitle ? "on." : "off."));
						})));
		d.register(board);
	}

	private static void addValue(LiteralArgumentBuilder<FabricClientCommandSource> board, String name,
			BiConsumer<HudConfig, String> setter) {
		board.then(literal(name)
				.then(argument("value", StringArgumentType.greedyString())
						.executes(ctx -> {
							String v = StringArgumentType.getString(ctx, "value");
							setter.accept(cfg(), v);
							return ok(ctx, name + " set to " + HudConfig.displayValue(v));
						})));
	}

	private static int setPrice(CommandContext<FabricClientCommandSource> ctx, String id, String raw) {
		double v = HudConfig.parseAmount(raw);
		if (Double.isNaN(v) || v < 0) return fail(ctx, "Not a price: " + raw + " (try 1700, 1.7K, 2.5M)");
		cfg().prices.put(id, v);
		return ok(ctx, id + " is now worth $" + HudConfig.formatAmount(v));
	}

	private static int removePrice(CommandContext<FabricClientCommandSource> ctx, String id) {
		if (cfg().prices.remove(id) == null) return fail(ctx, id + " has no price set.");
		return ok(ctx, "Removed the price of " + id);
	}
}

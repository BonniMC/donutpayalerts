package com.xarize.donutpayalerts;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DonutPayAlerts implements ClientModInitializer {
    public static final String MOD_ID = "donutpayalerts";

    /** Matches e.g. "Steve paid you $1.5M" / "Steve has paid you $250,000". Edit if DonutSMP changes its format. */
    private static final Pattern PAID = Pattern.compile(
            "(?i)(\\w{3,16})\\s+(?:has\\s+)?(?:paid|sent)\\s+you\\s+\\$?\\s*([\\d,]*\\.?\\d+)\\s*([kmbtq])?(?![a-z])");
    private static final Pattern TEST = Pattern.compile("(?i)^([\\d.]+)\\s*([kmbtq]?)$");

    @Override
    public void onInitializeClient() {
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay) return;
            Matcher m = PAID.matcher(message.getString());
            if (!m.find()) return;
            double amount = parse(m.group(2).replace(",", ""), m.group(3));
            if (amount >= AlertManager.MIN_AMOUNT) AlertManager.trigger(m.group(1), amount);
        });

        ClientTickEvents.END_CLIENT_TICK.register(AlertManager::tick);

        HudElementRegistry.attachElementAfter(
                VanillaHudElements.MISC_OVERLAYS,
                Identifier.of(MOD_ID, "alerts"),
                AlertManager::render);

        // /donutalert            -> shows a 1M test alert
        // /donutalert 1m | 100m | 1b | 10b | 100b | 1t | 5q ... to preview the animations
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("donutalert")
                        .executes(ctx -> {
                            ctx.getSource().sendFeedback(Text.literal("[DonutPayAlerts] loaded! Try /donutalert 1m, 100m, 1b, 10b, 100b, 1t"));
                            AlertManager.trigger("TestPlayer", 1e6);
                            return 1;
                        })
                        .then(ClientCommandManager.argument("amount", StringArgumentType.word())
                                .executes(ctx -> {
                                    String raw = StringArgumentType.getString(ctx, "amount");
                                    Matcher m = TEST.matcher(raw);
                                    if (!m.matches()) {
                                        ctx.getSource().sendFeedback(Text.literal("Usage: /donutalert 1m | 100m | 1b | 10b | 100b | 1t"));
                                        return 0;
                                    }
                                    AlertManager.trigger("TestPlayer", parse(m.group(1), m.group(2)));
                                    return 1;
                                }))));
        System.out.println("[DonutPayAlerts] client initialized");
    }

    public static double parse(String number, String suffix) {
        double v = Double.parseDouble(number);
        if (suffix == null) return v;
        return switch (suffix.toLowerCase()) {
            case "k" -> v * 1e3;
            case "m" -> v * 1e6;
            case "b" -> v * 1e9;
            case "t" -> v * 1e12;
            case "q" -> v * 1e15;
            default -> v;
        };
    }
}

package com.rivals;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.*;
import java.nio.file.*;
import java.time.LocalTime;
import java.util.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

public class Rivals implements ClientModInitializer {
    static final String[] NAMES = {"Fullbright", "Otomatik Koşma", "Zoom (C tuşu)", "FPS", "Koordinat", "Yön",
        "Ping", "Saat", "Tuş Göstergesi", "CPS", "Zırh Göstergesi", "Efekt Süreleri", "Eldeki Eşya", "Arka Plan"};
    static final boolean[] ON = new boolean[NAMES.length];
    static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("rivalsclient.properties");
    private KeyMapping zoom;
    private Integer oldFov;
    private boolean nightVision, wasAttack;
    private final ArrayDeque<Long> clicks = new ArrayDeque<>();

    @Override
    public void onInitializeClient() {
        load();
        zoom = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.rivalsclient.zoom",
            InputConstants.Type.KEYBOARD, InputConstants.KEY_C, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("rivalsclient", "hud"), (g, delta) -> hud(g));
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof PauseScreen) {
                Screens.getWidgets(screen).add(Button.builder(Component.literal("§cRivals Client"),
                    b -> client.gui.setScreen(new RivalsScreen(screen))).bounds(8, 8, 110, 20).build());
            }
        });
    }

    private void tick(Minecraft mc) {
        boolean zooming = ON[2] && zoom.isDown();
        if (zooming && oldFov == null) { oldFov = mc.options.fov().get(); mc.options.fov().set(30); }
        else if (!zooming && oldFov != null) { mc.options.fov().set(oldFov); oldFov = null; }
        var p = mc.player;
        if (p == null) { nightVision = false; return; }
        if (ON[0]) {
            if (!p.hasEffect(MobEffects.NIGHT_VISION)) {
                p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false, false));
                nightVision = true;
            }
        } else if (nightVision) { p.removeEffect(MobEffects.NIGHT_VISION); nightVision = false; }
        if (ON[1] && mc.options.keyUp.isDown() && !p.isShiftKeyDown()) p.setSprinting(true);
        boolean attack = mc.options.keyAttack.isDown();
        if (attack && !wasAttack) clicks.add(System.currentTimeMillis());
        wasAttack = attack;
    }

    private void hud(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        var p = mc.player;
        if (p == null) return;
        List<String> lines = new ArrayList<>();
        if (ON[3]) lines.add("FPS: " + mc.getFps());
        if (ON[4]) lines.add(String.format("XYZ: %d %d %d", (int) Math.floor(p.getX()), (int) Math.floor(p.getY()), (int) Math.floor(p.getZ())));
        if (ON[5]) lines.add("Yön: " + p.getDirection().getName());
        if (ON[6] && mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(p.getUUID());
            if (info != null) lines.add("Ping: " + info.getLatency() + " ms");
        }
        if (ON[7]) { LocalTime t = LocalTime.now(); lines.add(String.format("Saat: %02d:%02d", t.getHour(), t.getMinute())); }
        long now = System.currentTimeMillis();
        while (!clicks.isEmpty() && now - clicks.peek() > 1000) clicks.poll();
        if (ON[9]) lines.add("CPS: " + clicks.size());
        if (ON[12] && !p.getMainHandItem().isEmpty()) lines.add(p.getMainHandItem().getHoverName().getString() + " x" + p.getMainHandItem().getCount());
        if (ON[11]) for (var e : p.getActiveEffects()) {
            if (e.isInfiniteDuration()) continue;
            int s = e.getDuration() / 20;
            lines.add(e.getEffect().value().getDisplayName().getString() + String.format(" %d:%02d", s / 60, s % 60));
        }
        int y = 4;
        for (String s : lines) {
            if (ON[13]) g.fill(2, y - 2, 8 + mc.font.width(s), y + 10, 0x90000000);
            g.text(mc.font, s, 5, y, 0xFFFFFFFF);
            y += 12;
        }
        if (ON[8]) {
            int x = g.guiWidth() - 70;
            key(g, "W", x + 22, 6, 20, mc.options.keyUp.isDown());
            key(g, "A", x, 28, 20, mc.options.keyLeft.isDown());
            key(g, "S", x + 22, 28, 20, mc.options.keyDown.isDown());
            key(g, "D", x + 44, 28, 20, mc.options.keyRight.isDown());
            key(g, "BOŞLUK", x, 50, 64, mc.options.keyJump.isDown());
        }
        if (ON[10]) {
            int ay = g.guiHeight() / 2 - 36;
            for (EquipmentSlot slot : new EquipmentSlot[] {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                ItemStack stack = p.getItemBySlot(slot);
                if (!stack.isEmpty()) {
                    int x = g.guiWidth() - 22;
                    g.item(stack, x, ay);
                    if (stack.isDamageableItem()) {
                        String d = String.valueOf(stack.getMaxDamage() - stack.getDamageValue());
                        g.text(mc.font, d, x - mc.font.width(d) - 3, ay + 4, 0xFFFFFFFF);
                    }
                }
                ay += 18;
            }
        }
    }

    private void key(GuiGraphicsExtractor g, String s, int x, int y, int w, boolean down) {
        var font = Minecraft.getInstance().font;
        g.fill(x, y, x + w, y + 20, down ? 0xC0E02030 : 0x90000000);
        g.text(font, s, x + (w - font.width(s)) / 2, y + 6, 0xFFFFFFFF);
    }

    static void load() {
        Properties pr = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) { pr.load(in); } catch (IOException ignored) { }
        for (int i = 0; i < ON.length; i++) ON[i] = Boolean.parseBoolean(pr.getProperty("o" + i, "false"));
    }

    static void save() {
        Properties pr = new Properties();
        for (int i = 0; i < ON.length; i++) pr.setProperty("o" + i, String.valueOf(ON[i]));
        try (OutputStream out = Files.newOutputStream(FILE)) { pr.store(out, "Rivals Client"); } catch (IOException ignored) { }
    }
}

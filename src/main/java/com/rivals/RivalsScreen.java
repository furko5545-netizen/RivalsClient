package com.rivals;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class RivalsScreen extends Screen {
    private final Screen parent;

    public RivalsScreen(Screen parent) {
        super(Component.literal("Rivals Client"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        for (int i = 0; i < Rivals.NAMES.length; i++) {
            final int n = i;
            addRenderableWidget(Button.builder(label(n), b -> {
                Rivals.ON[n] = !Rivals.ON[n];
                b.setMessage(label(n));
                if (n == 14) Rivals.boost(Rivals.ON[n]);
                Rivals.save();
            }).bounds(width / 2 - 199 + (i % 3) * 134, 20 + (i / 3) * 23, 130, 20).build());
        }
        addRenderableWidget(Button.builder(Component.literal("Geri"), b -> onClose())
            .bounds(width / 2 - 75, 20 + 6 * 23 + 6, 150, 20).build());
    }

    private static Component label(int i) {
        return Component.literal(Rivals.NAMES[i] + (Rivals.ON[i] ? " §aAÇIK" : " §cKAPALI"));
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }
}

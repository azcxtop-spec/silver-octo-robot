package pl.thyron;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;

public class PanelScreen extends Screen {
    private static final ItemStack[] ICONS = {new ItemStack(Items.GOLDEN_CARROT), new ItemStack(Items.WHEAT),
            new ItemStack(Items.DIAMOND_SWORD), new ItemStack(Items.FISHING_ROD), new ItemStack(Items.REPEATER),
            new ItemStack(Items.DIAMOND_PICKAXE), new ItemStack(Items.LEAD), new ItemStack(Items.BRICKS),
            new ItemStack(Items.CLOCK), new ItemStack(Items.BARRIER)};
    private static final int W = 430, H = 236;
    private int left, top;

    public PanelScreen() { super(Text.literal("ThyronBots")); }

    @Override
    protected void init() {
        left = (width - W) / 2;
        top = (height - H) / 2;
        TextFieldWidget field = new TextFieldWidget(textRenderer, left + 14, top + 210, 250, 16, Text.literal("Komenda"));
        field.setMaxLength(256);
        field.setText(Modules.command);
        field.setChangedListener(t -> Modules.command = t);
        addDrawableChild(field);
        TextFieldWidget goal = new TextFieldWidget(textRenderer, left + 274, top + 210, 142, 16, Text.literal("Blok lub nick"));
        goal.setMaxLength(64);
        goal.setText(Modules.target);
        goal.setChangedListener(t -> Modules.target = t);
        addDrawableChild(goal);
    }

    private static void round(DrawContext c, int x, int y, int w, int h, int color) {
        c.fill(x + 3, y, x + w - 3, y + h, color);
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        c.fill(x, y + 3, x + w, y + h - 3, color);
    }

    /** Wypukła karta: cień, jasna krawędź u góry, wnętrze. */
    private static void card(DrawContext c, int x, int y, int w, int h, int color) {
        round(c, x, y + 3, w, h, 0xFF050506);
        round(c, x, y, w, h, 0xFF55575E);
        round(c, x, y + 1, w, h - 1, color);
    }

    private int tileX(int i) { return left + 12 + (i % 3) * 137; }
    private int tileY(int i) { return top + 40 + (i / 3) * 37; }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, 0x99000000);
        card(c, left, top, W, H, 0xFF17181A);
        c.drawText(textRenderer, "ThyronBots", left + 14, top + 12, 0xFFFFFFFF, true);
        if (client.player != null) {
            String stats = "Życie " + (int) client.player.getHealth() + "/20   Głód " + client.player.getHungerManager().getFoodLevel() + "/20";
            c.drawText(textRenderer, stats, left + W - 14 - textRenderer.getWidth(stats), top + 12, 0xFFC9C9CD, false);
        }
        for (int i = 0; i < Modules.NAMES.length; i++) {
            int x = tileX(i), y = tileY(i);
            boolean on = Modules.ON[i];
            card(c, x, y, 132, 32, on ? 0xFF3A3C42 : 0xFF222326);
            c.drawItem(ICONS[i], x + 8, y + 8);
            c.drawText(textRenderer, Modules.NAMES[i], x + 32, y + 7, 0xFFFFFFFF, false);
            c.drawText(textRenderer, i == 9 ? "kliknij" : on ? "włączone" : "wyłączone", x + 32, y + 19, 0xFF9A9AA0, false);
            if (i == 9) continue;
            round(c, x + 103, y + 10, 24, 12, on ? 0xFFF4F4F5 : 0xFF505155);
            round(c, x + (on ? 116 : 104), y + 11, 10, 10, on ? 0xFF17181A : 0xFFB9BABD);
        }
        c.drawText(textRenderer, "Komenda (wysyłana co 60 s)", left + 14, top + 198, 0xFF9A9AA0, false);
        c.drawText(textRenderer, "Blok lub nick", left + 274, top + 198, 0xFF9A9AA0, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (int i = 0; i < Modules.NAMES.length; i++) {
            if (button == 0 && mouseX >= tileX(i) && mouseX < tileX(i) + 132 && mouseY >= tileY(i) && mouseY < tileY(i) + 32) {
                Modules.toggle(client, i);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() { return false; }
}

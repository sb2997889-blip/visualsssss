package pulse;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

public class MainMenu extends Screen {
    private static final String NAME = "HealVisuals";
    private static final int GREEN = 0xFF00FF66;

    public MainMenu() { super(Text.literal(NAME)); }

    @Override protected void init() {
        int x = width/2 - 100, y = height/2 - 30;
        add(x, y, "Одиночное выживание", () -> client.setScreen(new SelectWorldScreen(this)));
        add(x, y+26, "Мультиплеер", () -> client.setScreen(new MultiplayerScreen(this)));
        add(x, y+52, "Настройки", () -> client.setScreen(new OptionsScreen(this, client.options)));
        add(x, y+78, "Выход", () -> client.scheduleStop());
    }
    private void add(int x, int y, String text, Runnable action) {
        addDrawableChild(new BlackButton(x, y, Text.literal(text), action));
    }
    @Override public void renderBackground(DrawContext g, int mx, int my, float d) {
        g.fill(0, 0, width, height, 0xFF000000);
    }
    @Override public void render(DrawContext g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        g.getMatrices().pushMatrix();
        g.getMatrices().translate(width/2f, height/2f - 82);
        g.getMatrices().scale(4f, 4f);
        g.drawCenteredTextWithShadow(textRenderer, NAME, 0, 0, GREEN);
        g.getMatrices().popMatrix();
        g.fill(width/2-100, height/2-42, width/2+100, height/2-41, GREEN);
    }
    @Override public boolean shouldCloseOnEsc() { return false; }

    private class BlackButton extends ButtonWidget {
        BlackButton(int x, int y, net.minecraft.text.Text text, Runnable action) {
            super(x, y, 200, 20, text, b -> action.run(), DEFAULT_NARRATION_SUPPLIER);
        }
        @Override protected void drawIcon(DrawContext g, int mx, int my, float delta) {
            g.fill(getX(), getY(), getX()+width, getY()+height, isSelected() ? GREEN : 0xFF2A2A2A);
            g.fill(getX()+1, getY()+1, getX()+width-1, getY()+height-1, 0xFF000000);
            g.drawCenteredTextWithShadow(MainMenu.this.textRenderer, getMessage(), getX()+width/2, getY()+6, 0xFFFFFFFF);
        }
    }
}

package pulse;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import java.util.*;

public class Menu extends Screen {
    private static final String[] CATS = {"Визуалы","HUD","Утилиты"};
    private static int tab, offX, offY;
    private final Map<Config.Mod, Float> anim = new EnumMap<>(Config.Mod.class);
    private final long opened = System.currentTimeMillis();
    private String query = "";
    private float scroll, target, tabY = -1;
    private boolean dragging;
    private int x, y, w, h;

    public Menu() { super(Text.literal("HealVisuals")); }

    private static net.minecraft.item.Item icon(Config.Mod m) {
        return switch (m) {
            case HP_BAR -> Items.GOLDEN_APPLE; case TRAIL -> Items.FEATHER; case HAT -> Items.LEATHER_HELMET; case HALO -> Items.GLOWSTONE_DUST;
            case ORBS -> Items.ENDER_PEARL; case JUMP -> Items.RABBIT_FOOT; case HIT -> Items.IRON_SWORD; case DAMAGE -> Items.REDSTONE;
            case TARGET_RING -> Items.TARGET; case TARGET_HUD -> Items.SPYGLASS; case INFO -> Items.BOOK; case COORDS -> Items.MAP;
            case ARMOR -> Items.DIAMOND_CHESTPLATE; case KEYS -> Items.LEVER; case CROSSHAIR -> Items.ARROW; case CPS -> Items.STONE_BUTTON;
            case SPEED -> Items.SUGAR; case CLOCK -> Items.CLOCK; case EFFECTS -> Items.POTION; case LOWHP -> Items.POPPY;
            case SPRINT -> Items.LEATHER_BOOTS; case BRIGHT -> Items.TORCH; case RESPAWN -> Items.TOTEM_OF_UNDYING;
            case BLOCKBOX -> Items.GLASS; case REACH -> Items.STICK; case ARROWS -> Items.SPECTRAL_ARROW; case KILLFX -> Items.BLAZE_ROD;
            case DEATH -> Items.SKELETON_SKULL; case DURA -> Items.ANVIL; case FOOD -> Items.BREAD; case COPYPOS -> Items.PAPER; case STOPWATCH -> Items.REPEATER;
        };
    }
    private final Map<Config.Mod, Float> lift = new EnumMap<>(Config.Mod.class);

    private void layout() {
        w = Math.min(480, width-12); h = Math.min(290, height-12);
        x = (width-w)/2 + offX; y = (height-h)/2 + offY;
    }
    private List<Config.Mod> visible() {
        var list = new ArrayList<Config.Mod>();
        String q = query.toLowerCase();
        for (var m : Config.Mod.values())
            if (q.isEmpty() ? m.category.equals(CATS[tab]) : m.title.toLowerCase().contains(q)) list.add(m);
        return list;
    }
    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x+w && my >= y && my < y+h;
    }
    private int cardW() { return (w-108-6)/2; }

    @Override public void renderBackground(DrawContext g, int mx, int my, float d) {
        g.fill(0, 0, width, height, 0xC0000000);
    }

    @Override public void render(DrawContext g, int mx, int my, float delta) {
        super.render(g, mx, my, delta);
        layout();
        float t = Math.min(1, (System.currentTimeMillis()-opened)/280f);
        y += (int)(30*Math.pow(1-t, 3));
        // свечение и окно
        Hud.round(g, x-1, y-1, w+2, h+2, 11, 0xFF2A2A2A);
        Hud.round(g, x, y, w, h, 10, 0xFF000000);
        g.fill(x+10, y, x+w-10, y+2, 0xFF00FF66);
        g.drawText(textRenderer, "HealVisuals", x+16, y+18, 0xFF00FF66, true);

        float want = y+44+tab*26;
        tabY = tabY < 0 ? want : tabY + (want-tabY)*0.3f;
        if (query.isEmpty()) Hud.round(g, x+10, (int)tabY, 80, 22, 6, 0xFF222222);
        for (int i = 0; i < CATS.length; i++) {
            if (in(mx,my,x+10,y+44+i*26,80,22)) Hud.round(g, x+10, y+44+i*26, 80, 22, 6, 0xFF141414);
            g.drawText(textRenderer, CATS[i], x+20, y+51+i*26, 0xFFFFFFFF, true);
        }
        for (int i = 0; i < Config.THEMES.length; i++) {
            int dx = x+12+i*16;
            if (i == Config.theme) Hud.round(g, dx-2, y+h-22, 14, 14, 7, 0xFFFFFFFF);
            Hud.round(g, dx, y+h-20, 10, 10, 5, 0xFF000000 | Config.THEMES[i][0]);
        }
        Hud.round(g, x+102, y+10, w-112, 20, 6, 0xFF121212);
        g.drawText(textRenderer, query.isEmpty() ? "Поиск: начни печатать..." : query+"_", x+110, y+16, query.isEmpty() ? 0xFFFFFFFF : 0xFFFFFFFF, false);

        var list = visible();
        int max = Math.max(0, (list.size()+1)/2*42 - (h-44));
        target = Math.max(0, Math.min(max, target));
        scroll += (target-scroll)*0.3f;
        g.enableScissor(x+100, y+36, x+w-4, y+h-8);
        for (int i = 0; i < list.size(); i++) {
            var m = list.get(i);
            int cx = x+102+(i%2)*(cardW()+6), cy = y+36+(i/2)*42-(int)scroll;
            float a = anim.getOrDefault(m, m.on ? 1f : 0f);
            a += ((m.on ? 1 : 0)-a)*0.2f;
            anim.put(m, a);
            boolean hover = in(mx,my,cx,cy,cardW(),38) && in(mx,my,x+100,y+36,w-104,h-44);
            float l = lift.getOrDefault(m, 0f);
            l += ((hover ? 1 : 0)-l)*0.25f;
            lift.put(m, l);
            if (l > 0.05f) Hud.round(g, cx-1, cy-1, cardW()+2, 40, 9, Config.flow(i*0.08f, (int)(120*l)));
            Hud.round(g, cx, cy, cardW(), 38, 8, 0xFF2A2A2A);
            Hud.round(g, cx+1, cy+1, cardW()-2, 36, 7, 0xFF000000);
            if (a > 0.05f) {
                g.fill(cx, cy+9, cx+2, cy+29, Config.flow(i*0.08f, (int)(255*a)));
            }
            g.drawText(textRenderer, textRenderer.trimToWidth(m.title, cardW()-60), cx+31, cy+9, 0xFFFFFFFF, true);
            g.drawText(textRenderer, textRenderer.trimToWidth(m.desc, cardW()-60), cx+31, cy+22, 0xFFFFFFFF, false);
            Hud.round(g, cx+6, cy+9, 20, 20, 6, Config.flow(i*0.08f, (int)(40+90*a)));
            g.drawItem(new net.minecraft.item.ItemStack(icon(m)), cx+8, cy+11-(int)(l*2));
            int sx = cx+cardW()-28;
            Hud.round(g, sx, cy+14, 20, 10, 5, a > 0.5f ? Config.flow(0,255) : 0xA0000000);
            Hud.round(g, sx+1+(int)(10*a), cy+15, 8, 8, 4, 0xFFFFFFFF);
        }
        g.disableScissor();
        long on = Arrays.stream(Config.Mod.values()).filter(m -> m.on).count();
        g.drawText(textRenderer, "Вкл: "+on+"/"+Config.Mod.values().length, x+14, y+h-38, 0xFFFFFFFF, false);
    }

    @Override public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int button = click.button();
        if (button != 0) return false;
        layout();
        for (int i = 0; i < CATS.length; i++)
            if (in(mx,my,x+10,y+44+i*26,80,22)) { tab = i; query = ""; target = scroll = 0; return true; }
        for (int i = 0; i < Config.THEMES.length; i++)
            if (in(mx,my,x+10+i*16,y+h-22,14,14)) { Config.theme = i; return true; }
        if (in(mx,my,x,y,100,40)) { dragging = true; return true; }
        if (!in(mx,my,x+100,y+36,w-104,h-44)) return false;
        var list = visible();
        for (int i = 0; i < list.size(); i++)
            if (in(mx,my,x+102+(i%2)*(cardW()+6), y+36+(i/2)*42-(int)scroll, cardW(), 38)) {
                list.get(i).on = !list.get(i).on;
                return true;
            }
        return false;
    }
    @Override public boolean mouseDragged(Click click, double dx, double dy) {
        if (dragging) { offX += (int)dx; offY += (int)dy; }
        return dragging;
    }
    @Override public boolean mouseReleased(Click click) { dragging = false; return true; }
    @Override public boolean mouseScrolled(double mx, double my, double hx, double v) { target -= (float)(v*28); return true; }
    @Override public boolean charTyped(CharInput input) {
        if (query.length() < 24) { query += input.asString(); target = scroll = 0; }
        return true;
    }
    @Override public boolean keyPressed(KeyInput input) {
        if (input.key() == 259 && !query.isEmpty()) { query = query.substring(0, query.length()-1); return true; }
        return super.keyPressed(input);
    }
    @Override public void removed() { Config.save(); }
    @Override public boolean shouldPause() { return false; }
}

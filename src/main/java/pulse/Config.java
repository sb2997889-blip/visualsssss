package pulse;

import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.*;
import java.util.*;

public class Config {
    public enum Mod {
        HP_BAR("HP над головой","Числа и полоска","Визуалы",true),
        TRAIL("Трейл","Лента за спиной","Визуалы",true),
        HAT("China Hat","Конус над головой","Визуалы",true),
        HALO("Нимб","Светящееся кольцо","Визуалы",false),
        ORBS("Орбиты","Огни вокруг тебя","Визуалы",false),
        JUMP("Кольца прыжка","Волна под ногами","Визуалы",true),
        HIT("Кольца удара","Волна при атаке","Визуалы",true),
        DAMAGE("Цифры урона","Сколько HP снято","Визуалы",true),
        TARGET_RING("Кольцо на цели","Скользит по мобу","Визуалы",true),
        TARGET_HUD("Target HUD","Инфо о цели","HUD",true),
        INFO("Инфо-панель","FPS и пинг","HUD",true),
        COORDS("Координаты","Позиция и сторона","HUD",true),
        ARMOR("Броня","Прочность","HUD",true),
        KEYS("Keystrokes","Нажатые клавиши","HUD",true),
        CROSSHAIR("Прицел","Цветная точка","HUD",false),
        CPS("CPS","Клики в секунду","HUD",true),
        SPEED("Скорость","Блоков в секунду","HUD",false),
        CLOCK("Часы","Реальное время","HUD",false),
        EFFECTS("Эффекты","Зелья и таймеры","HUD",true),
        LOWHP("Мало HP","Красные края","HUD",true),
        SPRINT("Авто-спринт","Бег без клавиши","Утилиты",false),
        BRIGHT("Fullbright","Видно в темноте","Утилиты",false),
        RESPAWN("Авто-респавн","Возрождение сразу","Утилиты",false),
        BLOCKBOX("Подсветка блока","Блок под прицелом","Визуалы",false),
        REACH("Радиус удара","Круг в 3 блока","Визуалы",false),
        ARROWS("Следы снарядов","Траектория полёта","Визуалы",true),
        KILLFX("Эффект убийства","Кольца над врагом","Визуалы",true),
        DEATH("Метка смерти","Где ты умер","Утилиты",false),
        DURA("Прочность","Сигнал о поломке","Утилиты",true),
        FOOD("Напоминание о еде","Когда мало сытости","Утилиты",true),
        COPYPOS("Копировать XYZ","Клавиша H","Утилиты",true),
        STOPWATCH("Секундомер","Клавиша J","Утилиты",true);
        public final String title, desc, category; public boolean on;
        Mod(String t, String d, String c, boolean o) { title=t; desc=d; category=c; on=o; }
    }
    public static final int[][] THEMES = {{0x8B5CF6,0x22D3EE},{0xFF4D8D,0xFFB36B},{0x34D399,0x3B82F6},{0xFF3B3B,0x7C3AED},{0xFFFFFF,0x93C5FD},{0xFFC83D,0xE63946}};
    public static int theme;

    public static int color(float t, int alpha) {
        int a=THEMES[theme][0], b=THEMES[theme][1];
        int r=(int)((a>>16&255)+((b>>16&255)-(a>>16&255))*t);
        int g=(int)((a>>8&255)+((b>>8&255)-(a>>8&255))*t);
        int bl=(int)((a&255)+((b&255)-(a&255))*t);
        return alpha<<24 | r<<16 | g<<8 | bl;
    }
    public static int flow(float offset, int alpha) {
        double s = System.currentTimeMillis()/700.0 + offset*Math.PI*2;
        return color((float)(Math.sin(s)*0.5+0.5), alpha);
    }
    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("healvisuals.properties"); }
    public static void load() {
        try (var in = Files.newInputStream(file())) {
            var p = new Properties(); p.load(in);
            for (Mod m : Mod.values()) m.on = Boolean.parseBoolean(p.getProperty(m.name(), ""+m.on));
            theme = Math.floorMod(Integer.parseInt(p.getProperty("theme","0")), THEMES.length);
        } catch (Exception ignored) {}
    }
    public static void save() {
        var p = new Properties();
        for (Mod m : Mod.values()) p.setProperty(m.name(), ""+m.on);
        p.setProperty("theme", ""+theme);
        try (var out = Files.newOutputStream(file())) { p.store(out, "HealVisuals"); } catch (Exception ignored) {}
    }
}

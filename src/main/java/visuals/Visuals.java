package visuals;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import org.lwjgl.glfw.GLFW;

public class Visuals implements ClientModInitializer {
    static final Map<String, Module> MODULES = new LinkedHashMap<>();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("myvisuals.properties");
    private static KeyMapping menuKey;

    private static Module add(String name, String cat, net.minecraft.world.item.Item icon, String description) {
        Module m = new Module(name, cat, icon, description);
        MODULES.put(name, m);
        return m;
    }

    static {
        add("TargetESP", "Visuals", Items.ENDER_EYE, "Метка на цели рядом").mode("Style", "Square", "Circle", "Ghosts", "Diamonds", "Helix", "Stars", "Crown").color().num("Speed", 1, 0.5f, 3, 0.25f).num("Range", 3.5f, 3, 4, 0.5f).num("Size", 1, 0.5f, 2, 0.1f).on();
        add("JumpCircles", "Visuals", Items.SLIME_BALL, "Круги от прыжков").color().num("Radius", 1.5f, 0.5f, 3, 0.1f).num("Width", 0.18f, 0.05f, 0.5f, 0.01f).on();
        add("Trails", "Visuals", Items.BLAZE_POWDER, "Неоновый след (F5 и FreeLook)").color().num("Length", 1, 0.5f, 3, 0.1f).num("Height", 1.5f, 0.5f, 2, 0.1f);
        add("ChinaHat", "Visuals", Items.TURTLE_HELMET, "Неоновая шляпа").color().num("Size", 0.6f, 0.4f, 1.2f, 0.05f).num("Tall", 0.35f, 0.1f, 0.8f, 0.05f);
        add("BlockOverlay", "Visuals", Items.GLASS, "Обводка блока").color().num("Width", 1, 0.5f, 3, 0.25f).num("Fill", 0.15f, 0, 0.6f, 0.05f).on();
        add("Hitboxes", "Visuals", Items.ITEM_FRAME, "Красивые хитбоксы рядом, без расширения").color().num("Width", 1, 0.5f, 3, 0.25f).num("Fill", 0.15f, 0, 0.6f, 0.05f);
        add("Crosshair", "Visuals", Items.SPYGLASS, "Свой прицел").color().num("Size", 4, 1, 12, 1).num("Gap", 2, 0, 8, 1).num("Thickness", 1, 1, 4, 1).mode("Dot", "Off", "On");
        add("HitSound", "Visuals", Items.NOTE_BLOCK, "Заменяет звук удара").mode("Hit", "Bell", "Orb", "Pling", "Chime", "Anvil", "Pig", "Villager", "Cat", "Pop", "Chicken").mode("Kill", "LevelUp", "Thunder", "Totem", "Off").num("Volume", 1, 0.1f, 1, 0.05f).num("Pitch", 1, 0.5f, 2, 0.05f);
        add("HitParticles", "Visuals", Items.NETHER_STAR, "Частицы с физикой").mode("Type", "Hearts", "Snow", "Dollars", "Lightning").color().num("Count", 8, 2, 25, 1).num("Size", 1, 0.5f, 2.5f, 0.1f).num("Gravity", 1, 0.2f, 2, 0.1f).num("Life", 3, 1, 6, 0.5f);
        add("KillEffects", "Visuals", Items.TRIDENT, "Эффект на месте смерти цели").mode("Effect", "Lightning", "Soul", "Sink", "Explosion", "Tornado", "Hearts", "Dollars", "Snow").color();
        add("Aura", "Visuals", Items.AMETHYST_SHARD, "Свечение вокруг тебя (F5)").color().num("Radius", 0.8f, 0.4f, 1.5f, 0.05f).num("Count", 3, 1, 6, 1);
        add("ItemPhysics", "Visuals", Items.APPLE, "Предметы лежат на земле").num("Size", 1, 0.5f, 2, 0.1f);
        add("HandCustomizer", "Visuals", Items.LEATHER, "Положение рук и взмах").num("Left X", 0, -1, 1, 0.05f).num("Left Y", 0, -1, 1, 0.05f).num("Left Z", 0, -1, 1, 0.05f).num("Left Size", 1, 0.3f, 1.7f, 0.05f).num("Right X", 0, -1, 1, 0.05f).num("Right Y", 0, -1, 1, 0.05f).num("Right Z", 0, -1, 1, 0.05f).num("Right Size", 1, 0.3f, 1.7f, 0.05f).mode("Swing", "Vanilla", "Slant", "Spin", "Push").num("Power", 1, 0.2f, 2, 0.1f);
        add("HandGlow", "Visuals", Items.GLOW_BERRIES, "Неоновый контур вокруг рук").color().num("Power", 0.6f, 0.1f, 1, 0.05f).num("Width", 18, 6, 32, 1);
        add("MotionBlur", "Visuals", Items.PHANTOM_MEMBRANE, "Размытие в движении").num("Strength", 0.5f, 0.1f, 0.85f, 0.05f);
        add("NoFire", "Visuals", Items.FLINT_AND_STEEL, "Убрать или опустить огонь").num("Height", 0.3f, 0, 1, 0.05f);
        add("ItemNameTags", "Visuals", Items.OAK_SIGN, "Названия предметов на земле").color().num("Range", 12, 4, 32, 1).num("Size", 1, 0.5f, 2, 0.1f).num("Background", 0.5f, 0, 1, 0.05f).mode("Font", "Shadow", "Plain", "Bold");
        add("ItemGlow", "Visuals", Items.GLOWSTONE_DUST, "Свечение вокруг предметов").color().num("Power", 0.6f, 0.1f, 1, 0.05f).num("Radius", 0.45f, 0.2f, 1.2f, 0.05f);
        add("SmoothScreens", "Visuals", Items.CHEST, "Плавный чат и инвентарь").num("Time", 0.25f, 0.1f, 0.6f, 0.05f).on();
        add("ScreenFilter", "Visuals", Items.PAINTING, "Цветной фильтр и виньетка").color().num("Tint", 0.08f, 0, 0.3f, 0.01f).num("Vignette", 0.5f, 0, 1, 0.05f);
        add("DamageTint", "Visuals", Items.REDSTONE, "Виньетка при уроне").color().num("Power", 0.6f, 0.1f, 1, 0.05f).num("Time", 0.6f, 0.2f, 2, 0.1f);
        add("DamageRipple", "Visuals", Items.HEART_OF_THE_SEA, "Волны по экрану при уроне").color().num("Width", 2, 1, 6, 1).num("Speed", 1, 0.5f, 2, 0.1f);
        add("DamageIndicator", "Visuals", Items.IRON_SWORD, "Цифры урона").color().num("Size", 1, 0.5f, 2, 0.1f).num("Time", 1, 0.5f, 3, 0.1f);
        add("HitMarker", "Visuals", Items.ARROW, "Крестик при ударе").color().num("Size", 6, 3, 14, 1);

        add("Watermark", "HUD", Items.NAME_TAG, "Название и ник").at(0.01f, 0.01f).color().on();
        add("FPS", "HUD", Items.CLOCK, "Кадры в секунду").at(0.01f, 0.08f).on();
        add("Coords", "HUD", Items.COMPASS, "Координаты").at(0.01f, 0.15f).on();
        add("PotionHUD", "HUD", Items.POTION, "Время эффектов").at(0.01f, 0.24f).on();
        add("Keystrokes", "HUD", Items.STONE_BUTTON, "Нажатые клавиши").at(0.02f, 0.62f).color().on();
        add("TargetHUD", "HUD", Items.PLAYER_HEAD, "Ник, HP и предмет цели").at(0.56f, 0.58f).color().num("Range", 4, 3, 4, 0.5f).on();
        add("ArmorHUD", "HUD", Items.DIAMOND_CHESTPLATE, "Броня").at(0.62f, 0.85f);
        add("Ping", "HUD", Items.REPEATER, "Задержка").at(0.12f, 0.08f);
        add("Speed", "HUD", Items.SUGAR, "Скорость").at(0.12f, 0.15f);
        add("Clock", "HUD", Items.DAYLIGHT_DETECTOR, "Реальное время").at(0.22f, 0.01f);
        add("Session", "HUD", Items.BOOK, "Время в игре").at(0.22f, 0.08f);
        add("TotemCounter", "HUD", Items.TOTEM_OF_UNDYING, "Сколько тотемов").at(0.42f, 0.8f);
        add("ArrowCounter", "HUD", Items.BOW, "Сколько стрел").at(0.52f, 0.8f);
        add("Combo", "HUD", Items.DIAMOND_SWORD, "Удары подряд").at(0.44f, 0.3f);
        add("ArmorWarning", "HUD", Items.ANVIL, "Броня ломается").at(0.42f, 0.2f);
        add("LowHP", "HUD", Items.GOLDEN_APPLE, "Мало здоровья").at(0.42f, 0.7f);

        add("TotemSwap", "Utility", Items.SHIELD, "Тотем в руку по кнопке").bind(GLFW.GLFW_KEY_R);
        add("AutoPotion", "Utility", Items.SPLASH_POTION, "Бросает взрывное зелье из хотбара").bind(GLFW.GLFW_KEY_G);
        add("Waypoints", "Utility", Items.LODESTONE, "Метки, кнопка открывает список").color().mode("DeathPoint", "On", "Off").bind(GLFW.GLFW_KEY_Y).on();
        add("FreeLook", "Utility", Items.ENDER_PEARL, "Осмотр на удержании").bind(GLFW.GLFW_KEY_LEFT_ALT).on();
        add("Zoom", "Utility", Items.GLOW_INK_SAC, "Плавное приближение").num("Power", 4, 2, 8, 0.5f).num("Smooth", 10, 3, 25, 1).bind(GLFW.GLFW_KEY_C).on();
        add("ToggleSprint", "Utility", Items.FEATHER, "Всегда бежать");

        add("FullBright", "World", Items.GLOWSTONE, "Видно в темноте");
        add("WorldCustomizer", "World", Items.GRASS_BLOCK, "Туман, небо и время").mode("Fog", "Vanilla", "Red", "Blue", "Purple", "Green", "White", "Pink", "Cyan").mode("Sky", "Vanilla", "Red", "Blue", "Purple", "Green", "White", "Pink", "Cyan").mode("Time", "Vanilla", "Day", "Sunset", "Night").num("FogDistance", 1, 0.25f, 2, 0.05f);

        add("Fat", "Troll", Items.PORKCHOP, "Ты толстый (видно в F5)").num("Belly", 2, 1.2f, 4, 0.1f);
        add("TotemTroll", "Troll", Items.CARVED_PUMPKIN, "Кнопка меняет тотем на лицо").num("Size", 1, 0.5f, 2, 0.1f).bind(GLFW.GLFW_KEY_F);
    }

    static Module m(String name) { return MODULES.get(name); }
    public static boolean on(String name) { return MODULES.get(name).enabled; }
    public static float setting(String name, int i) { return MODULES.get(name).get(i); }
    public static String option(String name, int i) { return MODULES.get(name).pick(i); }

    public static int palette(String name) {
        return switch (name) {
            case "Pink" -> 0xFF60C0;
            case "Orange" -> 0xFF9020;
            case "Cyan" -> 0x20E0FF;
            case "Yellow" -> 0xFFE030;
            case "Blue" -> 0x3080FF;
            case "Purple" -> 0xA040FF;
            case "Green" -> 0x30FF80;
            case "White" -> 0xFFFFFF;
            case "Rainbow" -> Mth.hsvToRgb((System.currentTimeMillis() % 3000) / 3000f, 0.7f, 1f);
            default -> 0xFF2838;
        };
    }

    static boolean keyDown(int key) {
        return key >= 0 && InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key);
    }

    public static boolean zooming() {
        return on("Zoom") && Minecraft.getInstance().screen == null && keyDown(m("Zoom").key);
    }

    static void save() {
        Properties p = new Properties();
        for (Module m : MODULES.values()) {
            p.setProperty(m.name, m.enabled + "," + m.key + "," + m.x + "," + m.y + "," + m.scale);
            for (Module.Setting s : m.settings) p.setProperty(m.name + "." + s.name, String.valueOf(s.value));
        }
        try (Writer w = Files.newBufferedWriter(FILE, StandardCharsets.UTF_8)) {
            p.store(w, "My Visuals");
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(FILE, StandardCharsets.UTF_8)) {
            p.load(r);
            for (Module m : MODULES.values()) {
                String v = p.getProperty(m.name);
                if (v == null) continue;
                String[] a = v.split(",");
                m.enabled = Boolean.parseBoolean(a[0]);
                m.key = Integer.parseInt(a[1]);
                m.x = Float.parseFloat(a[2]);
                m.y = Float.parseFloat(a[3]);
                m.scale = Float.parseFloat(a[4]);
                for (Module.Setting s : m.settings) {
                    String sv = p.getProperty(m.name + "." + s.name);
                    if (sv != null) s.value = Float.parseFloat(sv);
                }
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    @Override
    public void onInitializeClient() {
        load();
        Waypoints.load();
        // пока F занята TotemTroll, ванильная смена рук не срабатывает
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            Module troll = m("TotemTroll");
            if (troll.enabled && troll.key >= 0 && mc.options.keySwapOffhand.matches(troll.key, 0))
                while (mc.options.keySwapOffhand.consumeClick()) { }
        });
        menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("Open Menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Swino-Visuals"));
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        Hud.register();
        World.register();
        Combat.register();
        Extras.register();
        Post.register();
    }

    private void tick(Minecraft mc) {
        while (menuKey.consumeClick()) mc.setScreen(new MenuScreen());
        if (mc.player == null || mc.level == null) return;
        for (Module m : new ArrayList<>(MODULES.values())) {
            boolean down = mc.screen == null && keyDown(m.key);
            if (down && !m.keyWasDown) press(mc, m);
            m.keyWasDown = down;
        }
        FreeLook.tick(mc);
        if (on("ToggleSprint")) mc.options.keySprint.setDown(true);
        if (on("WorldCustomizer")) {
            String t = option("WorldCustomizer", 2);
            if (!t.equals("Vanilla")) mc.level.setDayTime(t.equals("Day") ? 6000 : t.equals("Sunset") ? 12500 : 18000);
        }
    }

    private void press(Minecraft mc, Module m) {
        switch (m.name) {
            case "FreeLook", "Zoom" -> { }
            case "TotemSwap" -> { if (m.enabled) Combat.swapTotem(mc); }
            case "Waypoints" -> { if (m.enabled) mc.setScreen(new Waypoints.ListScreen()); }
            case "AutoPotion" -> { if (m.enabled) Extras.throwPotion(mc); }
            case "TotemTroll" -> { if (m.enabled) Extras.face = (Extras.face + 1) % 6; }
            default -> { m.enabled = !m.enabled; if (m.name.equals("ToggleSprint") && !m.enabled) mc.options.keySprint.setDown(false); save(); }
        }
    }
}

package dev.xardas.nekorolibrary.client;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Function;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import dev.xardas.nekorolibrary.NekoroLibrary;

/**
 * The Nekoro menus: every mod registers its menu here on the client, and the frame (NekoroMenu, NekoroContainerMenu)
 * shows a side button for each one. Also the dots in the survival inventory that open the menus.
 * <p>
 * Order of the menus of the Nekoro mods: Skills 10, Vitals 20, Rewards 30, Shop 40, Collection 50, Settings 90.
 */
public final class NekoroMenus {
    private NekoroMenus() { }

    /**
     * One menu. id: also the lang key nekoro.menu.&lt;id&gt; of its side button. open: makes the menu's screen, going back
     * to the given parent (it may return a screen that waits for the server). available: false hides the menu (e.g. the
     * server has it off). dotColor: a color when the menu has something to show on its inventory dot, 0 otherwise.
     */
    public record Menu(String id, int order, Function<Screen, Screen> open, BooleanSupplier available, IntSupplier dotColor,
                       Supplier<List<Component>> dotTooltip) {
        public static Menu of(String id, int order, Function<Screen, Screen> open) {
            return new Menu(id, order, open, () -> true, () -> 0, List::of);
        }

        public Menu available(BooleanSupplier available) {
            return new Menu(id, order, open, available, dotColor, dotTooltip);
        }

        /** The menu's inventory dot: its color (0 = nothing to show) and tooltip lines. */
        public Menu dot(IntSupplier color, Supplier<List<Component>> tooltip) {
            return new Menu(id, order, open, available, color, tooltip);
        }
    }

    private static final List<Menu> MENUS = new ArrayList<>();
    /** The main menu opened last, for the inventory dot. */
    private static String last = "";

    /** Adds a menu (once per id; called from a mod's client setup). */
    public static synchronized void register(Menu menu) {
        MENUS.removeIf(m -> m.id().equals(menu.id()));
        MENUS.add(menu);
        MENUS.sort(Comparator.comparingInt(Menu::order));
    }

    private static boolean shown(Menu menu) {
        try {
            return menu.available().getAsBoolean();
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** The ids of the menus offered now, in order. */
    public static List<String> menuIds() {
        List<String> out = new ArrayList<>();
        for (Menu menu : MENUS) if (shown(menu)) out.add(menu.id());
        return out;
    }

    private static Screen create(Menu menu, Screen parent) {
        try {
            return menu.open().apply(parent);
        } catch (RuntimeException e) {
            NekoroLibrary.LOGGER.warn("Could not open the Nekoro menu {}", menu.id(), e);
            return null;
        }
    }

    /** Opens a menu by id, going back to parent; false when it could not be opened. */
    public static boolean open(String id, Screen parent) {
        for (Menu menu : MENUS) {
            if (!menu.id().equals(id) || !shown(menu)) continue;
            Screen screen = create(menu, parent);
            if (screen == null) return false;
            Minecraft.getInstance().setScreen(screen);
            return true;
        }
        return false;
    }

    /** Opens the menu used last (or the first one), going back to parent. */
    public static void openLast(Screen parent) {
        Screen screen = null;
        for (Menu menu : MENUS) if (menu.id().equals(last) && shown(menu)) screen = create(menu, parent);
        for (int i = 0; screen == null && i < MENUS.size(); i++) if (shown(MENUS.get(i))) screen = create(MENUS.get(i), parent);
        if (screen == null) return;
        NekoroMenu.playClick();
        Minecraft.getInstance().setScreen(screen);
    }

    static void opened(String id) {
        last = id;
    }

    // ----- the inventory dots (user, 2026-12-03)
    // The settings menu switches between one dot, one dot plus a dot for each menu with something to show (the
    // default), and a dot per menu.

    public static final String DOTS_ONE = "one", DOTS_ALERTS = "alerts", DOTS_ALL = "all";
    private static final int MAIN_COLOR = 0xFFC080FF, PLAIN_COLOR = 0xFFB0B0C8;
    /** The first dot's place next to the player in the inventory, from the window's corner; the next ones 7 lower. */
    public static final int DOT_X = 68, DOT_Y = 10, DOT_STEP = 7;
    private static String dotMode;

    private static Path dotsFile() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/Nekoro/Library/menus.json");
    }

    /** one, alerts or all; kept in config/Nekoro/Library/menus.json. */
    public static String dotMode() {
        if (dotMode == null) {
            String mode = DOTS_ALERTS;
            try {
                Path file = dotsFile();
                if (Files.exists(file)) {
                    JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
                    if (json.has("dots")) mode = json.get("dots").getAsString();
                }
            } catch (Exception ignored) {
                // a broken file keeps the default
            }
            dotMode = List.of(DOTS_ONE, DOTS_ALERTS, DOTS_ALL).contains(mode) ? mode : DOTS_ALERTS;
        }
        return dotMode;
    }

    public static void setDotMode(String mode) {
        dotMode = mode;
        try {
            Path file = dotsFile();
            Files.createDirectories(file.getParent());
            Files.writeString(file, "{\n  \"dots\": \"" + mode + "\"\n}\n");
        } catch (Exception e) {
            NekoroLibrary.LOGGER.warn("Could not save config/Nekoro/Library/menus.json", e);
        }
    }

    /** The next mode of the switch: Alerts, Every menu, One. */
    public static String nextDotMode() {
        String mode = dotMode();
        return mode.equals(DOTS_ALERTS) ? DOTS_ALL : mode.equals(DOTS_ALL) ? DOTS_ONE : DOTS_ALERTS;
    }

    private static int dotColor(Menu menu) {
        try {
            return menu.dotColor().getAsInt();
        } catch (RuntimeException e) {
            return 0;
        }
    }

    private static List<Component> dotTooltip(Menu menu) {
        List<Component> lines;
        try {
            lines = menu.dotTooltip().get();
        } catch (RuntimeException e) {
            lines = List.of();
        }
        return lines == null || lines.isEmpty() ? List.of(Component.translatable("nekoro.menu." + menu.id())) : lines;
    }

    /** One dot: its color, tooltip and the menu it opens (null: the menu used last). */
    private record Dot(int color, List<Component> tooltip, Menu menu) { }

    private static List<Dot> dots() {
        List<Dot> out = new ArrayList<>();
        if (MENUS.isEmpty()) return out;
        String mode = dotMode();
        if (!mode.equals(DOTS_ALL)) {
            List<Component> lines = new ArrayList<>();
            lines.add(Component.translatable("nekoro.menu.dot"));
            // a single dot still lists in its tooltip what the menus have to show
            if (mode.equals(DOTS_ONE)) {
                for (Menu menu : MENUS) if (shown(menu) && dotColor(menu) != 0) lines.addAll(dotTooltip(menu));
            }
            out.add(new Dot(MAIN_COLOR, lines, null));
        }
        if (mode.equals(DOTS_ONE)) return out;
        for (Menu menu : MENUS) {
            if (!shown(menu)) continue;
            int color = dotColor(menu);
            if (color == 0 && mode.equals(DOTS_ALERTS)) continue;
            out.add(new Dot(color != 0 ? color : PLAIN_COLOR, dotTooltip(menu), menu));
        }
        return out;
    }

    /** Draws the dots; left and top are the inventory window's corner. */
    static void renderDots(GuiGraphics g, int left, int top, int mouseX, int mouseY) {
        List<Dot> dots = dots();
        for (int i = 0; i < dots.size(); i++) {
            int x = left + DOT_X, y = top + DOT_Y + i * DOT_STEP;
            g.pose().pushPose();
            g.pose().translate(0, 0, 200);
            g.fill(x, y, x + 5, y + 5, 0xFF202020);
            g.fill(x + 1, y + 1, x + 4, y + 4, 0xFF000000 | dots.get(i).color());
            g.pose().popPose();
            if (overDot(x, y, mouseX, mouseY)) {
                g.renderComponentTooltip(Minecraft.getInstance().font, dots.get(i).tooltip(), mouseX, mouseY);
            }
        }
    }

    /** True when a click on a dot opened a menu. */
    static boolean clickDots(Screen screen, int left, int top, double mouseX, double mouseY, int button) {
        if (button != 0) return false;
        List<Dot> dots = dots();
        for (int i = 0; i < dots.size(); i++) {
            if (!overDot(left + DOT_X, top + DOT_Y + i * DOT_STEP, mouseX, mouseY)) continue;
            Menu menu = dots.get(i).menu();
            if (menu == null) {
                openLast(screen);
            } else {
                Screen opened = create(menu, screen);
                if (opened == null) return false;
                NekoroMenu.playClick();
                Minecraft.getInstance().setScreen(opened);
            }
            return true;
        }
        return false;
    }

    private static boolean overDot(int x, int y, double mouseX, double mouseY) {
        return mouseX >= x - 1 && mouseX <= x + 5 && mouseY >= y - 1 && mouseY <= y + 5;
    }
}

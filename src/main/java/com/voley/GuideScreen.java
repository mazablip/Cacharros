package com.voley;

import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/**
 * La Caja de Pandora abierta: tres compartimentos (pizarra de entrenador, cuaderno de campo y códice),
 * a la izquierda los iconos de sus fichas y debajo el bicho en 3D, a la derecha la explicación.
 */
public class GuideScreen extends Screen {
    private static final int W = 300;
    private static final int H = 180;
    private static final int TAB_W = 88;
    private static final int TAB_H = 18;
    private static final int CELL = 22;
    private static final int COLS = 4;
    private static final int TEXT_X = 113;
    private static final int TEXT_Y = 30;
    private static final int TEXT_W = 172;
    private static final int LINES = 14;

    /** Colores de cada compartimento: pestaña, rótulo de la pestaña, título, texto y selección. */
    private record Theme(int tab, int tabText, int title, int text, int accent) {
    }

    private static final Theme[] THEMES = {
            new Theme(0xFF966537, 0xFFF4F1E4, 0xFFFFE27A, 0xFFE4EEE4, 0xFFFFE27A),
            new Theme(0xFF708444, 0xFFF4EED4, 0xFF4A2F17, 0xFF3B2A1A, 0xFF6B8E23),
            new Theme(0xFF785424, 0xFFFFE9A8, 0xFFFFD873, 0xFFEAD9B8, 0xFFC98CFF)};

    /** Tamaño en pantalla de cada bicho (píxeles por bloque). */
    private static final Map<String, Integer> SCALES = Map.of("dolphin", 30, "crow", 72, "sparrow", 100,
            "vulture", 44, "pegasus", 30, "phoenix", 15, "basking_shark", 14);

    private static int lastSection;
    private static final int[] lastEntry = new int[Guide.SECTIONS.size()];

    private final Map<EntityType<?>, LivingEntity> models = new HashMap<>();
    private int section;
    private int entry;
    private int scroll;
    private int ticks;
    private float turn;
    private boolean turning;

    public GuideScreen(EntityType<?> focus) {
        super(Component.translatable("item.voley.pandora_box"));
        int[] found = focus == null ? null : Guide.find(focus);
        section = found != null ? found[0] : lastSection;
        entry = found != null ? found[1] : lastEntry[section];
        remember();
    }

    public Guide.Entry entry() {
        return Guide.SECTIONS.get(section).entries().get(entry);
    }

    public void show(int newSection, int newEntry) {
        section = newSection;
        entry = newEntry;
        scroll = 0;
        turn = 0;
        remember();
    }

    private void remember() {
        lastSection = section;
        lastEntry[section] = entry;
    }

    @Override
    protected void init() {
        if (ticks == 0) play(SoundEvents.ENDER_CHEST_OPEN, 1.5f);
    }

    private void play(SoundEvent sound, float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch));
    }

    @Override
    public void tick() {
        ticks++;
        for (LivingEntity model : models.values()) model.tickCount++;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private int left() {
        return (width - W) / 2;
    }

    private int top() {
        return (height - H - TAB_H) / 2 + TAB_H;
    }

    private List<FormattedCharSequence> lines() {
        Component text = Component.translatable("guide.voley." + entry().id() + ".text",
                Component.keybind("key.voley.phoenix_fire"));
        return font.split(text, TEXT_W);
    }

    private int maxScroll() {
        return Math.max(0, lines().size() - LINES);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g, mouseX, mouseY, partial);
        int x = left();
        int y = top();
        Theme theme = THEMES[section];
        boolean dark = section != 1;

        for (int i = 0; i < THEMES.length; i++) {
            int tx = x + 10 + i * (TAB_W + 4);
            int ty = y - TAB_H + (i == section ? 0 : 3);
            g.fill(tx + 1, ty, tx + TAB_W - 1, ty + 1, 0xFF000000);
            g.fill(tx, ty + 1, tx + TAB_W, y, 0xFF000000);
            g.fill(tx + 1, ty + 1, tx + TAB_W - 1, y, THEMES[i].tab());
            if (i != section) g.fill(tx + 1, ty + 1, tx + TAB_W - 1, y, 0x66000000);
            Component name = Component.translatable("gui.voley.guide.section." + Guide.SECTIONS.get(i).id());
            g.drawCenteredString(font, name, tx + TAB_W / 2, ty + 5, THEMES[i].tabText());
        }
        g.blit(ResourceLocation.fromNamespaceAndPath(Voley.ID, "textures/gui/guide/" + Guide.SECTIONS.get(section).id() + ".png"),
                x, y, 0, 0, W, H, W, H);

        List<Guide.Entry> entries = Guide.SECTIONS.get(section).entries();
        Component hovered = null;
        for (int i = 0; i < entries.size(); i++) {
            int cx = x + 14 + (i % COLS) * CELL;
            int cy = y + 14 + (i / COLS) * CELL;
            boolean over = mouseX >= cx && mouseX < cx + 20 && mouseY >= cy && mouseY < cy + 20;
            g.fill(cx, cy, cx + 20, cy + 20, i == entry ? theme.accent() : over ? 0x55FFFFFF : 0x33000000);
            if (i == entry) g.fill(cx + 1, cy + 1, cx + 19, cy + 19, dark ? 0xFF2A2430 : 0xFFF3E8C8);
            g.renderItem(new ItemStack(entries.get(i).items().get(0)), cx + 2, cy + 2);
            if (over) hovered = Component.translatable("guide.voley." + entries.get(i).id());
        }

        drawSubject(g, x + 14, y + 86, 88, 82);

        g.drawString(font, Component.translatable("guide.voley." + entry().id()).withStyle(s -> s.withBold(true)),
                x + TEXT_X, y + 14, theme.title(), dark);
        g.fill(x + TEXT_X, y + 25, x + TEXT_X + TEXT_W, y + 26, theme.accent());
        List<FormattedCharSequence> lines = lines();
        for (int i = 0; i < LINES && i + scroll < lines.size(); i++) {
            g.drawString(font, lines.get(i + scroll), x + TEXT_X, y + TEXT_Y + i * 10, theme.text(), false);
        }
        if (maxScroll() > 0) {
            int track = LINES * 10;
            int thumb = Math.max(12, track * LINES / lines.size());
            int at = (track - thumb) * scroll / maxScroll();
            g.fill(x + W - 12, y + TEXT_Y, x + W - 10, y + TEXT_Y + track, 0x33000000);
            g.fill(x + W - 12, y + TEXT_Y + at, x + W - 10, y + TEXT_Y + at + thumb, theme.accent());
        }
        if (hovered != null) g.renderTooltip(font, hovered, mouseX, mouseY);
    }

    /** El bicho en 3D, balanceándose (se puede girar arrastrando), o el objeto en grande. */
    private void drawSubject(GuiGraphics g, int x, int y, int w, int h) {
        Guide.Entry shown = entry();
        LivingEntity model = shown.mob() == null ? null : model(shown.mob());
        g.enableScissor(x, y, x + w, y + h);
        if (model != null) {
            float yaw = 180 + 60 + Mth.sin(ticks * 0.035f) * 20 + turn;
            model.setYRot(yaw);
            model.yRotO = yaw;
            model.yBodyRot = model.yBodyRotO = yaw;
            model.yHeadRot = model.yHeadRotO = yaw;
            InventoryScreen.renderEntityInInventory(g, x + w / 2f, y + h - 10, SCALES.getOrDefault(shown.id(), 30),
                    new Vector3f(), Axis.ZP.rotationDegrees(180), null, model);
        } else {
            ItemStack stack = new ItemStack(shown.items().get((ticks / 20) % shown.items().size()));
            g.pose().pushPose();
            g.pose().translate(x + w / 2f - 24, y + h / 2f - 24 + Mth.sin(ticks * 0.08f) * 2, 0);
            g.pose().scale(3, 3, 1);
            g.renderItem(stack, 0, 0);
            g.pose().popPose();
        }
        g.disableScissor();
    }

    /** Una criatura de muestra: existe solo para dibujarla, no está en el mundo. */
    private LivingEntity model(EntityType<?> type) {
        return models.computeIfAbsent(type, t -> {
            if (!(t.create(minecraft.level) instanceof LivingEntity living)) return null;
            living.setOnGround(true);
            if (living instanceof Pegasus pegasus) {
                // Uno vistoso: pelo blanco, crin rosa y alas lila.
                pegasus.setColor(PegasusGenes.COAT, 0);
                pegasus.setColor(PegasusGenes.MANE, 10);
                pegasus.setColor(PegasusGenes.WINGS, 11);
            }
            return living;
        });
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int x = left();
        int y = top();
        for (int i = 0; i < THEMES.length; i++) {
            int tx = x + 10 + i * (TAB_W + 4);
            if (mouseX >= tx && mouseX < tx + TAB_W && mouseY >= y - TAB_H && mouseY < y) {
                if (i != section) {
                    show(i, lastEntry[i]);
                    play(SoundEvents.BOOK_PAGE_TURN, 0.8f);
                }
                return true;
            }
        }
        for (int i = 0; i < Guide.SECTIONS.get(section).entries().size(); i++) {
            int cx = x + 14 + (i % COLS) * CELL;
            int cy = y + 14 + (i / COLS) * CELL;
            if (mouseX >= cx && mouseX < cx + 20 && mouseY >= cy && mouseY < cy + 20) {
                show(section, i);
                play(SoundEvents.BOOK_PAGE_TURN, 1.1f);
                return true;
            }
        }
        turning = mouseX >= x + 14 && mouseX < x + 102 && mouseY >= y + 86 && mouseY < y + 168;
        return turning;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (turning) turn += (float) dragX * 2;
        return turning;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY) * 2, 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scan)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }
}

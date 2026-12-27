package com.ipoleksenko.oddhatch.client;

import com.ipoleksenko.oddhatch.book.BestiaryEntryData;
import com.ipoleksenko.oddhatch.book.BestiaryPlayerStats;
import com.ipoleksenko.oddhatch.book.BestiaryRegistry;
import com.ipoleksenko.oddhatch.book.BestiaryTabData;
import com.ipoleksenko.oddhatch.compat.VersionCompat;
import com.ipoleksenko.oddhatch.core.egg.EggTextureResolver;
import com.ipoleksenko.oddhatch.core.egg.IncubationCondition;
import com.ipoleksenko.oddhatch.core.egg.IncubationConditionEvaluator;
import com.ipoleksenko.oddhatch.core.egg.IncubationEnvironmentSnapshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Set;

/**
 * Living Bestiary book screen.
 * Shows mod tabs when more than one mod adds entries, a 2x3 grid of 3D mob cards
 * on the left (silhouettes until tamed), and a rotatable preview, egg badge,
 * short stats, habitat hint, and clickable variant thumbnails on the right.
 */
public class LivingBestiaryScreen extends BestiaryScreenBase {
    private static final int BOOK_WIDTH = 384;
    private static final int BOOK_HEIGHT = 212;

    private static final int ENTRIES_PER_PAGE = 6; // 2 cols × 3 rows
    private static final int CARD_COLS = 2;
    private static final int CARD_W = 82;
    private static final int CARD_H = 51;
    private static final int CARD_GAP_X = 6;
    private static final int CARD_GAP_Y = 6;

    private static final int VARIANTS_PER_PAGE = 12; // 6 cols × 2 rows
    private static final int VAR_COLS = 6;
    private static final int VAR_W = 26;
    private static final int VAR_H = 23;
    private static final int VAR_GAP = 3;

    private static final int MAX_TAB_WIDTH = 92;
    private static final int MIN_TAB_WIDTH = 38;
    private static final int TAB_GAP = 2;
    private static final int TAB_ARROW_W = 14;
    private List<BestiaryTabData> tabs = List.of();
    private int tabScrollOffset = 0;
    private int activeTabIndex = 0;
    private int activePage = 0;
    private int selectedEntryIndex = 0;
    private int variantPage = 0;
    private String selectedVariant = null;

    // Interactive 3D hero rotation state
    private float heroYaw = 26.0f;
    private float heroPitch = -12.0f;
    private boolean userRotated = false;
    private boolean draggingHero = false;

    private boolean scrollActiveIntoView = true;
    private int leftPos;
    private int topPos;

    public LivingBestiaryScreen() {
        super(Component.translatable("item.oddhatch.living_bestiary"));
    }

    @Override
    protected void init() {
        this.tabs = BestiaryRegistry.buildLiveTabs();
        if (activeTabIndex >= tabs.size()) activeTabIndex = 0;
        this.leftPos = (this.width - BOOK_WIDTH) / 2;
        this.topPos = Math.max(20, (this.height - BOOK_HEIGHT) / 2);
        rebuildControls();
    }

    public void selectEntity(String entityId) {
        for (int ti = 0; ti < tabs.size(); ti++) {
            var entries = tabs.get(ti).entries();
            for (int ei = 0; ei < entries.size(); ei++) {
                if (entries.get(ei).entityId().equals(entityId)) {
                    activeTabIndex = ti;
                    activePage = ei / ENTRIES_PER_PAGE;
                    selectedEntryIndex = ei;
                    variantPage = 0;
                    scrollActiveIntoView = true;
                    resetHeroAndVariant();
                    rebuildControls();
                    return;
                }
            }
        }
    }

    private void resetHeroAndVariant() {
        selectedVariant = null;
        heroYaw = 26.0f;
        heroPitch = -12.0f;
        userRotated = false;
        draggingHero = false;
    }

    private int heroX0() { return leftPos + BOOK_WIDTH / 2 + 10; }
    private int heroY0() { return topPos + 8; }
    private int heroX1() { return heroX0() + 118; }
    private int heroY1() { return heroY0() + 72; }

    private void rebuildControls() {
        clearWidgets();

        // Dynamic mod tabs fitted strictly inside the book width with scrolling arrows when needed
        if (tabs.size() > 1) {
            int stripLeft = leftPos + 4;
            int stripRight = leftPos + BOOK_WIDTH - 4;
            int stripW = stripRight - stripLeft;
            int totalFullW = 0;
            int[] tabWidths = new int[tabs.size()];
            String[] tabLabels = new String[tabs.size()];
            for (int i = 0; i < tabs.size(); i++) {
                String full = tabs.get(i).modId();
                String display = compactTabLabel(full, MAX_TAB_WIDTH - 10);
                int naturalW = Math.max(MIN_TAB_WIDTH, this.font.width(display) + 10);
                tabWidths[i] = Math.min(MAX_TAB_WIDTH, naturalW);
                tabLabels[i] = trimToWidth(display, tabWidths[i] - 8);
                totalFullW += (i > 0 ? TAB_GAP : 0) + tabWidths[i];
            }

            boolean needsScroll = totalFullW > stripW;
            int tabX = needsScroll ? (stripLeft + TAB_ARROW_W + TAB_GAP) : stripLeft;
            int availW = needsScroll ? (stripW - 2 * (TAB_ARROW_W + TAB_GAP)) : stripW;

            if (!needsScroll) {
                tabScrollOffset = 0;
            } else {
                if (tabScrollOffset >= tabs.size()) tabScrollOffset = Math.max(0, tabs.size() - 1);
                if (scrollActiveIntoView) {
                    if (activeTabIndex < tabScrollOffset) tabScrollOffset = activeTabIndex;
                    while (tabScrollOffset < activeTabIndex) {
                        int span = 0;
                        int count = 0;
                        for (int i = tabScrollOffset; i <= activeTabIndex; i++) {
                            int w = tabWidths[i];
                            if (count > 0 && span + TAB_GAP + w > availW) break;
                            span += (count > 0 ? TAB_GAP : 0) + w;
                            count++;
                        }
                        if (tabScrollOffset + count > activeTabIndex) break;
                        tabScrollOffset++;
                    }
                }
            }
            scrollActiveIntoView = false;

            int usedW = 0;
            int endTab = tabScrollOffset;
            while (endTab < tabs.size()) {
                int w = tabWidths[endTab];
                int needed = (endTab > tabScrollOffset ? TAB_GAP : 0) + w;
                if (endTab > tabScrollOffset && usedW + needed > availW) break;
                usedW += needed;
                endTab++;
            }

            if (needsScroll) {
                Button tPrev = Button.builder(Component.literal("<"), b -> {
                    if (tabScrollOffset > 0) { tabScrollOffset--; rebuildControls(); }
                }).bounds(stripLeft, topPos - 18, TAB_ARROW_W, 16).build();
                tPrev.active = tabScrollOffset > 0;
                addRenderableWidget(tPrev);
            }

            for (int i = tabScrollOffset; i < endTab; i++) {
                int idx = i;
                String fullModId = tabs.get(i).modId();
                Button tabBtn = Button.builder(Component.literal(tabLabels[i]), b -> {
                    activeTabIndex = idx;
                    activePage = 0;
                    selectedEntryIndex = 0;
                    variantPage = 0;
                    scrollActiveIntoView = true;
                    resetHeroAndVariant();
                    rebuildControls();
                }).bounds(tabX, topPos - 18, tabWidths[i], 16).tooltip(Tooltip.create(Component.literal(fullModId))).build();
                tabBtn.active = (idx != activeTabIndex);
                addRenderableWidget(tabBtn);
                tabX += tabWidths[i] + TAB_GAP;
            }

            if (needsScroll) {
                Button tNext = Button.builder(Component.literal(">"), b -> {
                    if (tabScrollOffset < tabs.size() - 1) { tabScrollOffset++; rebuildControls(); }
                }).bounds(stripRight - TAB_ARROW_W, topPos - 18, TAB_ARROW_W, 16).build();
                tNext.active = endTab < tabs.size();
                addRenderableWidget(tNext);
            }
        }

        // Left page pagination
        BestiaryTabData tab = currentTab();
        int totalPages = tab == null ? 1 : Math.max(1, (tab.entries().size() + ENTRIES_PER_PAGE - 1) / ENTRIES_PER_PAGE);
        Button prevBtn = Button.builder(Component.literal("<"), b -> {
            if (activePage > 0) {
                activePage--;
                selectedEntryIndex = activePage * ENTRIES_PER_PAGE;
                variantPage = 0;
                resetHeroAndVariant();
                rebuildControls();
            }
        }).bounds(leftPos + 12, topPos + BOOK_HEIGHT - 20, 20, 14).build();
        prevBtn.active = activePage > 0;
        addRenderableWidget(prevBtn);

        Button nextBtn = Button.builder(Component.literal(">"), b -> {
            if (activePage + 1 < totalPages) {
                activePage++;
                selectedEntryIndex = activePage * ENTRIES_PER_PAGE;
                variantPage = 0;
                resetHeroAndVariant();
                rebuildControls();
            }
        }).bounds(leftPos + 162, topPos + BOOK_HEIGHT - 20, 20, 14).build();
        nextBtn.active = activePage + 1 < totalPages;
        addRenderableWidget(nextBtn);

        // Left page clickable hitboxes for every mob card
        if (tab != null) {
            int start = activePage * ENTRIES_PER_PAGE;
            int end = Math.min(tab.entries().size(), start + ENTRIES_PER_PAGE);
            for (int i = start; i < end; i++) {
                int entryIdx = i;
                int local = i - start;
                int col = local % CARD_COLS;
                int row = local / CARD_COLS;
                int cx = leftPos + 12 + col * (CARD_W + CARD_GAP_X);
                int cy = topPos + 21 + row * (CARD_H + CARD_GAP_Y);
                addRenderableWidget(createCardHitbox(cx, cy, CARD_W, CARD_H, () -> {
                    this.selectedEntryIndex = entryIdx;
                    this.variantPage = 0;
                    resetHeroAndVariant();
                    rebuildControls();
                }));
            }
        }

        // Right page variant hitboxes for previewing unlocked variants.
        BestiaryEntryData entry = currentEntry();
        if (entry != null) {
            BestiaryPlayerStats st = BestiaryClientState.getStatsFor(entry.entityId());
            List<String> variants = entry.knownVariants();
            int rx = leftPos + BOOK_WIDTH / 2 + 10;
            int ry = topPos + 8;
            int vStart = variantPage * VARIANTS_PER_PAGE;
            int vEnd = Math.min(variants.size(), vStart + VARIANTS_PER_PAGE);
            int baseVy = ry + 140;
            for (int vi = vStart; vi < vEnd; vi++) {
                String variant = variants.get(vi);
                if (!st.getUnlockedVariants().contains(variant)) continue;
                int local = vi - vStart;
                int vCol = local % VAR_COLS;
                int vRow = local / VAR_COLS;
                int vx0 = rx + vCol * (VAR_W + VAR_GAP);
                int vy0 = baseVy + vRow * (VAR_H + VAR_GAP);
                addRenderableWidget(createCardHitbox(vx0, vy0, VAR_W, VAR_H, () -> {
                    this.selectedVariant = variant;
                }));
            }

            if (variants.size() > VARIANTS_PER_PAGE) {
                int varPages = (variants.size() + VARIANTS_PER_PAGE - 1) / VARIANTS_PER_PAGE;
                int vxBtn = leftPos + BOOK_WIDTH - 46;
                int vyBtn = topPos + 134;
                Button vpPrev = Button.builder(Component.literal("<"), b -> {
                    if (variantPage > 0) {
                        variantPage--;
                        rebuildControls();
                    }
                }).bounds(vxBtn, vyBtn, 16, 12).build();
                vpPrev.active = variantPage > 0;
                addRenderableWidget(vpPrev);

                Button vpNext = Button.builder(Component.literal(">"), b -> {
                    if (variantPage + 1 < varPages) {
                        variantPage++;
                        rebuildControls();
                    }
                }).bounds(vxBtn + 19, vyBtn, 16, 12).build();
                vpNext.active = variantPage + 1 < varPages;
                addRenderableWidget(vpNext);
            }
        }
    }

    private BestiaryTabData currentTab() {
        return tabs.isEmpty() ? null : tabs.get(Math.min(activeTabIndex, tabs.size() - 1));
    }

    private BestiaryEntryData currentEntry() {
        BestiaryTabData tab = currentTab();
        if (tab == null || tab.entries().isEmpty()) return null;
        return tab.entries().get(Math.min(selectedEntryIndex, tab.entries().size() - 1));
    }

    private String resolveActiveHeroVariant(BestiaryEntryData entry, BestiaryPlayerStats st) {
        if (!st.isDiscovered()) return "default";
        if (selectedVariant != null && st.getUnlockedVariants().contains(selectedVariant)) {
            return selectedVariant;
        }
        // Fall back to the first unlocked variant if "default" wasn't the one caught.
        for (String v : entry.knownVariants()) {
            if (st.getUnlockedVariants().contains(v)) {
                return v;
            }
        }
        return "default";
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (isLeftButton(event)) {
            double mx = event.x();
            double my = event.y();
            if (mx >= heroX0() && mx <= heroX1() && my >= heroY0() && my <= heroY1()) {
                this.draggingHero = true;
                this.userRotated = true;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.draggingHero) {
            this.heroYaw -= (float) dx * 1.6f;
            this.heroPitch = Math.max(-45.0f, Math.min(45.0f, this.heroPitch + (float) dy * 1.2f));
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.draggingHero) {
            this.draggingHero = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    protected void renderBestiary(GuiGraphicsExtractor g) {
        g.fill(0, 0, this.width, this.height, 0x99000000);

        // Outer leather cover & warm parchment two-page spread
        g.fill(leftPos - 4, topPos - 4, leftPos + BOOK_WIDTH + 4, topPos + BOOK_HEIGHT + 4, 0xFF4A2E1B);
        g.fill(leftPos - 2, topPos - 2, leftPos + BOOK_WIDTH + 2, topPos + BOOK_HEIGHT + 2, 0xFF6E472C);
        g.fill(leftPos, topPos, leftPos + BOOK_WIDTH, topPos + BOOK_HEIGHT, 0xFFF2E4C6);
        int spine = leftPos + BOOK_WIDTH / 2;
        g.fill(spine - 3, topPos, spine + 3, topPos + BOOK_HEIGHT, 0xFFC5AF89);
        g.fill(spine - 1, topPos, spine + 1, topPos + BOOK_HEIGHT, 0xFF9F8863);

        BestiaryTabData tab = currentTab();
        if (tab != null) {
            g.text(this.font, Component.translatable("item.oddhatch.living_bestiary"), leftPos + 12, topPos + 7, 0xFF3E2817, false);
            int totalPages = Math.max(1, (tab.entries().size() + ENTRIES_PER_PAGE - 1) / ENTRIES_PER_PAGE);
            drawCenteredNoShadow(g, (activePage + 1) + "/" + totalPages, leftPos + 97, topPos + BOOK_HEIGHT - 17, 0xFF5C4028);

            // Left page: 2×3 grid of 3D mob cards
            int start = activePage * ENTRIES_PER_PAGE;
            int end = Math.min(tab.entries().size(), start + ENTRIES_PER_PAGE);
            int mx = this.lastMouseX;
            int my = this.lastMouseY;
            for (int i = start; i < end; i++) {
                int local = i - start;
                int col = local % CARD_COLS;
                int row = local / CARD_COLS;
                int cx = leftPos + 12 + col * (CARD_W + CARD_GAP_X);
                int cy = topPos + 21 + row * (CARD_H + CARD_GAP_Y);
                BestiaryEntryData cardEntry = tab.entries().get(i);
                BestiaryPlayerStats cardStats = BestiaryClientState.getStatsFor(cardEntry.entityId());
                boolean discovered = cardStats.isDiscovered();
                boolean selected = (i == selectedEntryIndex);
                boolean hovered = mx >= cx && mx <= cx + CARD_W && my >= cy && my <= cy + CARD_H;

                int borderColor = selected ? 0xFFD9A32B : (hovered ? 0xFFA47A46 : (discovered ? 0xFF7B5F3E : 0xFF5A4C47));
                int vpBg = discovered ? 0xFFE8DAC0 : 0xFF3E3533;
                int labelBg = discovered ? 0xFFF0E4CA : 0xFF4D423F;
                int labelColor = discovered ? 0xFF2A1B0E : 0xFFC9BCB4;

                g.fill(cx, cy, cx + CARD_W, cy + CARD_H, borderColor);
                g.fill(cx + 1, cy + 1, cx + CARD_W - 1, cy + CARD_H - 13, vpBg);
                g.fill(cx + 1, cy + CARD_H - 12, cx + CARD_W - 1, cy + CARD_H - 1, labelBg);

                boolean rendered = BestiaryEntityPreview.renderEntityInBox(
                    g, cardEntry.entityId(), "default",
                    cx + 2, cy + 2, cx + CARD_W - 2, cy + CARD_H - 14,
                    24.0f, -10.0f, !discovered
                );
                if (!rendered) {
                    g.centeredText(this.font, Component.literal(discovered ? "•" : "?"), cx + CARD_W / 2, cy + 13, discovered ? 0xFF5C4028 : 0xFF8A7B75);
                }

                String cardLabel = discovered ? localizeEntity(cardEntry.entityId()) : "???";
                if (cardEntry.rareGiantVariant() && discovered) cardLabel = cardLabel + " ★";
                cardLabel = trimToWidth(cardLabel, CARD_W - 6);
                drawCenteredNoShadow(g, cardLabel, cx + CARD_W / 2, cy + CARD_H - 10, labelColor);
            }
        }

        // Right page details panel
        BestiaryEntryData entry = currentEntry();
        if (entry != null) {
            BestiaryPlayerStats st = BestiaryClientState.getStatsFor(entry.entityId());
            boolean discovered = st.isDiscovered();
            String activeVariant = resolveActiveHeroVariant(entry, st);
            int rx = spine + 10;
            int ry = topPos + 8;
            int pageRight = leftPos + BOOK_WIDTH - 10;

            // Large rotatable 3D hero viewport
            int vpX0 = heroX0();
            int vpY0 = heroY0();
            int vpX1 = heroX1();
            int vpY1 = heroY1();
            g.fill(vpX0 - 1, vpY0 - 1, vpX1 + 1, vpY1 + 1, discovered ? 0xFF6B533B : 0xFF5A4C47);
            g.fill(vpX0, vpY0, vpX1, vpY1, discovered ? 0xFFE8DAC0 : 0xFF3E3533);

            float drawYaw = this.heroYaw;
            float drawPitch = this.heroPitch;
            if (!this.userRotated) {
                float phase = (System.currentTimeMillis() % 8000L) / 8000.0f * (float) (Math.PI * 2.0);
                drawYaw = 26.0f + (float) Math.sin(phase) * 20.0f;
            }
            boolean heroRendered = BestiaryEntityPreview.renderEntityInBox(
                g, entry.entityId(), activeVariant,
                vpX0 + 2, vpY0 + 2, vpX1 - 2, vpY1 - 2,
                drawYaw, drawPitch, !discovered
            );
            if (!heroRendered) {
                g.centeredText(this.font, Component.literal(discovered ? "•" : "?"), (vpX0 + vpX1) / 2, (vpY0 + vpY1) / 2 - 4, discovered ? 0xFF5C4028 : 0xFF8A7B75);
            }
            if (!this.userRotated) {
                String dragHint = "↻";
                g.text(this.font, Component.literal(dragHint), vpX1 - 9, vpY0 + 3, discovered ? 0xFF7B5F3E : 0xFF9E908A, false);
            }

            // Egg texture preview badge
            int badgeX = vpX1 + 10;
            int badgeY = ry + 8;
            g.fill(badgeX - 2, badgeY - 2, badgeX + 34, badgeY + 34, 0xFF6B533B);
            g.fill(badgeX - 1, badgeY - 1, badgeX + 33, badgeY + 33, 0xFFEEE0C4);
            Identifier eggSprite = EggTextureClientResolver.resolveIconTexture(entry.textureKey());
            try {
                g.blit(eggSprite, badgeX, badgeY, badgeX + 32, badgeY + 32, 0.0f, 1.0f, 0.0f, 1.0f);
            } catch (Exception ignored) {
                g.fill(badgeX, badgeY, badgeX + 32, badgeY + 32, 0xFF2B2B2B);
            }

            Component statusText = Component.translatable(discovered ? "gui.oddhatch.status_tamed" : "gui.oddhatch.status_locked");
            int pillBg = discovered ? 0xFF3E7A36 : 0xFF4D423F;
            int pillFg = discovered ? 0xFFEFFFF0 : 0xFFDCD2CC;
            g.fill(badgeX - 2, badgeY + 40, badgeX + 34, badgeY + 52, pillBg);
            g.centeredText(this.font, statusText, badgeX + 16, badgeY + 42, pillFg);

            // Title, stats, and habitat hint.
            int textW = pageRight - rx;
            if (!discovered) {
                g.text(this.font, Component.literal("???"), rx, ry + 76, 0xFF3E2817, false);
            } else {
                String title = localizeEntity(entry.entityId());
                if (entry.rareGiantVariant()) title = title + " ★";
                g.text(this.font, trimToWidth(title, textW), rx, ry + 76, 0xFF2A1B0E, false);
            }

            Identifier eid = Identifier.parse(entry.entityId());
            boolean isBoss = com.ipoleksenko.oddhatch.api.OddhatchApi.isBossEntity(eid);
            String statsLine = isBoss
                ? Component.translatable("gui.oddhatch.stat_hatched", st.getHatchedCount()).getString()
                : Component.translatable("gui.oddhatch.stat_hatched", st.getHatchedCount()).getString()
                    + "   " + Component.translatable("gui.oddhatch.stat_bred", st.getBredCount()).getString();
            g.text(this.font, trimToWidth(statsLine, textW), rx, ry + 96, 0xFF3E2817, false);

            IncubationCondition cond = com.ipoleksenko.oddhatch.api.OddhatchApi.selectDisplayCondition(entry.entityId());
            String habitatStr = Component.translatable(cond.hintKey()).getString();
            g.text(this.font, trimToWidth(habitatStr, textW), rx, ry + 107, 0xFF6E4E24, false);

            // Clickable 3D variant thumbnails
            List<String> variants = entry.knownVariants();
            int unlockedCount = 0;
            for (String v : variants) {
                if (st.getUnlockedVariants().contains(v)) unlockedCount++;
            }
            String varHeader = Component.translatable("gui.oddhatch.variants_header").getString()
                + " (" + unlockedCount + "/" + variants.size() + ")";
            g.text(this.font, trimToWidth(varHeader, textW - 42), rx, ry + 128, 0xFF2A1B0E, false);

            int vStart = variantPage * VARIANTS_PER_PAGE;
            int vEnd = Math.min(variants.size(), vStart + VARIANTS_PER_PAGE);
            int baseVy = ry + 140;
            for (int vi = vStart; vi < vEnd; vi++) {
                String variant = variants.get(vi);
                boolean unlocked = st.getUnlockedVariants().contains(variant);
                boolean isSelected = unlocked && variant.equals(activeVariant);
                int local = vi - vStart;
                int vCol = local % VAR_COLS;
                int vRow = local / VAR_COLS;
                int vx0 = rx + vCol * (VAR_W + VAR_GAP);
                int vy0 = baseVy + vRow * (VAR_H + VAR_GAP);
                int vx1 = vx0 + VAR_W;
                int vy1 = vy0 + VAR_H;

                int vBorder = isSelected ? 0xFFD9A32B : (unlocked ? 0xFF3E7A36 : 0xFF5A4C47);
                int vBg = unlocked ? 0xFFD9E9C6 : 0xFF3E3533;
                g.fill(vx0, vy0, vx1, vy1, vBorder);
                g.fill(vx0 + 1, vy0 + 1, vx1 - 1, vy1 - 1, vBg);

                boolean vRendered = BestiaryEntityPreview.renderEntityInBox(
                    g, entry.entityId(), variant,
                    vx0 + 1, vy0 + 1, vx1 - 1, vy1 - 1,
                    28.0f, -10.0f, !unlocked
                );
                if (!vRendered) {
                    g.centeredText(this.font, Component.literal(unlocked ? "✓" : "?"), (vx0 + vx1) / 2, vy0 + 8, unlocked ? 0xFF1F4F1C : 0xFF8A7B75);
                }
                if (unlocked) {
                    g.fill(vx1 - 6, vy0 + 1, vx1 - 1, vy0 + 6, 0xFF3E7A36);
                    g.fill(vx1 - 5, vy0 + 3, vx1 - 4, vy0 + 4, 0xFFFFFFFF);
                    g.fill(vx1 - 4, vy0 + 4, vx1 - 3, vy0 + 5, 0xFFFFFFFF);
                    g.fill(vx1 - 3, vy0 + 2, vx1 - 2, vy0 + 4, 0xFFFFFFFF);
                }
            }
        }
    }

    private void drawCenteredNoShadow(GuiGraphicsExtractor g, String text, int cx, int y, int color) {
        g.text(this.font, Component.literal(text), cx - this.font.width(text) / 2, y, color, false);
    }

    private String compactTabLabel(String fullModId, int maxLabelW) {
        if (this.font.width(fullModId) <= maxLabelW) return fullModId;
        int us = fullModId.indexOf('_');
        if (us > 1 && us + 1 < fullModId.length()) {
            String prefix = fullModId.substring(0, us + 1);
            int shared = 0;
            for (BestiaryTabData t : tabs) {
                if (t.modId().startsWith(prefix)) shared++;
            }
            if (shared > 1) {
                return fullModId.charAt(0) + "_" + fullModId.substring(us + 1);
            }
        }
        return fullModId;
    }

    private String trimToWidth(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) return text;
        String ellipsis = "..";
        return this.font.plainSubstrByWidth(text, Math.max(8, maxWidth - this.font.width(ellipsis))) + ellipsis;
    }

    private static String localizeEntity(String entityId) {
        Identifier id = Identifier.parse(entityId);
        return BuiltInRegistries.ENTITY_TYPE.getOptional(id)
            .map(t -> t.getDescription().getString())
            .orElse(id.getPath());
    }

    public static void openScreen() {
        VersionCompat.openBestiaryScreen();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

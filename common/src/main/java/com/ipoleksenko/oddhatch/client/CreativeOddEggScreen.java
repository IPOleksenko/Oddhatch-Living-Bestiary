package com.ipoleksenko.oddhatch.client;

import com.ipoleksenko.oddhatch.OddhatchConstants;
import com.ipoleksenko.oddhatch.api.EggOriginType;
import com.ipoleksenko.oddhatch.api.OddhatchApi;
import com.ipoleksenko.oddhatch.book.BestiaryVariantCatalogue;
import com.ipoleksenko.oddhatch.core.egg.EggTextureResolver;
import com.ipoleksenko.oddhatch.core.egg.OddEggData;
import com.ipoleksenko.oddhatch.platform.PlatformServices;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

/**
 * Book-style Creative Odd Egg editor matching the Living Bestiary layout.
 * Lets creative players search mobs across mod tabs, rotate a 3D preview,
 * pick a variant, toggle instant hatch / start tamed / juvenile scale, and
 * edit variable attributes when a mob actually has randomized stats (like horses).
 */
public class CreativeOddEggScreen extends BestiaryScreenBase {
    private static final int BOOK_WIDTH = 384;
    private static final int BOOK_HEIGHT = 212;

    private static final int ENTRIES_PER_PAGE = 6; // 2 cols × 3 rows
    private static final int CARD_COLS = 2;
    private static final int CARD_W = 82;
    private static final int CARD_H = 50;
    private static final int CARD_GAP_X = 6;
    private static final int CARD_GAP_Y = 5;

    private static final int VARIANTS_PER_PAGE = 12; // 6 cols × 2 rows
    private static final int VAR_COLS = 6;
    private static final int VAR_W = 26;
    private static final int VAR_H = 22;
    private static final int VAR_GAP = 3;

    private static final int STAT_ROWS = 3;

    private record ModTab(String modId, List<String> entities) {}

    private static final int MAX_TAB_WIDTH = 92;
    private static final int MIN_TAB_WIDTH = 38;
    private static final int TAB_GAP = 2;
    private static final int TAB_ARROW_W = 14;
    private final List<String> allEntities = new ArrayList<>();
    private List<ModTab> tabs = List.of();
    private int tabScrollOffset = 0;
    private int activeTabIndex = 0;
    private int activePage = 0;
    private int selectedEntryIndex = 0;

    private List<String> variants = List.of("default");
    private int variantPage = 0;
    private String selectedVariant = "default";

    private List<VariableAttributeDetector.VariableAttr> variableAttrs = List.of();
    private final Map<String, Double> overrides = new LinkedHashMap<>();
    private boolean statsView = false;
    private int statScroll = 0;

    private boolean instantHatch = true;
    private boolean startTamed = false;
    private float startScale = 0.40f;

    // Interactive 3D hero rotation state
    private float heroYaw = 26.0f;
    private float heroPitch = -12.0f;
    private boolean userRotated = false;
    private boolean draggingHero = false;

    private boolean scrollActiveIntoView = true;
    private EditBox searchBox;
    private String searchQuery = "";
    private int leftPos;
    private int topPos;

    public CreativeOddEggScreen(OddEggData initial) {
        super(Component.translatable("item.oddhatch.creative_odd_egg"));
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            Identifier key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
            if (type.getCategory() == MobCategory.MISC) {
                String s = key.toString();
                if (!OddhatchConstants.VANILLA_BOSSES.contains(s)
                    && !OddhatchConstants.ENTITY_GIANT.equals(s)
                    && !OddhatchConstants.SPECIAL_MISC_ENTITIES.contains(s)
                    && OddhatchApi.getMergedRule(s).isEmpty()) {
                    continue;
                }
            }
            allEntities.add(key.toString());
        }
        allEntities.sort(String::compareTo);
        rebuildTabs("");

        if (initial != null) {
            selectEntity(initial.resolvedEntity().toString(), initial.variantHint().orElse("default"));
            overrides.putAll(initial.attributeOverrides());
            this.startTamed = initial.startTamed();
            this.instantHatch = initial.hatchDuration() <= 100;
            this.startScale = initial.startingScaleOverride().orElse(0.40f);
        } else {
            refreshSelectedEntity("default");
        }
    }

    private void rebuildTabs(String query) {
        String low = query.trim().toLowerCase(Locale.ROOT);
        Map<String, List<String>> byMod = new TreeMap<>((a, b) -> {
            if (a.equals(b)) return 0;
            if (a.equals("minecraft")) return -1;
            if (b.equals("minecraft")) return 1;
            return a.compareTo(b);
        });
        for (String id : allEntities) {
            if (!low.isEmpty() && !id.toLowerCase(Locale.ROOT).contains(low)
                && !localizeEntity(id).toLowerCase(Locale.ROOT).contains(low)) {
                continue;
            }
            String ns = OddhatchConstants.namespaceOf(id);
            byMod.computeIfAbsent(ns, k -> new ArrayList<>()).add(id);
        }
        List<ModTab> next = new ArrayList<>();
        byMod.forEach((mod, list) -> {
            if (!list.isEmpty()) next.add(new ModTab(mod, list));
        });
        this.tabs = next;
        if (activeTabIndex >= tabs.size()) activeTabIndex = 0;
        activePage = 0;
        selectedEntryIndex = 0;
    }

    private void selectEntity(String entityId, String variant) {
        for (int ti = 0; ti < tabs.size(); ti++) {
            var list = tabs.get(ti).entities();
            int idx = list.indexOf(entityId);
            if (idx >= 0) {
                activeTabIndex = ti;
                activePage = idx / ENTRIES_PER_PAGE;
                selectedEntryIndex = idx;
                scrollActiveIntoView = true;
                refreshSelectedEntity(variant);
                return;
            }
        }
        refreshSelectedEntity("default");
    }

    private ModTab currentTab() {
        return tabs.isEmpty() ? null : tabs.get(Math.min(activeTabIndex, tabs.size() - 1));
    }

    private String currentEntityId() {
        ModTab tab = currentTab();
        if (tab == null || tab.entities().isEmpty()) return "minecraft:pig";
        return tab.entities().get(Math.min(selectedEntryIndex, tab.entities().size() - 1));
    }

    private void refreshSelectedEntity(String preserveVariant) {
        String id = currentEntityId();
        Set<String> vs = new LinkedHashSet<>();
        vs.addAll(BestiaryVariantCatalogue.getDefaultVariants(id));
        var rule = OddhatchApi.getMergedRuleData(id);
        if (rule != null) vs.addAll(rule.variants());
        if (vs.isEmpty()) vs.add("default");
        this.variants = new ArrayList<>(vs);
        this.selectedVariant = (preserveVariant != null && vs.contains(preserveVariant)) ? preserveVariant : this.variants.get(0);
        this.variantPage = Math.max(0, variants.indexOf(this.selectedVariant)) / VARIANTS_PER_PAGE;

        // Only show attribute overrides for mobs whose base stats vary per spawn.
        this.variableAttrs = VariableAttributeDetector.detect(id);
        this.statScroll = 0;
        if (this.variableAttrs.isEmpty()) {
            this.statsView = false;
        }
        this.heroYaw = 26.0f;
        this.heroPitch = -12.0f;
        this.userRotated = false;
        this.draggingHero = false;
        if (preserveVariant == null) {
            this.startScale = OddhatchApi.resolveStartingScale(Identifier.parse(id));
        }
    }

    private boolean usesNativeBabyScale(String entityId) {
        var preview = BestiaryEntityPreview.getPreviewEntity(entityId, "default");
        return preview instanceof net.minecraft.world.entity.AgeableMob
            || preview instanceof net.minecraft.world.entity.monster.zombie.Zombie;
    }

    private int heroX0() { return leftPos + BOOK_WIDTH / 2 + 10; }
    private int heroY0() { return topPos + 8; }
    private int heroX1() { return heroX0() + 118; }
    private int heroY1() { return heroY0() + 66; }

    @Override
    protected void init() {
        this.leftPos = (this.width - BOOK_WIDTH) / 2;
        this.topPos = Math.max(20, (this.height - BOOK_HEIGHT) / 2);
        rebuildControls();
    }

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
                    overrides.clear();
                    refreshSelectedEntity(null);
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

        // Left page search box
        searchBox = new EditBox(this.font, leftPos + 12, topPos + 6, 170, 14, Component.translatable("gui.oddhatch.creative_search"));
        searchBox.setValue(searchQuery);
        searchBox.setResponder(q -> {
            if (q.equals(searchQuery)) return;
            searchQuery = q;
            rebuildTabs(q);
            overrides.clear();
            refreshSelectedEntity("default");
            rebuildControls();
            if (searchBox != null) {
                this.setFocused(searchBox);
                searchBox.setFocused(true);
            }
        });
        addRenderableWidget(searchBox);

        // Left page 2×3 clickable 3D mob card hitboxes
        ModTab tab = currentTab();
        int totalPages = tab == null ? 1 : Math.max(1, (tab.entities().size() + ENTRIES_PER_PAGE - 1) / ENTRIES_PER_PAGE);
        if (tab != null) {
            int start = activePage * ENTRIES_PER_PAGE;
            int end = Math.min(tab.entities().size(), start + ENTRIES_PER_PAGE);
            for (int i = start; i < end; i++) {
                int entryIdx = i;
                int local = i - start;
                int col = local % CARD_COLS;
                int row = local / CARD_COLS;
                int cx = leftPos + 12 + col * (CARD_W + CARD_GAP_X);
                int cy = topPos + 23 + row * (CARD_H + CARD_GAP_Y);
                addRenderableWidget(createCardHitbox(cx, cy, CARD_W, CARD_H, () -> {
                    this.selectedEntryIndex = entryIdx;
                    this.overrides.clear();
                    refreshSelectedEntity(null);
                    rebuildControls();
                }));
            }
        }

        // Left page pagination
        Button prevBtn = Button.builder(Component.literal("<"), b -> {
            if (activePage > 0) {
                activePage--;
                selectedEntryIndex = activePage * ENTRIES_PER_PAGE;
                overrides.clear();
                refreshSelectedEntity("default");
                rebuildControls();
            }
        }).bounds(leftPos + 12, topPos + 189, 20, 14).build();
        prevBtn.active = activePage > 0;
        addRenderableWidget(prevBtn);

        Button nextBtn = Button.builder(Component.literal(">"), b -> {
            if (activePage + 1 < totalPages) {
                activePage++;
                selectedEntryIndex = activePage * ENTRIES_PER_PAGE;
                overrides.clear();
                refreshSelectedEntity("default");
                rebuildControls();
            }
        }).bounds(leftPos + 162, topPos + 189, 20, 14).build();
        nextBtn.active = activePage + 1 < totalPages;
        addRenderableWidget(nextBtn);

        // Right page controls
        int spine = leftPos + BOOK_WIDTH / 2;
        int rx = spine + 10;

        // Instant / Tamed toggles (localized)
        Component onOffInstant = Component.translatable(instantHatch ? "gui.oddhatch.on" : "gui.oddhatch.off");
        addRenderableWidget(Button.builder(Component.translatable("gui.oddhatch.creative_instant", onOffInstant), b -> {
            instantHatch = !instantHatch;
            rebuildControls();
        }).bounds(rx, topPos + 96, 82, 14).build());

        Component onOffTamed = Component.translatable(startTamed ? "gui.oddhatch.on" : "gui.oddhatch.off");
        addRenderableWidget(Button.builder(Component.translatable("gui.oddhatch.creative_tamed", onOffTamed), b -> {
            startTamed = !startTamed;
            rebuildControls();
        }).bounds(rx + 86, topPos + 96, 82, 14).build());

        // Start scale controls only apply to mobs scaled via Attributes.SCALE.
        if (!usesNativeBabyScale(currentEntityId())) {
            addRenderableWidget(Button.builder(Component.literal("-"), b -> {
                startScale = Math.max(0.15f, Math.round((startScale - 0.05f) * 100f) / 100f);
                rebuildControls();
            }).bounds(rx + 36, topPos + 112, 16, 13).build());
            addRenderableWidget(Button.builder(Component.literal("+"), b -> {
                startScale = Math.min(1.0f, Math.round((startScale + 0.05f) * 100f) / 100f);
                rebuildControls();
            }).bounds(rx + 92, topPos + 112, 16, 13).build());
        }

        // Only show Stats when the mob has variable attributes.
        if (!variableAttrs.isEmpty()) {
            Component label = statsView
                ? Component.translatable("gui.oddhatch.creative_variants_btn")
                : Component.translatable("gui.oddhatch.creative_stats_btn");
            addRenderableWidget(Button.builder(label, b -> {
                statsView = !statsView;
                rebuildControls();
            }).bounds(rx + 112, topPos + 112, 56, 13).build());
        }

        if (statsView && !variableAttrs.isEmpty()) {
            int end = Math.min(variableAttrs.size(), statScroll + STAT_ROWS);
            for (int i = statScroll; i < end; i++) {
                var attr = variableAttrs.get(i);
                int rowY = topPos + 136 + (i - statScroll) * 18;
                double step = computeStep(attr.defaultValue());
                addRenderableWidget(Button.builder(Component.literal("-"), b -> {
                    double cur = overrides.getOrDefault(attr.id(), attr.defaultValue());
                    double next = Math.max(attr.minValue(), cur - step);
                    overrides.put(attr.id(), Math.round(next * 1000.0) / 1000.0);
                    rebuildControls();
                }).bounds(rx + 116, rowY + 1, 16, 14).build());

                addRenderableWidget(Button.builder(Component.literal("+"), b -> {
                    double cur = overrides.getOrDefault(attr.id(), attr.defaultValue());
                    double next = Math.min(attr.maxValue(), cur + step);
                    overrides.put(attr.id(), Math.round(next * 1000.0) / 1000.0);
                    rebuildControls();
                }).bounds(rx + 134, rowY + 1, 16, 14).build());

                addRenderableWidget(Button.builder(Component.literal("R"), b -> {
                    overrides.remove(attr.id());
                    rebuildControls();
                }).bounds(rx + 152, rowY + 1, 16, 14).build());
            }
            if (variableAttrs.size() > STAT_ROWS) {
                addRenderableWidget(Button.builder(Component.literal("▲"), b -> {
                    if (statScroll > 0) { statScroll--; rebuildControls(); }
                }).bounds(rx + 134, topPos + 125, 16, 10).build());
                addRenderableWidget(Button.builder(Component.literal("▼"), b -> {
                    if (statScroll + STAT_ROWS < variableAttrs.size()) { statScroll++; rebuildControls(); }
                }).bounds(rx + 152, topPos + 125, 16, 10).build());
            }
        } else {
            // 6x2 variant thumbnails matching the Bestiary layout.
            int vStart = variantPage * VARIANTS_PER_PAGE;
            int vEnd = Math.min(variants.size(), vStart + VARIANTS_PER_PAGE);
            int baseVy = topPos + 136;
            for (int vi = vStart; vi < vEnd; vi++) {
                String variant = variants.get(vi);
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
                Button vpPrev = Button.builder(Component.literal("<"), b -> {
                    if (variantPage > 0) { variantPage--; rebuildControls(); }
                }).bounds(rx + 134, topPos + 125, 16, 10).build();
                vpPrev.active = variantPage > 0;
                addRenderableWidget(vpPrev);

                Button vpNext = Button.builder(Component.literal(">"), b -> {
                    if (variantPage + 1 < varPages) { variantPage++; rebuildControls(); }
                }).bounds(rx + 152, topPos + 125, 16, 10).build();
                vpNext.active = variantPage + 1 < varPages;
                addRenderableWidget(vpNext);
            }
        }

        // Bottom action: Save to Egg (matches prior Creative Odd Egg behavior)
        addRenderableWidget(Button.builder(Component.translatable("gui.oddhatch.creative_save"), b -> saveToEgg())
            .bounds(rx + 28, topPos + 188, 112, 16).build());
    }

    private static double computeStep(double def) {
        double abs = Math.abs(def);
        if (abs <= 0.5) return 0.05;
        if (abs <= 2.0) return 0.1;
        if (abs <= 10.0) return 1.0;
        return 5.0;
    }

    private void saveToEgg() {
        Identifier eid = Identifier.parse(currentEntityId());
        String var = selectedVariant;
        var mc = net.minecraft.client.Minecraft.getInstance();
        Identifier curDim = mc.level != null ? mc.level.dimension().identifier() : OddEggData.DEFAULT_DIM;
        Identifier curBiome = (mc.level != null && mc.player != null)
            ? mc.level.getBiome(mc.player.blockPosition()).unwrapKey().map(k -> k.identifier()).orElse(OddEggData.DEFAULT_BIOME)
            : OddEggData.DEFAULT_BIOME;
        Optional<Float> scaleOpt = usesNativeBabyScale(currentEntityId()) ? Optional.empty() : Optional.of(startScale);
        OddEggData configured = new OddEggData(
            curDim,
            curBiome,
            eid,
            EggOriginType.CUSTOM_API,
            0,
            instantHatch ? 1 : OddhatchApi.resolveHatchTicks(eid),
            OddhatchApi.resolveEggTexture(eid),
            (var == null || "default".equals(var)) ? Optional.empty() : Optional.of(var),
            overrides,
            startTamed,
            scaleOpt
        );
        PlatformServices.sendCreativeEggConfig(configured);
        onClose();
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

        // Leather-and-parchment book frame matching the Bestiary.
        g.fill(leftPos - 4, topPos - 4, leftPos + BOOK_WIDTH + 4, topPos + BOOK_HEIGHT + 4, 0xFF4A2E1B);
        g.fill(leftPos - 2, topPos - 2, leftPos + BOOK_WIDTH + 2, topPos + BOOK_HEIGHT + 2, 0xFF6E472C);
        g.fill(leftPos, topPos, leftPos + BOOK_WIDTH, topPos + BOOK_HEIGHT, 0xFFF2E4C6);
        int spine = leftPos + BOOK_WIDTH / 2;
        g.fill(spine - 3, topPos, spine + 3, topPos + BOOK_HEIGHT, 0xFFC5AF89);
        g.fill(spine - 1, topPos, spine + 1, topPos + BOOK_HEIGHT, 0xFF9F8863);

        // Left page: 2×3 grid of full-color 3D mob cards
        ModTab tab = currentTab();
        if (tab != null) {
            int totalPages = Math.max(1, (tab.entities().size() + ENTRIES_PER_PAGE - 1) / ENTRIES_PER_PAGE);
            drawCenteredNoShadow(g, (activePage + 1) + "/" + totalPages, leftPos + 97, topPos + 192, 0xFF5C4028);

            int start = activePage * ENTRIES_PER_PAGE;
            int end = Math.min(tab.entities().size(), start + ENTRIES_PER_PAGE);
            int mx = this.lastMouseX;
            int my = this.lastMouseY;
            for (int i = start; i < end; i++) {
                int local = i - start;
                int col = local % CARD_COLS;
                int row = local / CARD_COLS;
                int cx = leftPos + 12 + col * (CARD_W + CARD_GAP_X);
                int cy = topPos + 23 + row * (CARD_H + CARD_GAP_Y);
                String eid = tab.entities().get(i);
                boolean selected = (i == selectedEntryIndex);
                boolean hovered = mx >= cx && mx <= cx + CARD_W && my >= cy && my <= cy + CARD_H;

                int borderColor = selected ? 0xFFD9A32B : (hovered ? 0xFFA47A46 : 0xFF7B5F3E);
                g.fill(cx, cy, cx + CARD_W, cy + CARD_H, borderColor);
                g.fill(cx + 1, cy + 1, cx + CARD_W - 1, cy + CARD_H - 13, 0xFFE8DAC0);
                g.fill(cx + 1, cy + CARD_H - 12, cx + CARD_W - 1, cy + CARD_H - 1, 0xFFF0E4CA);

                boolean ok = BestiaryEntityPreview.renderEntityInBox(
                    g, eid, "default",
                    cx + 2, cy + 2, cx + CARD_W - 2, cy + CARD_H - 14,
                    24.0f, -10.0f, false
                );
                if (!ok) {
                    g.centeredText(this.font, Component.literal("•"), cx + CARD_W / 2, cy + 12, 0xFF5C4028);
                }
                drawCenteredNoShadow(g, trimToWidth(localizeEntity(eid), CARD_W - 6), cx + CARD_W / 2, cy + CARD_H - 10, 0xFF2A1B0E);
            }
        }

        // Right page
        String eid = currentEntityId();
        int rx = spine + 10;
        int ry = topPos + 8;

        int vpX0 = heroX0();
        int vpY0 = heroY0();
        int vpX1 = heroX1();
        int vpY1 = heroY1();
        g.fill(vpX0 - 1, vpY0 - 1, vpX1 + 1, vpY1 + 1, 0xFF6B533B);
        g.fill(vpX0, vpY0, vpX1, vpY1, 0xFFE8DAC0);

        float drawYaw = this.heroYaw;
        if (!this.userRotated) {
            float phase = (System.currentTimeMillis() % 8000L) / 8000.0f * (float) (Math.PI * 2.0);
            drawYaw = 26.0f + (float) Math.sin(phase) * 20.0f;
        }
        BestiaryEntityPreview.renderEntityInBox(
            g, eid, selectedVariant,
            vpX0 + 2, vpY0 + 2, vpX1 - 2, vpY1 - 2,
            drawYaw, this.heroPitch, false
        );
        if (!this.userRotated) {
            g.text(this.font, Component.literal("↻"), vpX1 - 9, vpY0 + 3, 0xFF7B5F3E, false);
        }

        // Matching egg sprite badge
        int badgeX = vpX1 + 10;
        int badgeY = ry + 4;
        g.fill(badgeX - 2, badgeY - 2, badgeX + 34, badgeY + 34, 0xFF6B533B);
        g.fill(badgeX - 1, badgeY - 1, badgeX + 33, badgeY + 33, 0xFFEEE0C4);
        Identifier eggSprite = EggTextureClientResolver.resolveIconTexture(OddhatchApi.resolveEggTexture(Identifier.parse(eid)));
        try {
            g.blit(eggSprite, badgeX, badgeY, badgeX + 32, badgeY + 32, 0.0f, 1.0f, 0.0f, 1.0f);
        } catch (Exception ignored) {
            g.fill(badgeX, badgeY, badgeX + 32, badgeY + 32, 0xFF2B2B2B);
        }

        // Concise Name only
        g.text(this.font, trimToWidth(localizeEntity(eid), 170), rx, topPos + 79, 0xFF2A1B0E, false);

        // Scale label only shows for mobs using Attributes.SCALE.
        if (!usesNativeBabyScale(eid)) {
            g.text(this.font, Component.translatable("gui.oddhatch.creative_scale"), rx, topPos + 115, 0xFF3E2817, false);
            drawCenteredNoShadow(g, String.format(Locale.ROOT, "%.2fx", startScale), rx + 72, topPos + 115, 0xFF2A1B0E);
        }

        if (statsView && !variableAttrs.isEmpty()) {
            int end = Math.min(variableAttrs.size(), statScroll + STAT_ROWS);
            for (int i = statScroll; i < end; i++) {
                var attr = variableAttrs.get(i);
                int rowY = topPos + 136 + (i - statScroll) * 18;
                boolean modified = overrides.containsKey(attr.id());
                double val = overrides.getOrDefault(attr.id(), attr.defaultValue());
                g.fill(rx, rowY, rx + 113, rowY + 16, modified ? 0xFFD9E9C6 : 0xFFE8DAC0);
                g.text(this.font, trimToWidth(attr.label(), 68), rx + 3, rowY + 4, 0xFF2A1B0E, false);
                g.text(this.font, Component.literal(String.format(Locale.ROOT, "%.2f", val) + (modified ? "*" : "")), rx + 74, rowY + 4, modified ? 0xFF2B6B26 : 0xFF5C4028, false);
            }
        } else {
            // Clickable 3D variant grid
            g.text(this.font, trimToWidth(Component.translatable("gui.oddhatch.variants_header").getString(), 130), rx, topPos + 127, 0xFF2A1B0E, false);
            int vStart = variantPage * VARIANTS_PER_PAGE;
            int vEnd = Math.min(variants.size(), vStart + VARIANTS_PER_PAGE);
            int baseVy = topPos + 136;
            for (int vi = vStart; vi < vEnd; vi++) {
                String variant = variants.get(vi);
                boolean isSel = variant.equals(selectedVariant);
                int local = vi - vStart;
                int vCol = local % VAR_COLS;
                int vRow = local / VAR_COLS;
                int vx0 = rx + vCol * (VAR_W + VAR_GAP);
                int vy0 = baseVy + vRow * (VAR_H + VAR_GAP);
                int vx1 = vx0 + VAR_W;
                int vy1 = vy0 + VAR_H;

                g.fill(vx0, vy0, vx1, vy1, isSel ? 0xFFD9A32B : 0xFF7B5F3E);
                g.fill(vx0 + 1, vy0 + 1, vx1 - 1, vy1 - 1, isSel ? 0xFFD9E9C6 : 0xFFE8DAC0);
                boolean vOk = BestiaryEntityPreview.renderEntityInBox(
                    g, eid, variant,
                    vx0 + 1, vy0 + 1, vx1 - 1, vy1 - 1,
                    28.0f, -10.0f, false
                );
                if (!vOk) {
                    g.centeredText(this.font, Component.literal("•"), (vx0 + vx1) / 2, vy0 + 7, 0xFF5C4028);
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
            for (ModTab t : tabs) {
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

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}

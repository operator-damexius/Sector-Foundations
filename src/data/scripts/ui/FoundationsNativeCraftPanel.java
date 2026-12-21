package data.scripts.ui;

import static wfg.native_ui.util.Globals.settings;
import static wfg.native_ui.util.UIConstants.*;

import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

import com.fs.starfarer.api.Global;
import com.fs.starfarer.api.campaign.CargoAPI;
import com.fs.starfarer.api.campaign.SpecialItemData;
import com.fs.starfarer.api.campaign.SpecialItemSpecAPI;
import com.fs.starfarer.api.campaign.econ.CommoditySpecAPI;
import com.fs.starfarer.api.campaign.econ.MarketAPI;
import com.fs.starfarer.api.graphics.SpriteAPI;
import com.fs.starfarer.api.loading.Description;
import com.fs.starfarer.api.ui.Fonts;
import com.fs.starfarer.api.ui.LabelAPI;
import com.fs.starfarer.api.ui.PositionAPI;
import org.lwjgl.input.Keyboard;

import data.scripts.api.FoundationsRecipe;
import data.scripts.util.FoundationsLog;

import wfg.native_ui.internal.ui.core.UIContainer;
import wfg.native_ui.ui.component.InteractionComp;
import wfg.native_ui.ui.component.NativeComponents;
import wfg.native_ui.ui.component.TooltipComp;
import wfg.native_ui.ui.container.ScrollPanel;
import wfg.native_ui.ui.core.UIBuildableAPI;
import wfg.native_ui.ui.core.UIElementFlags.HasInteraction;
import wfg.native_ui.ui.core.UIElementFlags.HasTooltip;
import wfg.native_ui.ui.functional.ShortcutHandler;
import wfg.native_ui.ui.table.ListTable;
import wfg.native_ui.ui.table.WidgetAPI;
import wfg.native_ui.ui.visual.AbstractSpriteElement.SpriteElement;
import wfg.native_ui.ui.widget.Button;
import wfg.native_ui.util.RenderUtils;

/**
 * NativeUI fabrication terminal for the Forge Works.
 *
 * <p>Two-column instrument layout: a compact catalogue on the left and a
 * specimen dossier on the right. Item name, icon and provenance are read from
 * the item's own spec, so other mods' recipes get the same treatment.
 */
public class FoundationsNativeCraftPanel extends UIContainer implements UIBuildableAPI {

    public enum Mode { TECH, DOMAIN }

    public static final float PANEL_W = 900f;
    public static final float PANEL_H = 560f;

    /* 4px spacing scale */
    private static final int U = 4;
    private static final int MARGIN = 12;
    private static final int GUTTER = 12;
    private static final int HEADER_H = 48;
    private static final int FOOTER_H = 24;
    private static final int CONTENT_TOP = HEADER_H + 7 * U;
    private static final int CONTENT_H = (int) (PANEL_H - CONTENT_TOP - FOOTER_H - MARGIN);
    private static final int CATALOGUE_W = 328;
    private static final int DETAIL_W = (int) (PANEL_W - 2 * MARGIN - CATALOGUE_W - GUTTER);
    private static final int ROW_H = 40;
    private static final int TEXT_W = DETAIL_W - 2 * MARGIN;

    /* Palette: dark naval instruments, cyan rules, amber for cost. */
    private static final Color SURFACE = new Color(8, 20, 29, 240);
    private static final Color SURFACE_ALT = new Color(12, 32, 44, 235);
    private static final Color HEADER_SURFACE = new Color(12, 35, 46, 220);
    private static final Color RULE = new Color(60, 166, 184, 120);
    private static final Color CYAN = new Color(127, 227, 239);
    private static final Color AMBER = new Color(232, 180, 92);
    private static final Color GOOD = new Color(127, 219, 160);
    private static final Color BAD = new Color(232, 120, 110);
    private static final Color DIM = new Color(126, 157, 166);
    private static final Color MUTED = new Color(82, 114, 124);
    private static final Color ROW_ALT = new Color(18, 45, 56, 90);
    private static final Color ROW_RULE = new Color(60, 166, 184, 35);
    private static final Color ROW_ACTIVE = new Color(28, 78, 94, 200);

    private final Mode mode;
    private final MarketAPI market;
    private List<FoundationsRecipe> recs = new ArrayList<>();
    private FoundationsRecipe selected;
    private RecipeList list;
    private DetailPanel detail;
    private LabelAPI tokenLabel;

    public FoundationsNativeCraftPanel(MarketAPI market, Mode mode) {
        super(PANEL_W, PANEL_H);
        this.market = market;
        this.mode = mode == null ? Mode.TECH : mode;
        this.recs = loadRecipes();
    }

    public void init() {
        buildUI();
    }

    public Mode getMode() { return mode; }
    public MarketAPI getMarket() { return market; }
    public List<FoundationsRecipe> getRecs() { return recs; }
    public FoundationsRecipe getSelected() { return selected; }

    public void select(FoundationsRecipe recipe) {
        selected = recipe;
        // Refresh dependent panels only; a full buildUI() would reset the selection.
        if (list != null) list.buildUI();
        if (detail != null) detail.buildUI();
    }

    private List<FoundationsRecipe> loadRecipes() {
        List<FoundationsRecipe> out = new ArrayList<>();
        if (mode == Mode.TECH) {
            for (FoundationsRecipe r : data.scripts.api.FoundationsRecipeAPI.getRecipes()) {
                if (r == null) continue;
                if (r.condition != null) {
                    boolean ok = false;
                    try { ok = r.condition.test(market); } catch (Exception e) {
                        FoundationsLog.warnOnce("craftPanel.recipeCondition", "Recipe condition threw for " + r.itemId + "; treating as unavailable.", e);
                    }
                    if (!ok) continue;
                }
                out.add(r);
            }
        } else {
            Boolean domainEnabled = data.scripts.util.LunaCache.getBoolean(
                    data.scripts.SectorFoundationsPlugin.MOD_ID, "foundations_domain_enable");
            if (domainEnabled != null && !domainEnabled) return out;
            // Domain Foundry: same Luna-tunable material costs as the industry dialog,
            // so replicating a Domain artifact is never free.
            out.add(new DomainRecipe("pristine_nanoforge", "Pristine Nanoforge",
                    "metals", lunaInt("foundations_domain_pristine_metals", 1000),
                    "heavy_machinery", lunaInt("foundations_domain_pristine_machinery", 200),
                    "rare_metals", lunaInt("foundations_domain_pristine_rare", 50)));
            out.add(new DomainRecipe("corrupted_nanoforge", "Corrupted Nanoforge",
                    "metals", lunaInt("foundations_domain_corrupted_metals", 600),
                    "heavy_machinery", lunaInt("foundations_domain_corrupted_machinery", 100),
                    null, 0));
            out.add(new DomainRecipe("synchrotron", "Synchrotron Core",
                    "metals", lunaInt("foundations_domain_synchrotron_metals", 800),
                    "heavy_machinery", lunaInt("foundations_domain_synchrotron_machinery", 150),
                    "rare_metals", lunaInt("foundations_domain_synchrotron_rare", 30)));
            out.add(new DomainRecipe("fullerene_spool", "Fullerene Spool",
                    "metals", lunaInt("foundations_domain_fullerene_metals", 400),
                    "volatiles", lunaInt("foundations_domain_fullerene_volatiles", 80),
                    null, 0));
            out.add(new DomainRecipe("dealmaker_holosuite", "Dealmaker Holosuite",
                    "metals", lunaInt("foundations_domain_dealmaker_metals", 500),
                    "rare_metals", lunaInt("foundations_domain_dealmaker_rare", 40),
                    null, 0));
            out.add(new DomainRecipe("cryoarithmetic_engine", "Cryoarithmetic Engine",
                    "metals", lunaInt("foundations_domain_cryo_metals", 600),
                    "rare_metals", lunaInt("foundations_domain_cryo_rare", 60),
                    null, 0));
            out.add(new DomainRecipe("coronal_portal", "Coronal Hypershunt Tap",
                    "metals", lunaInt("foundations_domain_coronal_metals", 1200),
                    "rare_metals", lunaInt("foundations_domain_coronal_rare", 100),
                    null, 0));
            out.add(new DomainRecipe("orbital_fusion_lamp", "Orbital Fusion Lamp",
                    "metals", lunaInt("foundations_domain_fusion_lamp_metals", 700),
                    "rare_metals", lunaInt("foundations_domain_fusion_lamp_rare", 40),
                    null, 0));
            out.add(new DomainRecipe("mantle_bore", "Autonomous Mantle Bore",
                    "metals", lunaInt("foundations_domain_mantle_bore_metals", 500),
                    "heavy_machinery", lunaInt("foundations_domain_mantle_bore_machinery", 120),
                    null, 0));
            out.add(new DomainRecipe("catalytic_core", "Catalytic Core",
                    "metals", lunaInt("foundations_domain_catalytic_core_metals", 600),
                    "rare_metals", lunaInt("foundations_domain_catalytic_core_rare", 35),
                    null, 0));
            out.add(new DomainRecipe("soil_nanites", "Soil Nanites",
                    "metals", lunaInt("foundations_domain_soil_nanites_metals", 400),
                    "organics", lunaInt("foundations_domain_soil_nanites_volatiles", 80),
                    null, 0));
            out.add(new DomainRecipe("biofactory_embryo", "Biofactory Embryo",
                    "metals", lunaInt("foundations_domain_biofactory_metals", 600),
                    "rare_metals", lunaInt("foundations_domain_biofactory_rare", 50),
                    null, 0));
            out.add(new DomainRecipe("plasma_dynamo", "Plasma Dynamo",
                    "metals", lunaInt("foundations_domain_plasma_dynamo_metals", 500),
                    "volatiles", lunaInt("foundations_domain_plasma_dynamo_volatiles", 100),
                    null, 0));
            out.add(new DomainRecipe("drone_replicator", "Combat Drone Replicator",
                    "metals", lunaInt("foundations_domain_drone_replicator_metals", 400),
                    "heavy_machinery", lunaInt("foundations_domain_drone_replicator_machinery", 80),
                    null, 0));
        }
        return out;
    }

    private int lunaInt(String id, int def) {
        Integer v = data.scripts.util.LunaCache.getInt(data.scripts.SectorFoundationsPlugin.MOD_ID, id);
        return v != null ? v : def;
    }

    @Override
    public void renderBelowImpl(float alpha) {
        super.renderBelowImpl(alpha);
        RenderUtils.drawQuad(getX(), getY(), getWidth(), getHeight(), SURFACE, alpha, false);
        RenderUtils.drawQuad(getX() + 2, getY() + getHeight() - HEADER_H - U,
                getWidth() - 4, HEADER_H + U - 2, HEADER_SURFACE, alpha, false);
        RenderUtils.drawQuad(getX() + 2, getY() + 2,
                getWidth() - 4, FOOTER_H + U - 2, HEADER_SURFACE, alpha, false);
        RenderUtils.drawFramedBorder(getX(), getY(), getWidth(), getHeight(), 2f, RULE, alpha);
        RenderUtils.drawQuad(getX() + MARGIN, getY() + getHeight() - HEADER_H - U,
                getWidth() - 2 * MARGIN, 1f, RULE, alpha, false);
        RenderUtils.drawQuad(getX() + MARGIN, getY() + FOOTER_H + U,
                getWidth() - 2 * MARGIN, 1f, RULE, alpha, false);
        if (tokenLabel != null) {
            PositionAPI pos = tokenLabel.getPosition();
            float x = pos.getX() - 2 * U;
            float y = pos.getY() - U;
            float width = pos.getWidth() + 4 * U;
            float height = pos.getHeight() + 2 * U;
            RenderUtils.drawQuad(x, y, width, height, SURFACE_ALT, alpha, false);
            RenderUtils.drawFramedBorder(x, y, width, height, 1f, RULE, alpha);
        }
    }

    @Override
    public void buildUI() {
        clearChildren();

        LabelAPI title = settings.createLabel(
                mode == Mode.TECH ? "FOUNDRY  /  TECH FABRICATION" : "FOUNDRY  /  DOMAIN REPLICATION",
                Fonts.ORBITRON_20AA);
        title.setColor(CYAN);
        add(title).inTL(MARGIN, U);

        LabelAPI sub = settings.createLabel("Select an artifact to inspect its function, provenance and requirements.", Fonts.DEFAULT_SMALL);
        sub.setColor(DIM);
        add(sub).inTL(MARGIN, 30);

        tokenLabel = settings.createLabel("TOKENS  " + tokenCount(), Fonts.ORBITRON_12);
        tokenLabel.setColor(AMBER);
        add(tokenLabel).inTR(MARGIN, 14);

        LabelAPI catalogueTitle = settings.createLabel("CATALOGUE", Fonts.ORBITRON_12);
        catalogueTitle.setColor(DIM);
        add(catalogueTitle).inTL(MARGIN, HEADER_H + 2 * U);

        LabelAPI detailTitle = settings.createLabel("ARTIFACT DOSSIER", Fonts.ORBITRON_12);
        detailTitle.setColor(DIM);
        add(detailTitle).inTL(MARGIN + CATALOGUE_W + GUTTER, HEADER_H + 2 * U);

        list = new RecipeList(CATALOGUE_W, CONTENT_H, ROW_H, this);
        list.buildUI();
        add(list).inTL(MARGIN, CONTENT_TOP);

        detail = new DetailPanel(DETAIL_W, CONTENT_H);
        detail.buildUI();
        add(detail).inTL(MARGIN + CATALOGUE_W + GUTTER, CONTENT_TOP);

        LabelAPI hint = settings.createLabel("Costs are removed from your cargo when you fabricate.", Fonts.DEFAULT_SMALL);
        hint.setColor(MUTED);
        add(hint).inBL(MARGIN, 6);
    }

    private int tokenCount() {
        try { return (int) Global.getSector().getPlayerFleet().getCargo().getCommodityQuantity("foundations_token"); }
        catch (Exception e) { return 0; }
    }

    /* ---------- Item spec lookups ---------- */

    private SpecialItemSpecAPI specFor(String itemId) {
        if (itemId == null) return null;
        try { return Global.getSettings().getSpecialItemSpec(itemId); }
        catch (Exception e) { return null; }
    }

    private SpriteAPI iconFor(String itemId, SpecialItemSpecAPI spec) {
        String path = spec != null ? spec.getIconName() : null;
        if (path == null || path.isEmpty()) return null;
        try { return Global.getSettings().getSprite(path); }
        catch (Exception e) { return null; }
    }

    private String commodityName(String id) {
        if (id == null) return "";
        try {
            CommoditySpecAPI spec = Global.getSettings().getCommoditySpec(id);
            if (spec != null && spec.getName() != null) return spec.getName();
        } catch (Exception e) {
            FoundationsLog.warnOnce("craftPanel.specName", "Failed to read commodity spec name.", e);
        }
        return id;
    }

    /** Short "install in ..." text from descriptions.csv. */
    private String functionText(String itemId) {
        try {
            Description d = Global.getSettings().getDescription(itemId, Description.Type.RESOURCE);
            if (d != null && d.hasText1()) return d.getText1();
        } catch (Exception e) {
            FoundationsLog.warnOnce("craftPanel.description", "Failed to read item description.", e);
        }
        return null;
    }

    /* ---------- Requirements ---------- */

    private static final class Requirement {
        final String id;
        final int need;
        final int have;
        final String name;

        Requirement(String id, int need, int have, String name) {
            this.id = id; this.need = need; this.have = have; this.name = name;
        }
        boolean met() { return need <= 0 || have >= need; }
    }

    private List<Requirement> requirements(FoundationsRecipe r) {
        List<Requirement> out = new ArrayList<>();
        if (r == null) return out;
        CargoAPI cargo = null;
        try { cargo = Global.getSector().getPlayerFleet().getCargo(); } catch (Exception e) {
            FoundationsLog.warnOnce("craftPanel.cargo", "Failed to read player cargo for requirements.", e);
        }
        int a = cargo == null ? 0 : (int) cargo.getCommodityQuantity(r.com1);
        int b = cargo == null ? 0 : (int) cargo.getCommodityQuantity(r.com2);
        int c = cargo == null ? 0 : (int) cargo.getCommodityQuantity(r.com3);
        if (r.amt1 > 0 && r.com1 != null) out.add(new Requirement(r.com1, r.amt1, a, commodityName(r.com1)));
        if (r.amt2 > 0 && r.com2 != null) out.add(new Requirement(r.com2, r.amt2, b, commodityName(r.com2)));
        if (r.amt3 > 0 && r.com3 != null) out.add(new Requirement(r.com3, r.amt3, c, commodityName(r.com3)));
        return out;
    }

    private String status(FoundationsRecipe r) {
        if (r == null) return "No entry selected.";
        if (r.condition != null) {
            boolean ok = false;
            try { ok = r.condition.test(market); } catch (Exception e) {
                FoundationsLog.warnOnce("craftPanel.recipeCondition", "Recipe condition threw for " + r.itemId + "; treating as unavailable.", e);
            }
            if (!ok) return "Not available on this colony.";
        }
        for (Requirement req : requirements(r)) {
            if (!req.met()) return "Insufficient " + req.name + " — have " + req.have + ", need " + req.need + ".";
        }
        return "Ready to fabricate. One item will be added to your fleet cargo.";
    }

    private boolean canCraft(FoundationsRecipe r) {
        return r != null && status(r).startsWith("Ready");
    }

    private void doCraft(FoundationsRecipe r) {
        if (!canCraft(r)) {
            Global.getSector().getCampaignUI().addMessage(status(r), BAD);
            return;
        }
        try {
            CargoAPI cargo = Global.getSector().getPlayerFleet().getCargo();
            if (r.amt1 > 0) cargo.removeCommodity(r.com1, r.amt1);
            if (r.amt2 > 0) cargo.removeCommodity(r.com2, r.amt2);
            if (r.com3 != null && r.amt3 > 0) cargo.removeCommodity(r.com3, r.amt3);
            cargo.addSpecial(new SpecialItemData(r.itemId, null), 1);
            Global.getSector().getCampaignUI().addMessage("Fabricated " + r.name + ".", GOOD);
            if (tokenLabel != null) tokenLabel.setText("TOKENS  " + tokenCount());
            detail.buildUI();
        } catch (Exception e) {
            Global.getSector().getCampaignUI().addMessage("Fabrication failed: " + e.getMessage(), BAD);
        }
    }

    private String costLine(FoundationsRecipe r) {
        List<String> parts = new ArrayList<>();
        for (Requirement req : requirements(r)) parts.add(req.need + " " + req.name);
        if (parts.isEmpty()) return "No material cost";
        return String.join("  /  ", parts);
    }

    public static final class DomainRecipe extends FoundationsRecipe {
        public DomainRecipe(String itemId, String name, String c1, int a1, String c2, int a2, String c3, int a3) {
            super(itemId, name, c1, a1, c2, a2, c3, a3);
            this.tech = "Domain";
        }
    }

    /** Right-hand dossier: icon, function, provenance, requirements, action. */
    public final class DetailPanel extends UIContainer implements UIBuildableAPI, HasTooltip {
        public final TooltipComp tooltip = comp().get(NativeComponents.TOOLTIP);

        public DetailPanel(float width, float height) {
            super(width, height);
            tooltip.width = 380f;
        }

        @Override
        public void renderBelowImpl(float alpha) {
            super.renderBelowImpl(alpha);
            RenderUtils.drawQuad(getX(), getY(), getWidth(), getHeight(), SURFACE_ALT, alpha, false);
            RenderUtils.drawFramedBorder(getX(), getY(), getWidth(), getHeight(), 2f, RULE, alpha);
            if (selected != null) {
                RenderUtils.drawQuad(getX() + MARGIN, getY() + getHeight() - 88,
                        getWidth() - 2 * MARGIN, 1f, RULE, alpha, false);
            }
        }

        private void sectionLabel(UIContainer content, String text, float y) {
            LabelAPI lbl = settings.createLabel(text, Fonts.ORBITRON_12);
            lbl.setColor(CYAN);
            content.add(lbl).inTL(MARGIN, y);
        }

        private float addWrapped(UIContainer content, String text, float y, Color color, String font) {
            if (text == null || text.trim().isEmpty()) return y;
            String normalized = text.replace("\r\n", "\n").replace("\r", "\n");
            for (String para : normalized.split("\n\n")) {
                String trimmed = para.trim();
                if (trimmed.isEmpty()) continue;
                LabelAPI lbl = settings.createLabel(trimmed, font);
                lbl.setColor(color);
                lbl.autoSizeToWidth(TEXT_W);
                content.add(lbl).inTL(MARGIN, y);
                y += lbl.getPosition().getHeight() + U;
            }
            return y;
        }

        @Override
        public void buildUI() {
            clearChildren();
            FoundationsRecipe r = FoundationsNativeCraftPanel.this.selected;
            if (r == null) {
                LabelAPI empty = settings.createLabel(
                        "Select an entry from the catalogue to inspect its function, provenance and fabrication requirements.",
                        Fonts.DEFAULT_SMALL);
                empty.setColor(DIM);
                empty.autoSizeToWidth(TEXT_W);
                add(empty).inTL(MARGIN, MARGIN);
                tooltip.builder = (tp, expanded) -> tp.addPara("Nothing selected.", 0f);
                return;
            }

            SpecialItemSpecAPI spec = specFor(r.itemId);
            String name = spec != null && spec.getName() != null ? spec.getName() : r.name;
            float y = MARGIN;

            SpriteAPI sprite = iconFor(r.itemId, spec);
            if (sprite != null) {
                SpriteElement icon = new SpriteElement(72f, 72f, sprite, Color.WHITE, new Color(6, 16, 24, 255));
                icon.outline.enabled = true;
                icon.outline.color = CYAN;
                add(icon).inTL(MARGIN, y);
            }

            LabelAPI nameLbl = settings.createLabel(name, Fonts.INSIGNIA_LARGE);
            nameLbl.setColor(CYAN);
            add(nameLbl).inTL(MARGIN + 84, y + U);

            LabelAPI tech = settings.createLabel(r.tech == null ? "" : r.tech, Fonts.DEFAULT_SMALL);
            tech.setColor(DIM);
            add(tech).inTL(MARGIN + 84, y + 40);

            LabelAPI modeTag = settings.createLabel(mode == Mode.TECH ? "TECH FABRICATOR" : "DOMAIN PATTERN", Fonts.ORBITRON_12);
            modeTag.setColor(AMBER);
            add(modeTag).inTR(MARGIN, y + U);

            ScrollPanel scroll = new ScrollPanel(DETAIL_W, CONTENT_H - 92 - 52);
            add(scroll).inTL(0, 92);
            UIContainer content = scroll.getContentContainer();
            y = 0;
            sectionLabel(content, "FUNCTION", y);
            y += 20;
            String func = functionText(r.itemId);
            y = addWrapped(content, func != null ? func : "No function record on file.", y,
                    func != null ? base : DIM, Fonts.DEFAULT_SMALL);
            y += U * 2;

            sectionLabel(content, "PROVENANCE", y);
            y += 20;
            String prov = spec != null ? spec.getDesc() : null;
            y = addWrapped(content, prov != null ? prov : "No provenance record on file.", y,
                    prov != null ? text_color : DIM, Fonts.DEFAULT_SMALL);
            y += U * 2;

            sectionLabel(content, "REQUIREMENTS", y);
            y += 20;
            List<Requirement> reqs = requirements(r);
            if (reqs.isEmpty()) {
                LabelAPI free = settings.createLabel("No material cost.", Fonts.DEFAULT_SMALL);
                free.setColor(GOOD);
                content.add(free).inTL(MARGIN + U * 2, y);
                y += 18;
            } else {
                for (Requirement req : reqs) {
                    LabelAPI line = settings.createLabel(
                            req.name + "   " + req.have + " / " + req.need, Fonts.DEFAULT_SMALL);
                    line.setColor(req.met() ? GOOD : BAD);
                    content.add(line).inTL(MARGIN + U * 2, y);
                    y += 18;
                }
            }
            if (r.days > 0) {
                LabelAPI days = settings.createLabel("Fabrication time: " + r.days + " day(s)", Fonts.DEFAULT_SMALL);
                days.setColor(DIM);
                content.add(days).inTL(MARGIN + U * 2, y);
                y += 18;
            }

            LabelAPI status = settings.createLabel(status(r), Fonts.DEFAULT_SMALL);
            status.setColor(canCraft(r) ? GOOD : AMBER);
            status.autoSizeToWidth(TEXT_W);
            content.add(status).inTL(MARGIN, y + U);
            y += U + status.getPosition().getHeight() + U;
            scroll.setContentHeight((int) Math.ceil(Math.max(scroll.getHeight(), y)));
            content.pos().inTL(0f, 0f);

            if (y > scroll.getHeight()) {
                LabelAPI scrollHint = settings.createLabel("Scroll for details", Fonts.DEFAULT_SMALL);
                scrollHint.setColor(DIM);
                add(scrollHint).inBL(MARGIN, MARGIN + U);
            }

            Button fab = new Button(160f, 28f, canCraft(r) ? "FABRICATE" : "UNAVAILABLE",
                    Fonts.ORBITRON_12, btn -> doCraft((FoundationsRecipe) btn.getCustomData()));
            fab.setCustomData(r);
            fab.setEnabled(canCraft(r));
            fab.setShortcutAndAppendToText(Keyboard.KEY_A);
            ShortcutHandler<Button> shortcut = fab.getInteraction().onShortcutPressed;
            fab.getInteraction().onShortcutPressed = (button, event) -> {
                if (event != null && event.isRepeat()) {
                    event.consume();
                    return;
                }
                shortcut.run(button, event);
            };
            fab.setShowTooltipWhileInactive(true);
            fab.tooltip.width = 340f;
            fab.tooltip.builder = (tp, expanded) -> {
                tp.addTitle(canCraft(r) ? "Fabricate " + name : "Cannot fabricate " + name, CYAN);
                tp.addPara(status(r), 0f);
                tp.addPara(costLine(r), U, AMBER);
            };
            add(fab).inTR(MARGIN, CONTENT_H - 28 - MARGIN);

            tooltip.builder = (tp, expanded) -> {
                tp.addTitle(name, CYAN);
                tp.addPara(r.tech == null ? "" : r.tech, 0f, DIM);
                if (func != null) tp.addPara(func, U);
                if (prov != null) tp.addPara(prov, U);
                tp.addPara(costLine(r), U, AMBER);
            };
        }
    }

    /** Left-hand catalogue. */
    public static final class RecipeList extends ListTable<FoundationsRecipe, RecipeList.RecipeRow> {
        private final FoundationsNativeCraftPanel panel;

        RecipeList(float width, float height, int widgetH, FoundationsNativeCraftPanel panel) {
            super(width, height, widgetH, 0, 0);
            this.panel = panel;
            mIsSelectionEnabled = true;
            mIsHighlightingEnabled = true;
            rebuild();
        }

        void rebuild() { buildUI(); }

        @Override
        public void renderBelowImpl(float alpha) {
            super.renderBelowImpl(alpha);
            RenderUtils.drawQuad(getX(), getY(), getWidth(), getHeight(), SURFACE_ALT, alpha, false);
            RenderUtils.drawFramedBorder(getX(), getY(), getWidth(), getHeight(), 2f, RULE, alpha);
        }

        @Override
        protected List<FoundationsRecipe> getDataList() { return panel.recs; }

        @Override
        protected RecipeList.RecipeRow createWidget(FoundationsRecipe item, int index) {
            return new RecipeList.RecipeRow(item, this, index);
        }

        @Override
        protected void onWidgetClicked(RecipeList.RecipeRow source, boolean isLeftClick, boolean isKeyboard) {
            panel.select(source.recipe);
        }

        @Override
        protected String getEmptyMessage() { return "No fabricator entries available."; }

        @Override
        public void createUI(List<FoundationsRecipe> list) {
            for (int i = 0; i < list.size(); i++) {
                FoundationsRecipe r = list.get(i);
                RecipeRow row = createWidget(r, i);
                row.getPosition().setSize(computeContentWidth(), mWidgetH);
                row.selected = r == panel.selected;
                row.buildUI();
                mWidgets.add(row);
                if (mIsSelectionEnabled) {
                    row.getInteraction().onClicked = (w, isLeftClick) -> onWidgetClicked(w, isLeftClick, false);
                }
                mContent.add(row).inTL(mMargin, mMargin + i * (mWidgetH + mGap));
            }
            mContent.setHeight(2 * mMargin + list.size() * mWidgetH + Math.max(0, list.size() - 1) * mGap);
        }

        @Override
        protected float computeHighlightWidth() { return computeContentWidth(); }

        public static final class RecipeRow extends UIContainer
                implements WidgetAPI<RecipeList.RecipeRow>, HasInteraction, HasTooltip {
            public final TooltipComp tooltip = comp().get(NativeComponents.TOOLTIP);
            public FoundationsRecipe recipe;
            public boolean selected = false;
            private final RecipeList owner;
            private final boolean alternate;

            public RecipeRow(FoundationsRecipe recipe, RecipeList owner, int index) {
                super(0f, 0f);
                this.recipe = recipe;
                this.owner = owner;
                this.alternate = index % 2 != 0;
                tooltip.width = 340f;
                buildUI();
            }

            @Override
            public InteractionComp<RecipeList.RecipeRow> getInteraction() {
                return comp().get(NativeComponents.INTERACTION);
            }

            @Override
            public void renderBelowImpl(float alpha) {
                super.renderBelowImpl(alpha);
                if (selected) {
                    RenderUtils.drawQuad(getX(), getY(), getWidth(), getHeight(), ROW_ACTIVE, alpha, false);
                    RenderUtils.drawQuad(getX(), getY(), 2f, getHeight(), CYAN, alpha, false);
                } else if (alternate) {
                    RenderUtils.drawQuad(getX(), getY(), getWidth(), getHeight(), ROW_ALT, alpha, false);
                }
                RenderUtils.drawQuad(getX() + U, getY(), getWidth() - 2 * U, 1f, ROW_RULE, alpha, false);
            }

            @Override
            public void buildUI() {
                clearChildren();
                if (recipe == null) return;
                FoundationsNativeCraftPanel p = owner.panel;
                SpecialItemSpecAPI spec = p.specFor(recipe.itemId);
                String name = spec != null && spec.getName() != null ? spec.getName() : recipe.name;

                SpriteAPI sprite = p.iconFor(recipe.itemId, spec);
                float textX = U;
                if (sprite != null) {
                    SpriteElement icon = new SpriteElement(24f, 24f, sprite, Color.WHITE, new Color(6, 16, 24, 255));
                    add(icon).inTL(U, (ROW_H - 24) / 2);
                    textX = 32;
                }

                LabelAPI nameLbl = settings.createLabel(name, Fonts.ORBITRON_12);
                nameLbl.setColor(selected ? CYAN : text_color);
                add(nameLbl).inTL(textX, 2);

                LabelAPI tag = settings.createLabel(recipe.tech == null ? "" : recipe.tech, Fonts.DEFAULT_SMALL);
                tag.setColor(selected ? CYAN : MUTED);
                add(tag).inTL(textX, 22);

                tooltip.builder = (tp, expanded) -> {
                    tp.addTitle(name, CYAN);
                    tp.addPara(recipe.tech == null ? "" : recipe.tech, 0f, DIM);
                    String func = p.functionText(recipe.itemId);
                    if (func != null) tp.addPara(func, U);
                    tp.addPara(p.costLine(recipe), U, AMBER);
                };
            }
        }
    }
}

package org.levimc.launcher.nltools;

import android.content.Context;
import android.content.Intent;

import java.util.ArrayList;
import java.util.List;

public final class NLToolRegistry {

    public static final String CAT_ALL = "All";
    public static final String CAT_FAVS = "Favorites";
    public static final String CAT_RECENT = "Recent";
    public static final String CAT_SKINS = "Skins";
    public static final String CAT_TOTEMS = "Totems";
    public static final String CAT_CAPES = "Capes";
    public static final String CAT_TEXTURES = "Textures";
    public static final String CAT_GUI = "GUI / HUD";
    public static final String CAT_ASSETS = "Assets";
    public static final String CAT_ADDONS = "Add-on Dev";
    public static final String CAT_MODELS = "3D Models";
    public static final String CAT_UTILS = "Utilities";

    public static final String[] CATEGORIES = {
            CAT_ALL, CAT_FAVS, CAT_RECENT,
            CAT_SKINS, CAT_TOTEMS, CAT_CAPES,
            CAT_TEXTURES, CAT_GUI, CAT_ASSETS,
            CAT_ADDONS, CAT_MODELS, CAT_UTILS
    };

    public static final class ToolItem {
        public final String id;
        public final String title;
        public final String subtitle;
        public final String category;
        public final int accentColor;
        public final String badge;
        public final Class<?> targetActivity;
        public final String mode;

        public ToolItem(String id, String title, String subtitle, String category,
                        int accentColor, String badge, Class<?> targetActivity, String mode) {
            this.id = id;
            this.title = title;
            this.subtitle = subtitle;
            this.category = category;
            this.accentColor = accentColor;
            this.badge = badge;
            this.targetActivity = targetActivity;
            this.mode = mode;
        }

        public void launch(Context ctx) {
            NLToolsStorage.markRecent(ctx, id);
            Intent i = new Intent(ctx, targetActivity);
            i.putExtra("nl_tool_mode", mode);
            i.putExtra("nl_tool_title", title);
            ctx.startActivity(i);
        }
    }

    private NLToolRegistry() {}

    public static List<ToolItem> getAllTools() {
        List<ToolItem> list = new ArrayList<>();
        // PART 1 Core Offline Utilities (100% live right now)
        list.add(new ToolItem("uuid_gen", "UUID Generator", "Generate v4 UUIDs for Bedrock manifests", CAT_UTILS, 0xFF06B6D4, "ID", NLQuickUtilsActivity.class, "uuid"));
        list.add(new ToolItem("color_codes", "Color & MOTD Formatter", "Live Minecraft § color codes & text preview", CAT_UTILS, 0xFF3B82F6, "§", NLQuickUtilsActivity.class, "color"));
        list.add(new ToolItem("coord_calc", "Coordinate Calculator", "Instant Overworld ↔ Nether & Chunk converter", CAT_UTILS, 0xFF8B5CF6, "XYZ", NLQuickUtilsActivity.class, "coords"));
        list.add(new ToolItem("block_gradient", "Block Gradient Generator", "Generate smooth Bedrock block palette transitions", CAT_UTILS, 0xFF10B981, "GRD", NLQuickUtilsActivity.class, "gradient"));
        list.add(new ToolItem("tellraw_ed", "Tellraw JSON Editor", "Build valid Bedrock /tellraw rawtext commands", CAT_UTILS, 0xFFF59E0B, "RAW", NLQuickUtilsActivity.class, "tellraw"));
                // PART 2 Visual Pixel, Skin, Totem, Cape, GUI & Asset Tools
        list.add(new ToolItem("skin_editor", "3D Skin Editor & Viewer", "Paint 64x64/128x128 skins with Classic/Slim preview", CAT_SKINS, 0xFF06B6D4, "SKN", NLPixelStudioActivity.class, "skin_3d"));
        list.add(new ToolItem("skin_pack", "Skin Pack Maker (.mcpack)", "Build and export Bedrock Skin Packs offline", CAT_SKINS, 0xFF3B82F6, "SPK", NLPixelStudioActivity.class, "skin"));
        list.add(new ToolItem("skin_bg_rm", "Skin Background Remover", "Strip solid backgrounds to clean transparent PNG", CAT_SKINS, 0xFF10B981, "BGR", NLPixelStudioActivity.class, "bg_remove"));
        list.add(new ToolItem("totem_maker", "3D Totem Maker", "Design custom 16x16 Totems and export .mcpack", CAT_TOTEMS, 0xFFF59E0B, "TTM", NLPixelStudioActivity.class, "totem"));
        list.add(new ToolItem("skin_to_totem", "Skin to Totem Converter", "Import any Minecraft skin and convert to Totem", CAT_TOTEMS, 0xFFEC4899, "S>T", NLPixelStudioActivity.class, "totem"));
        list.add(new ToolItem("cape_editor", "Cape Editor & Pack Builder", "Edit 64x32 Bedrock capes and export .mcpack", CAT_CAPES, 0xFF8B5CF6, "CPE", NLPixelStudioActivity.class, "cape"));
        list.add(new ToolItem("tex_maker", "Texture Pack Maker", "Create custom block/item textures & export .mcpack", CAT_TEXTURES, 0xFF06B6D4, "TEX", NLPixelStudioActivity.class, "texture"));
        list.add(new ToolItem("tex_res", "Texture Resolution Converter", "Scale textures cleanly (16x / 32x / 64x)", CAT_TEXTURES, 0xFF3B82F6, "RES", NLPixelStudioActivity.class, "res_convert"));
        list.add(new ToolItem("gui_crosshair", "Crosshair Creator", "Design custom HUD crosshairs & export .mcpack", CAT_GUI, 0xFF06B6D4, "+", NLPixelStudioActivity.class, "crosshair"));
        list.add(new ToolItem("gui_hearts", "Heart Texture Editor", "Customize HUD health hearts & export .mcpack", CAT_GUI, 0xFFEF4444, "♥", NLPixelStudioActivity.class, "heart"));
        list.add(new ToolItem("gui_hotbar", "Hotbar Customizer", "Edit 182x22 HUD hotbar texture & export .mcpack", CAT_GUI, 0xFF3B82F6, "HUD", NLPixelStudioActivity.class, "hotbar"));
        list.add(new ToolItem("asset_sky", "Custom Sky Creator", "Paint gradient & starry Bedrock sky cubemaps", CAT_ASSETS, 0xFF8B5CF6, "SKY", NLPixelStudioActivity.class, "sky"));
        list.add(new ToolItem("asset_painting", "Custom Painting Maker", "Create custom Minecraft paintings & export .mcpack", CAT_ASSETS, 0xFFF59E0B, "ART", NLPixelStudioActivity.class, "painting"));
        list.add(new ToolItem("asset_recolor", "Mob & Armor Recolor", "Apply custom color tints to any imported texture", CAT_ASSETS, 0xFF10B981, "CLR", NLPixelStudioActivity.class, "recolor"));
        list.add(new ToolItem("asset_server_icon", "Server Icon Creator", "Generate crisp 64x64 server-icon.png", CAT_ASSETS, 0xFF06B6D4, "ICO", NLPixelStudioActivity.class, "server_icon"));
                // PART 3 Add-on Development & Pack Utilities
        list.add(new ToolItem("addon_manifest", "Manifest Generator", "Generate valid Bedrock v2 manifest.json & .mcpack", CAT_ADDONS, 0xFF06B6D4, "MNF", NLAddonStudioActivity.class, "manifest"));
        list.add(new ToolItem("addon_item", "Custom Item Creator", "Create 1.21+ Bedrock custom items & export .mcpack", CAT_ADDONS, 0xFF3B82F6, "ITM", NLAddonStudioActivity.class, "item"));
        list.add(new ToolItem("addon_block", "Custom Block Creator", "Build custom Bedrock blocks with light & mining", CAT_ADDONS, 0xFF10B981, "BLK", NLAddonStudioActivity.class, "block"));
        list.add(new ToolItem("addon_entity", "Entity Project Creator", "Generate Bedrock custom entity behavior JSON", CAT_ADDONS, 0xFF8B5CF6, "ENT", NLAddonStudioActivity.class, "entity"));
        list.add(new ToolItem("addon_recipe", "Shaped Recipe Editor", "Create crafting table recipes for Bedrock", CAT_ADDONS, 0xFFF59E0B, "RCP", NLAddonStudioActivity.class, "recipe"));
        list.add(new ToolItem("addon_loot", "Loot Table Editor", "Design Bedrock loot tables with JSON validation", CAT_ADDONS, 0xFFEC4899, "LOT", NLAddonStudioActivity.class, "loot"));
        list.add(new ToolItem("addon_spawn", "Spawn Rule Editor", "Configure mob spawn rules for Bedrock", CAT_ADDONS, 0xFF06B6D4, "SPW", NLAddonStudioActivity.class, "spawn"));
        list.add(new ToolItem("addon_script", "Script API Project (@minecraft/server)", "Generate JS Script API manifest & main.js", CAT_ADDONS, 0xFF3B82F6, "JS", NLAddonStudioActivity.class, "script"));
        list.add(new ToolItem("pack_inspect", "MCPACK Inspector & Validator", "Inspect manifest, files & JSON errors in packs", CAT_TEXTURES, 0xFF06B6D4, "INS", NLPackToolsActivity.class, "inspector"));
        list.add(new ToolItem("pack_extract", "MCPACK to PNG Extractor", "Extract all PNG textures from any .mcpack", CAT_UTILS, 0xFF10B981, "EXT", NLPackToolsActivity.class, "extract"));
        list.add(new ToolItem("pack_merge", "Pack Merger (.mcpack)", "Merge two .mcpack archives into one clean pack", CAT_UTILS, 0xFF8B5CF6, "MRG", NLPackToolsActivity.class, "merge"));
        list.add(new ToolItem("pack_doctor", "Pack Doctor (Repair)", "Diagnose missing manifests & repair .mcpack", CAT_ADDONS, 0xFFEF4444, "DOC", NLPackToolsActivity.class, "doctor"));
                // PART 4 3D Geometry Model Viewer & Builder
        list.add(new ToolItem("model_viewer", "3D Bedrock Model Viewer", "Interactive 3D .geo.json viewer & validator", CAT_MODELS, 0xFF06B6D4, "3D", NLModel3DActivity.class, "viewer"));
        list.add(new ToolItem("model_block", "Block Model Creator (.geo.json)", "Build & preview 3D Bedrock block geometry", CAT_MODELS, 0xFF10B981, "B3D", NLModel3DActivity.class, "block"));
        list.add(new ToolItem("model_entity", "Entity Model Builder (.geo.json)", "Add cubes, inspect bones & export .geo.json", CAT_MODELS, 0xFF8B5CF6, "E3D", NLModel3DActivity.class, "humanoid"));
        return list;
    }
}

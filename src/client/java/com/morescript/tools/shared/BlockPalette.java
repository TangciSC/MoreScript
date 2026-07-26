package com.morescript.tools.shared;

import com.morescript.i18n.I18n;
import com.moulberry.axiom.custom_blocks.CustomBlockState;
import com.moulberry.axiom.custom_blocks.ServerCustomBlocks;
import com.moulberry.axiom.editor.EditorUI;
import com.moulberry.axiom.editor.widgets.BlockStateWidget;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.state.properties.Property;

import imgui.moulberry92.ImGui;

/**
 * Per-tool block palette: one slot per geometry category produced by the
 * voxelization engine. Users may put any block into any slot; orientation and
 * shape properties from the engine's geometry state are copied best-effort
 * onto the chosen block (same Property instance = copy, otherwise skipped).
 */
public final class BlockPalette {

    public static final int SLOT_FULL = 0;
    public static final int SLOT_SLAB = 1;
    public static final int SLOT_STAIR = 2;
    public static final int SLOT_TRAPDOOR = 3;
    public static final int SLOT_PISTON = 4;
    public static final int SLOT_WALL = 5;
    public static final int SLOT_PANE = 6;
    public static final int SLOT_DAYLIGHT_DETECTOR = 7;
    public static final int SLOT_COUNT = 8;

    private static final Block[] DEFAULT_BLOCKS = {
        Blocks.STONE, Blocks.STONE_SLAB, Blocks.STONE_STAIRS, Blocks.IRON_TRAPDOOR,
        Blocks.PISTON, Blocks.COBBLESTONE_WALL, Blocks.STAINED_GLASS_PANE.lightGray(),
        Blocks.DAYLIGHT_DETECTOR
    };

    private static final String[] SLOT_I18N_KEYS = {
        "tool.palette.slot_full", "tool.palette.slot_slab", "tool.palette.slot_stair",
        "tool.palette.slot_trapdoor", "tool.palette.slot_piston", "tool.palette.slot_wall",
        "tool.palette.slot_pane", "tool.palette.slot_daylight_detector"
    };

    private static final String NBT_KEY = "morescript_palette";

    private final BlockStateWidget[] widgets = new BlockStateWidget[SLOT_COUNT];

    public BlockPalette() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            widgets[i] = new BlockStateWidget(DEFAULT_BLOCKS[i]);
        }
    }

    public static int slotForType(int ty) {
        if (ty == VoxelBlockStates.TYPE_DAYLIGHT_DETECTOR) return SLOT_DAYLIGHT_DETECTOR;
        if (ty >= VoxelBlockStates.PANE_START) return SLOT_PANE;
        if (ty >= VoxelBlockStates.WALL_START) return SLOT_WALL;
        if (ty >= VoxelBlockStates.PISTON_START) return SLOT_PISTON;
        if (ty >= VoxelBlockStates.TRAPDOOR_START) return SLOT_TRAPDOOR;
        if (ty >= VoxelBlockStates.STAIR_START) return SLOT_STAIR;
        if (ty >= VoxelBlockStates.SLAB_START) return SLOT_SLAB;
        return SLOT_FULL;
    }

    private BlockState slotState(int slot) {
        try {
            CustomBlockState cbs = widgets[slot].getBlockState();
            if (cbs != null) return cbs.getVanillaState();
        } catch (Exception ignored) {}
        return DEFAULT_BLOCKS[slot].defaultBlockState();
    }

    public CompoundTag getNbtForSlot(int slot) {
        try {
            CustomBlockState cbs = widgets[slot].getBlockState();
            if (cbs == null) return null;
            String s = ServerCustomBlocks.serialize(cbs);
            int tagIndex = s.indexOf('{');
            if (tagIndex > 0) {
                return net.minecraft.nbt.TagParser.parseCompoundFully(s.substring(tagIndex));
            }
        } catch (Exception ignored) {}
        return null;
    }

    /**
     * Resolve a variant type ID to the final BlockState: take the engine's
     * geometry state, then re-target onto the user's slot block, copying every
     * shared property (facing, half, shape, open, type, ...).
     */
    public BlockState resolve(int ty) {
        BlockState geo = VoxelBlockStates.lookup(ty);
        int slot = slotForType(ty);
        BlockState user = slotState(slot);
        if (user.getBlock() == geo.getBlock()) return geo;
        return copyProperties(geo, user);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static BlockState copyProperties(BlockState from, BlockState to) {
        BlockState result = to;
        for (Property<?> prop : from.getProperties()) {
            if (result.hasProperty(prop)) {
                try {
                    result = result.setValue((Property) prop, (Comparable) from.getValue(prop));
                } catch (Exception ignored) {}
            }
        }
        return result;
    }

    public void renderImGui(String idSuffix, boolean[] toggles) {
        for (int i = 0; i < SLOT_COUNT; i++) {
            widgets[i].renderBlockSwitcher(EditorUI.getBlockList(),
                "##palette_" + idSuffix + "_" + i);
            if (i > 0 && toggles != null && i - 1 < toggles.length) {
                ImGui.sameLine();
                boolean v = toggles[i - 1];
                if (ImGui.checkbox("##toggle_" + idSuffix + "_" + i, v)) {
                    toggles[i - 1] = !v;
                }
            }
            ImGui.sameLine();
            ImGuiSafe.text(I18n.get(SLOT_I18N_KEYS[i]));
        }
        if (ImGui.button(I18n.get("tool.palette.reset") + "##palette_reset_" + idSuffix)) {
            reset();
        }
    }

    public void reset() {
        for (int i = 0; i < SLOT_COUNT; i++) {
            widgets[i] = new BlockStateWidget(DEFAULT_BLOCKS[i]);
        }
    }

    public void writeNbt(CompoundTag tag) {
        CompoundTag palette = new CompoundTag();
        for (int i = 0; i < SLOT_COUNT; i++) {
            try {
                CustomBlockState cbs = widgets[i].getBlockState();
                if (cbs != null) palette.putString("slot" + i, ServerCustomBlocks.serialize(cbs));
            } catch (Exception ignored) {}
        }
        tag.put(NBT_KEY, palette);
    }

    public void readNbt(CompoundTag tag) {
        if (!tag.contains(NBT_KEY)) return;
        CompoundTag palette = tag.getCompoundOrEmpty(NBT_KEY);
        for (int i = 0; i < SLOT_COUNT; i++) {
            String s = palette.getString("slot" + i).orElse("");
            if (s.isEmpty()) continue;
            try {
                CustomBlockState cbs = ServerCustomBlocks.deserialize(s);
                if (cbs != null) widgets[i].setBlockState(cbs);
            } catch (Exception ignored) {}
        }
    }
}

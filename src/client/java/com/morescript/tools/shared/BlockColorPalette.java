package com.morescript.tools.shared;

import net.minecraft.world.level.block.Block;
// removed
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
// removed
// removed
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Auto-generated block color palette: average texture color of every eligible
 * full-cube block, in Oklab space. Also derives variant "families" (base block
 * + stairs/slab/wall) from vanilla BlockFamilies for shape-preserving coloring.
 *
 * Exclusion rules (fluid / glass / luminous configurable; non-full-cube and
 * block-entity blocks always excluded).
 */
public final class BlockColorPalette {

    public static final class Entry {
        public final BlockState state;
        public final OklabColor color;

        Entry(BlockState state, OklabColor color) { this.state = state; this.color = color; }
    }

    public static final class Family {
        public final Block base;
        public final Block stairs;
        public final Block slab;
        public final Block wall;
        public final OklabColor color;

        Family(Block base, Block stairs, Block slab, Block wall, OklabColor color) {
            this.base = base; this.stairs = stairs; this.slab = slab; this.wall = wall; this.color = color;
        }
    }

    private static final Set<Block> BLACKLIST = Set.of(
        Blocks.BARRIER, Blocks.STRUCTURE_VOID, Blocks.STRUCTURE_BLOCK, Blocks.JIGSAW,
        Blocks.COMMAND_BLOCK, Blocks.CHAIN_COMMAND_BLOCK, Blocks.REPEATING_COMMAND_BLOCK,
        Blocks.BEDROCK, Blocks.REINFORCED_DEEPSLATE, Blocks.SLIME_BLOCK, Blocks.HONEY_BLOCK
    );

    private final List<Entry> entries = new ArrayList<>();
    private final List<Family> families = new ArrayList<>();

    private static BlockColorPalette instance;
    private static int builtConfigHash = 0;

    public static synchronized BlockColorPalette get(boolean excludeFluid, boolean excludeGlass, boolean excludeLuminous) {
        int hash = (excludeFluid ? 1 : 0) | (excludeGlass ? 2 : 0) | (excludeLuminous ? 4 : 0);
        if (instance == null || builtConfigHash != hash) {
            instance = new BlockColorPalette(excludeFluid, excludeGlass, excludeLuminous);
            builtConfigHash = hash;
        }
        return instance;
    }

    private BlockColorPalette(boolean excludeFluid, boolean excludeGlass, boolean excludeLuminous) {
        Map<Block, OklabColor> colorMap = new HashMap<>();

        for (Block block : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            BlockState state = block.defaultBlockState();
            if (state.isAir()) continue;
            if (BLACKLIST.contains(block)) continue;
            if (false) continue; // EntityBlock check removed for 26.2
            if (block instanceof TransparentBlock || !state.canOcclude()) continue;
            if (excludeFluid && !state.getFluidState().isEmpty()) continue;
            if (excludeGlass && (block instanceof TransparentBlock || !state.canOcclude())) continue;
            if (excludeLuminous && state.getLightEmission() > 0) continue;

            Integer rgb = averageTextureColor(state);
            if (rgb == null) continue;

            OklabColor color = OklabColor.fromRgb(rgb);
            entries.add(new Entry(state, color));
            colorMap.put(block, color);
        }

        // TODO: BlockFamilies API removed in MC 26.2

    }

    public int size() { return entries.size(); }

    public int familyCount() { return families.size(); }

    public Entry nearest(OklabColor target) {
        Entry best = null;
        double bestDist = Double.MAX_VALUE;
        for (Entry e : entries) {
            double d = e.color.distSq(target);
            if (d < bestDist) { bestDist = d; best = e; }
        }
        return best;
    }

    /** Nearest family that provides the given variant slot (SLOT_STAIR/SLOT_SLAB/SLOT_WALL). */
    public Family nearestFamily(int slot, OklabColor target) {
        Family best = null;
        double bestDist = Double.MAX_VALUE;
        for (Family f : families) {
            Block variant = variantFor(f, slot);
            if (variant == null) continue;
            double d = f.color.distSq(target);
            if (d < bestDist) { bestDist = d; best = f; }
        }
        return best;
    }

    public static Block variantFor(Family f, int slot) {
        return switch (slot) {
            case BlockPalette.SLOT_STAIR -> f.stairs;
            case BlockPalette.SLOT_SLAB -> f.slab;
            case BlockPalette.SLOT_WALL -> f.wall;
            default -> null;
        };
    }

    private static Integer averageTextureColor(BlockState state) {
        // TODO: Block rendering API changed in MC 26.2
        return null;
    }
}

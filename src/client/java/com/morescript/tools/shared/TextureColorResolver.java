package com.morescript.tools.shared;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Weighted shape-vs-color block resolver for texture-based coloring.
 *
 * For every edge block the engine proposes a geometry variant. This resolver
 * weighs keeping that shape (using the nearest-color variant family) against
 * replacing it with the nearest-color full block:
 *
 *   score = shapeWeight * shapeScore + (1 - shapeWeight) * colorScore
 *
 * shapeScore: 1.0 when the variant shape is kept, fillPct/100 for a full block
 * substitute (the engine's honest measure of how full the cell really is).
 * Deep interior blocks (fillPct == -1) use the default material; shallow
 * interior blocks adjacent to edges (fillPct == -2) are colored, since they
 * are visible through partial edge blocks.
 */
public final class TextureColorResolver implements VoxelizationHelper.BlockResolver {

    /** Oklab distance treated as "completely wrong color" (score 0). */
    private static final double COLOR_DIST_NORM = 0.35;

    private final MeshColorSampler sampler;
    private final BlockColorPalette palette;
    private final float shapeWeight;

    public TextureColorResolver(MeshColorSampler sampler, BlockColorPalette palette, float shapeWeight) {
        this.sampler = sampler;
        this.palette = palette;
        this.shapeWeight = Math.max(0f, Math.min(1f, shapeWeight));
    }

    @Override
    public BlockState resolve(int x, int y, int z, int ty, int fillPct) {
        if (fillPct == -1) return VoxelBlockStates.FULL;

        if (fillPct == -2) {
            int rgb = sampler.sample(x, y, z);
            if (rgb < 0) return VoxelBlockStates.FULL;
            BlockColorPalette.Entry entry = palette.nearest(OklabColor.fromRgb(rgb));
            return entry != null ? entry.state : VoxelBlockStates.FULL;
        }

        int rgb = sampler.sample(x, y, z);
        if (rgb < 0) return VoxelBlockStates.lookup(ty);
        OklabColor target = OklabColor.fromRgb(rgb);

        BlockColorPalette.Entry fullEntry = palette.nearest(target);

        if (ty == VoxelBlockStates.TYPE_FULL) {
            return fullEntry != null ? fullEntry.state : VoxelBlockStates.FULL;
        }

        BlockState geo = VoxelBlockStates.lookup(ty);
        int slot = BlockPalette.slotForType(ty);

        BlockState variantCandidate = geo;
        double variantColorScore = 0;
        BlockColorPalette.Family family = palette.nearestFamily(slot, target);
        if (family != null) {
            Block variantBlock = BlockColorPalette.variantFor(family, slot);
            if (variantBlock != null) {
                variantCandidate = BlockPalette.copyProperties(geo, variantBlock.defaultBlockState());
                variantColorScore = colorScore(family.color, target);
            }
        }
        double variantScore = shapeWeight + (1 - shapeWeight) * variantColorScore;

        if (fullEntry != null) {
            double fullShapeScore = fillPct / 100.0;
            double fullColorScore = colorScore(fullEntry.color, target);
            double fullScore = shapeWeight * fullShapeScore + (1 - shapeWeight) * fullColorScore;
            if (fullScore > variantScore) return fullEntry.state;
        }
        return variantCandidate;
    }

    private static double colorScore(OklabColor a, OklabColor b) {
        double dist = Math.sqrt(a.distSq(b));
        double s = 1.0 - dist / COLOR_DIST_NORM;
        return s < 0 ? 0 : s;
    }
}

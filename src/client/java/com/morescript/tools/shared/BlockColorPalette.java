package com.morescript.tools.shared;

import net.minecraft.block.Block;
import net.minecraft.block.BlockEntityProvider;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.TransparentBlock;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.Sprite;
import net.minecraft.data.family.BlockFamilies;
import net.minecraft.data.family.BlockFamily;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EmptyBlockView;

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

        for (Block block : Registries.BLOCK) {
            BlockState state = block.getDefaultState();
            if (state.isAir()) continue;
            if (BLACKLIST.contains(block)) continue;
            if (block instanceof BlockEntityProvider) continue;
            if (!Block.isShapeFullCube(state.getCollisionShape(EmptyBlockView.INSTANCE, BlockPos.ORIGIN))) continue;
            if (excludeFluid && !state.getFluidState().isEmpty()) continue;
            if (excludeGlass && (block instanceof TransparentBlock || !state.isOpaque())) continue;
            if (excludeLuminous && state.getLuminance() > 0) continue;

            Integer rgb = averageTextureColor(state);
            if (rgb == null) continue;

            OklabColor color = OklabColor.fromRgb(rgb);
            entries.add(new Entry(state, color));
            colorMap.put(block, color);
        }

        try {
            BlockFamilies.getFamilies().forEach(family -> {
                Block base = family.getBaseBlock();
                OklabColor color = colorMap.get(base);
                if (color == null) return;
                Block stairs = family.getVariant(BlockFamily.Variant.STAIRS);
                Block slab = family.getVariant(BlockFamily.Variant.SLAB);
                Block wall = family.getVariant(BlockFamily.Variant.WALL);
                if (stairs == null && slab == null && wall == null) return;
                families.add(new Family(base, stairs, slab, wall, color));
            });
        } catch (Throwable ignored) {}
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
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            Sprite sprite = mc.getBlockRenderManager().getModel(state).getParticleSprite();
            Identifier sid = sprite.getContents().getId();
            if (sid.getPath().contains("missingno")) return null;
            Identifier tex = Identifier.of(sid.getNamespace(), "textures/" + sid.getPath() + ".png");
            var resource = mc.getResourceManager().getResource(tex);
            if (resource.isEmpty()) return null;
            BufferedImage img;
            try (var in = resource.get().getInputStream()) {
                img = ImageIO.read(in);
            }
            if (img == null) return null;
            int w = img.getWidth();
            int h = Math.min(img.getHeight(), w);
            long r = 0, g = 0, b = 0, count = 0;
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w; x++) {
                    int argb = img.getRGB(x, y);
                    int alpha = (argb >>> 24) & 0xFF;
                    if (alpha < 128) continue;
                    r += (argb >> 16) & 0xFF;
                    g += (argb >> 8) & 0xFF;
                    b += argb & 0xFF;
                    count++;
                }
            }
            if (count == 0) return null;
            return (int) ((r / count) << 16 | (g / count) << 8 | (b / count));
        } catch (Throwable t) {
            return null;
        }
    }
}

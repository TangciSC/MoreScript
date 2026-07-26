package com.morescript.exec;

import com.moulberry.axiom.render.regions.ChunkedBlockRegion;
import com.moulberry.axiom.utils.RegionHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;

public class ScriptStagingRegion {

    private static final ThreadLocal<ScriptStagingRegion> CURRENT = new ThreadLocal<>();

    private ChunkedBlockRegion region = new ChunkedBlockRegion();

    public ScriptStagingRegion() {
        CURRENT.set(this);
    }

    public static ScriptStagingRegion getCurrent() {
        return CURRENT.get();
    }

    public ChunkedBlockRegion getRegion() {
        return region;
    }

    public void stageBlock(int x, int y, int z, int blockId) {
        BlockState st = Block.stateById(blockId);
        if (st != null) region.addBlock(x, y, z, st);
    }

    public BlockState getStaged(BlockPos pos) {
        return region.getBlockStateOrNull(pos.getX(), pos.getY(), pos.getZ());
    }

    public void clearStaged() {
        region = new ChunkedBlockRegion();
    }

    public void apply(String toolName) {
        if (region.count() == 0) return;
        RegionHelper.pushBlockRegionChange(region, toolName);
    }
}

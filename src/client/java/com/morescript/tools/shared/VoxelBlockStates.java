package com.morescript.tools.shared;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DaylightDetectorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.core.Direction;

public final class VoxelBlockStates {

    // Variant type ID protocol. MUST match rust/voxel_lib/src/lib.rs (same constant names).
    // [0]=full, [1,2]=slabs, [3..26]=stairs, [27..32]=trapdoors,
    // [33..38]=pistons, [39..53]=walls, [54..68]=panes, [69]=daylight_detector.
    public static final int TYPE_FULL = 0;
    public static final int SLAB_START = 1;
    public static final int STAIR_START = 3;
    public static final int TRAPDOOR_START = 27;
    public static final int PISTON_START = 33;
    public static final int WALL_START = 39;
    public static final int PANE_START = 54;
    public static final int TYPE_DAYLIGHT_DETECTOR = 69;
    public static final int TYPE_COUNT = 70;

    public static final BlockState FULL;
    public static final BlockState SLAB_BOTTOM;
    public static final BlockState SLAB_TOP;
    public static final BlockState STAIR_SB;
    public static final BlockState STAIR_NB;
    public static final BlockState STAIR_ST;
    public static final BlockState STAIR_NT;
    public static final BlockState STAIR_EB;
    public static final BlockState STAIR_WB;
    public static final BlockState STAIR_ET;
    public static final BlockState STAIR_WT;
    public static final BlockState STAIR_SB_IL;
    public static final BlockState STAIR_NB_IL;
    public static final BlockState STAIR_EB_IL;
    public static final BlockState STAIR_WB_IL;
    public static final BlockState STAIR_ST_IL;
    public static final BlockState STAIR_NT_IL;
    public static final BlockState STAIR_ET_IL;
    public static final BlockState STAIR_WT_IL;
    public static final BlockState STAIR_ST_OL;
    public static final BlockState STAIR_NT_OL;
    public static final BlockState STAIR_WT_OL;
    public static final BlockState STAIR_ET_OL;
    public static final BlockState STAIR_SB_OL;
    public static final BlockState STAIR_NB_OL;
    public static final BlockState STAIR_WB_OL;
    public static final BlockState STAIR_EB_OL;
    public static final BlockState TRAPDOOR_CB;
    public static final BlockState TRAPDOOR_CT;
    public static final BlockState TRAPDOOR_OE;
    public static final BlockState TRAPDOOR_OW;
    public static final BlockState TRAPDOOR_ON;
    public static final BlockState TRAPDOOR_OS;
    public static final BlockState PISTON_UP;
    public static final BlockState PISTON_DOWN;
    public static final BlockState PISTON_WEST;
    public static final BlockState PISTON_EAST;
    public static final BlockState PISTON_NORTH;
    public static final BlockState PISTON_SOUTH;
    public static final BlockState[] WALL_STATES;
    public static final BlockState[] PANE_STATES;

    public static final BlockState DAYLIGHT_DETECTOR;

    static {
        FULL = Blocks.STONE.defaultBlockState();
        SLAB_BOTTOM = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
        SLAB_TOP = Blocks.STONE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP);
        STAIR_SB = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        STAIR_NB = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        STAIR_ST = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        STAIR_NT = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        STAIR_EB = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        STAIR_WB = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        STAIR_ET = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        STAIR_WT = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.STRAIGHT);
        STAIR_SB_IL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
        STAIR_NB_IL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
        STAIR_EB_IL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
        STAIR_WB_IL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
        STAIR_ST_IL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
        STAIR_NT_IL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
        STAIR_ET_IL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
        STAIR_WT_IL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.INNER_LEFT);
        STAIR_ST_OL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.OUTER_LEFT);
        STAIR_NT_OL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.OUTER_LEFT);
        STAIR_WT_OL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.OUTER_LEFT);
        STAIR_ET_OL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.TOP).setValue(StairBlock.SHAPE, StairsShape.OUTER_LEFT);
        STAIR_SB_OL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.OUTER_LEFT);
        STAIR_NB_OL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.NORTH).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.OUTER_LEFT);
        STAIR_WB_OL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.WEST).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.OUTER_LEFT);
        STAIR_EB_OL = Blocks.STONE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.EAST).setValue(StairBlock.HALF, Half.BOTTOM).setValue(StairBlock.SHAPE, StairsShape.OUTER_LEFT);
        TRAPDOOR_CB = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, false).setValue(TrapDoorBlock.HALF, Half.BOTTOM);
        TRAPDOOR_CT = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, false).setValue(TrapDoorBlock.HALF, Half.TOP);
        TRAPDOOR_OE = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.HALF, Half.BOTTOM).setValue(TrapDoorBlock.FACING, Direction.EAST);
        TRAPDOOR_OW = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.HALF, Half.BOTTOM).setValue(TrapDoorBlock.FACING, Direction.WEST);
        TRAPDOOR_ON = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.HALF, Half.BOTTOM).setValue(TrapDoorBlock.FACING, Direction.NORTH);
        TRAPDOOR_OS = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.HALF, Half.BOTTOM).setValue(TrapDoorBlock.FACING, Direction.SOUTH);
        PISTON_UP = Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.EXTENDED, true).setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, Direction.UP);
        PISTON_DOWN = Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.EXTENDED, true).setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, Direction.DOWN);
        PISTON_WEST = Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.EXTENDED, true).setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, Direction.WEST);
        PISTON_EAST = Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.EXTENDED, true).setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, Direction.EAST);
        PISTON_NORTH = Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.EXTENDED, true).setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, Direction.NORTH);
        PISTON_SOUTH = Blocks.PISTON.defaultBlockState().setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.EXTENDED, true).setValue(net.minecraft.world.level.block.piston.PistonBaseBlock.FACING, Direction.SOUTH);
        WALL_STATES = buildWallStates();
        PANE_STATES = buildPaneStates();
        DAYLIGHT_DETECTOR = Blocks.DAYLIGHT_DETECTOR.defaultBlockState()
            .setValue(DaylightDetectorBlock.INVERTED, true)
            .setValue(DaylightDetectorBlock.POWER, 0);
    }

    public static BlockState lookup(int ty) {
        if (ty == TYPE_DAYLIGHT_DETECTOR) return DAYLIGHT_DETECTOR;
        if (ty >= PANE_START) return PANE_STATES[ty - PANE_START];
        if (ty >= WALL_START) return WALL_STATES[ty - WALL_START];
        return switch (ty) {
            case 1 -> SLAB_BOTTOM; case 2 -> SLAB_TOP;
            case 3 -> STAIR_SB; case 4 -> STAIR_NB;
            case 5 -> STAIR_ST; case 6 -> STAIR_NT;
            case 7 -> STAIR_WB; case 8 -> STAIR_EB;
            case 9 -> STAIR_WT; case 10 -> STAIR_ET;
            case 11 -> STAIR_SB_IL; case 12 -> STAIR_NB_IL;
            case 13 -> STAIR_EB_IL; case 14 -> STAIR_WB_IL;
            case 15 -> STAIR_ST_IL; case 16 -> STAIR_NT_IL;
            case 17 -> STAIR_ET_IL; case 18 -> STAIR_WT_IL;
            case 19 -> STAIR_ST_OL; case 20 -> STAIR_NT_OL;
            case 21 -> STAIR_WT_OL; case 22 -> STAIR_ET_OL;
            case 23 -> STAIR_SB_OL; case 24 -> STAIR_NB_OL;
            case 25 -> STAIR_WB_OL; case 26 -> STAIR_EB_OL;
            case 27 -> TRAPDOOR_CB; case 28 -> TRAPDOOR_CT;
            case 29 -> TRAPDOOR_OW; case 30 -> TRAPDOOR_OE;
            case 31 -> TRAPDOOR_OS; case 32 -> TRAPDOOR_ON;
            case 33 -> PISTON_UP; case 34 -> PISTON_DOWN;
            case 35 -> PISTON_EAST; case 36 -> PISTON_WEST;
            case 37 -> PISTON_SOUTH; case 38 -> PISTON_NORTH;
            default -> FULL;
        };
    }

    private static BlockState[] buildWallStates() {
        boolean[][] pats = {
            {false, false, false, false}, {true, false, false, false}, {false, true, false, false},
            {false, false, true, false}, {false, false, false, true}, {true, true, false, false},
            {false, false, true, true}, {true, false, true, false}, {true, false, false, true},
            {false, true, true, false}, {false, true, false, true}, {true, true, true, false},
            {true, true, false, true}, {true, false, true, true}, {false, true, true, true},
        };
        BlockState[] states = new BlockState[15];
        for (int i = 0; i < 15; i++) {
            states[i] = Blocks.COBBLESTONE_WALL.defaultBlockState()
                .setValue(WallBlock.EAST, pats[i][0] ? WallSide.TALL : WallSide.NONE)
                .setValue(WallBlock.WEST, pats[i][1] ? WallSide.TALL : WallSide.NONE)
                .setValue(WallBlock.NORTH, pats[i][2] ? WallSide.TALL : WallSide.NONE)
                .setValue(WallBlock.SOUTH, pats[i][3] ? WallSide.TALL : WallSide.NONE)
                .setValue(WallBlock.UP, false);
        }
        return states;
    }

    private static BlockState[] buildPaneStates() {
        boolean[][] pats = {
            {false, false, false, false}, {true, false, false, false}, {false, true, false, false},
            {false, false, true, false}, {false, false, false, true}, {true, true, false, false},
            {false, false, true, true}, {true, false, true, false}, {true, false, false, true},
            {false, true, true, false}, {false, true, false, true}, {true, true, true, false},
            {true, true, false, true}, {true, false, true, true}, {false, true, true, true},
        };
        BlockState[] states = new BlockState[15];
        for (int i = 0; i < 15; i++) {
            states[i] = Blocks.STAINED_GLASS_PANE.lightGray().defaultBlockState()
                .setValue(IronBarsBlock.EAST, pats[i][0])
                .setValue(IronBarsBlock.WEST, pats[i][1])
                .setValue(IronBarsBlock.NORTH, pats[i][2])
                .setValue(IronBarsBlock.SOUTH, pats[i][3]);
        }
        return states;
    }

    private VoxelBlockStates() {}
}

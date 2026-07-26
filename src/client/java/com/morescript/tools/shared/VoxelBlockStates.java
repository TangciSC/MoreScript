package com.morescript.tools.shared;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DaylightDetectorBlock;
import net.minecraft.block.SlabBlock;
import net.minecraft.block.StairsBlock;
import net.minecraft.block.TrapdoorBlock;
import net.minecraft.block.WallBlock;
import net.minecraft.block.enums.BlockHalf;
import net.minecraft.block.enums.WallShape;
import net.minecraft.block.enums.SlabType;
import net.minecraft.block.enums.StairShape;
import net.minecraft.util.math.Direction;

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
        FULL = Blocks.STONE.getDefaultState();
        SLAB_BOTTOM = Blocks.STONE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.BOTTOM);
        SLAB_TOP = Blocks.STONE_SLAB.getDefaultState().with(SlabBlock.TYPE, SlabType.TOP);
        STAIR_SB = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.SOUTH).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.STRAIGHT);
        STAIR_NB = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.STRAIGHT);
        STAIR_ST = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.SOUTH).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.STRAIGHT);
        STAIR_NT = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.STRAIGHT);
        STAIR_EB = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.STRAIGHT);
        STAIR_WB = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.WEST).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.STRAIGHT);
        STAIR_ET = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.STRAIGHT);
        STAIR_WT = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.WEST).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.STRAIGHT);
        STAIR_SB_IL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.SOUTH).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.INNER_LEFT);
        STAIR_NB_IL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.INNER_LEFT);
        STAIR_EB_IL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.INNER_LEFT);
        STAIR_WB_IL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.WEST).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.INNER_LEFT);
        STAIR_ST_IL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.SOUTH).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.INNER_LEFT);
        STAIR_NT_IL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.INNER_LEFT);
        STAIR_ET_IL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.INNER_LEFT);
        STAIR_WT_IL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.WEST).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.INNER_LEFT);
        STAIR_ST_OL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.SOUTH).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.OUTER_LEFT);
        STAIR_NT_OL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.OUTER_LEFT);
        STAIR_WT_OL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.WEST).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.OUTER_LEFT);
        STAIR_ET_OL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST).with(StairsBlock.HALF, BlockHalf.TOP).with(StairsBlock.SHAPE, StairShape.OUTER_LEFT);
        STAIR_SB_OL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.SOUTH).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.OUTER_LEFT);
        STAIR_NB_OL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.NORTH).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.OUTER_LEFT);
        STAIR_WB_OL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.WEST).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.OUTER_LEFT);
        STAIR_EB_OL = Blocks.STONE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.EAST).with(StairsBlock.HALF, BlockHalf.BOTTOM).with(StairsBlock.SHAPE, StairShape.OUTER_LEFT);
        TRAPDOOR_CB = Blocks.IRON_TRAPDOOR.getDefaultState().with(TrapdoorBlock.OPEN, false).with(TrapdoorBlock.HALF, BlockHalf.BOTTOM);
        TRAPDOOR_CT = Blocks.IRON_TRAPDOOR.getDefaultState().with(TrapdoorBlock.OPEN, false).with(TrapdoorBlock.HALF, BlockHalf.TOP);
        TRAPDOOR_OE = Blocks.IRON_TRAPDOOR.getDefaultState().with(TrapdoorBlock.OPEN, true).with(TrapdoorBlock.HALF, BlockHalf.BOTTOM).with(TrapdoorBlock.FACING, Direction.EAST);
        TRAPDOOR_OW = Blocks.IRON_TRAPDOOR.getDefaultState().with(TrapdoorBlock.OPEN, true).with(TrapdoorBlock.HALF, BlockHalf.BOTTOM).with(TrapdoorBlock.FACING, Direction.WEST);
        TRAPDOOR_ON = Blocks.IRON_TRAPDOOR.getDefaultState().with(TrapdoorBlock.OPEN, true).with(TrapdoorBlock.HALF, BlockHalf.BOTTOM).with(TrapdoorBlock.FACING, Direction.NORTH);
        TRAPDOOR_OS = Blocks.IRON_TRAPDOOR.getDefaultState().with(TrapdoorBlock.OPEN, true).with(TrapdoorBlock.HALF, BlockHalf.BOTTOM).with(TrapdoorBlock.FACING, Direction.SOUTH);
        PISTON_UP = Blocks.PISTON.getDefaultState().with(net.minecraft.block.PistonBlock.EXTENDED, true).with(net.minecraft.block.PistonBlock.FACING, Direction.UP);
        PISTON_DOWN = Blocks.PISTON.getDefaultState().with(net.minecraft.block.PistonBlock.EXTENDED, true).with(net.minecraft.block.PistonBlock.FACING, Direction.DOWN);
        PISTON_WEST = Blocks.PISTON.getDefaultState().with(net.minecraft.block.PistonBlock.EXTENDED, true).with(net.minecraft.block.PistonBlock.FACING, Direction.WEST);
        PISTON_EAST = Blocks.PISTON.getDefaultState().with(net.minecraft.block.PistonBlock.EXTENDED, true).with(net.minecraft.block.PistonBlock.FACING, Direction.EAST);
        PISTON_NORTH = Blocks.PISTON.getDefaultState().with(net.minecraft.block.PistonBlock.EXTENDED, true).with(net.minecraft.block.PistonBlock.FACING, Direction.NORTH);
        PISTON_SOUTH = Blocks.PISTON.getDefaultState().with(net.minecraft.block.PistonBlock.EXTENDED, true).with(net.minecraft.block.PistonBlock.FACING, Direction.SOUTH);
        WALL_STATES = buildWallStates();
        PANE_STATES = buildPaneStates();
        DAYLIGHT_DETECTOR = Blocks.DAYLIGHT_DETECTOR.getDefaultState()
            .with(DaylightDetectorBlock.INVERTED, true)
            .with(DaylightDetectorBlock.POWER, 0);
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
            states[i] = Blocks.ANDESITE_WALL.getDefaultState()
                .with(WallBlock.EAST_WALL_SHAPE, pats[i][0] ? WallShape.TALL : WallShape.NONE)
                .with(WallBlock.WEST_WALL_SHAPE, pats[i][1] ? WallShape.TALL : WallShape.NONE)
                .with(WallBlock.NORTH_WALL_SHAPE, pats[i][2] ? WallShape.TALL : WallShape.NONE)
                .with(WallBlock.SOUTH_WALL_SHAPE, pats[i][3] ? WallShape.TALL : WallShape.NONE)
                .with(WallBlock.UP, false);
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
            states[i] = Blocks.LIGHT_GRAY_STAINED_GLASS_PANE.getDefaultState()
                .with(net.minecraft.block.PaneBlock.EAST, pats[i][0])
                .with(net.minecraft.block.PaneBlock.WEST, pats[i][1])
                .with(net.minecraft.block.PaneBlock.NORTH, pats[i][2])
                .with(net.minecraft.block.PaneBlock.SOUTH, pats[i][3]);
        }
        return states;
    }

    private VoxelBlockStates() {}
}

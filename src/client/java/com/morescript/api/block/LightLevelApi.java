package com.morescript.api.block;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;
import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaError;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.Varargs;
import org.luaj.vm2.lib.VarArgFunction;

public class LightLevelApi {

    public static void register(Globals globals) {
        globals.set("getLightLevel", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("getLightLevel requires 3 arguments: x, y, z");
                }

                int x = args.arg(1).checkint();
                int y = args.arg(2).checkint();
                int z = args.arg(3).checkint();

                var level = Minecraft.getInstance().level;
                if (level == null) {
                    throw new LuaError("getLightLevel: world is not available");
                }

                BlockPos pos = new BlockPos(x, y, z);
                int lightLevel = level.getMaxLocalRawBrightness(pos);

                return LuaValue.valueOf(lightLevel);
            }
        });

        globals.set("getBlockLightLevel", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("getBlockLightLevel requires 3 arguments: x, y, z");
                }

                int x = args.arg(1).checkint();
                int y = args.arg(2).checkint();
                int z = args.arg(3).checkint();

                var level = Minecraft.getInstance().level;
                if (level == null) {
                    throw new LuaError("getBlockLightLevel: world is not available");
                }

                BlockPos pos = new BlockPos(x, y, z);
                int lightLevel = level.getLightEngine().getRawBrightness(pos, 0);

                return LuaValue.valueOf(lightLevel);
            }
        });

        globals.set("getSkyLightLevel", new VarArgFunction() {
            @Override
            public Varargs invoke(Varargs args) {
                if (args.narg() != 3) {
                    throw new LuaError("getSkyLightLevel requires 3 arguments: x, y, z");
                }

                int x = args.arg(1).checkint();
                int y = args.arg(2).checkint();
                int z = args.arg(3).checkint();

                var level = Minecraft.getInstance().level;
                if (level == null) {
                    throw new LuaError("getSkyLightLevel: world is not available");
                }

                BlockPos pos = new BlockPos(x, y, z);
                int lightLevel = level.getLightEngine().getRawBrightness(pos, 0);

                return LuaValue.valueOf(lightLevel);
            }
        });
    }
}

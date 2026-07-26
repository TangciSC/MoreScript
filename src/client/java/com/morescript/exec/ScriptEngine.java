package com.morescript.exec;

import java.util.List;

import com.moulberry.axiom.render.regions.ChunkedBlockRegion;

import org.luaj.vm2.Globals;
import org.luaj.vm2.LuaTable;
import org.luaj.vm2.LuaValue;
import org.luaj.vm2.lib.jse.JsePlatform;

import com.morescript.api.block.BlockApi;
import com.morescript.api.color.ColorApi;
import com.morescript.api.math.DistanceApi;
import com.morescript.api.block.LightLevelApi;
import com.morescript.bootstrap.LuaBootstrapper;
import com.morescript.ide.LuaOutputSink;
import com.morescript.api.math.MathApi;
import com.morescript.api.math.RotationApi;

import com.morescript.api.edit.MiscApi;
import com.morescript.api.noise.aggregate.AggregateNoiseApi;
import com.morescript.api.noise.basic.BasicNoiseApi;
import com.morescript.api.noise.cellular.CellularNoiseApi;
import com.morescript.api.noise.spectral.SpectralNoiseApi;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.BlockPos;

public class ScriptEngine {

    private final Globals globals;
    private final ScriptStagingRegion staging;

    public ScriptEngine(LuaOutputSink outputSink) {
        staging = new ScriptStagingRegion();
        globals = JsePlatform.standardGlobals();

        LuaBootstrapper.setOutputSink(outputSink);
        LuaBootstrapper.registerAll(globals);

        ScriptBuiltins.registerBlocksTable(globals);
        ScriptBuiltins.registerBuiltins(globals, staging);
        ScriptBuiltins.registerPlayerVars(globals);

        registerApis();
    }

    public ChunkedBlockRegion getRegion() {
        return staging.getRegion();
    }

    public void stageBlock(int x, int y, int z, int blockId) {
        staging.stageBlock(x, y, z, blockId);
    }

    public BlockState getStaged(BlockPos pos) {
        return staging.getStaged(pos);
    }

    public void clearStaged() {
        staging.clearStaged();
    }

    public void apply() {
        staging.apply("RunTool");
    }

    private void registerApis() {
        LightLevelApi.register(globals);
        DistanceApi.register(globals);
        ColorApi.register(globals);
        MathApi.register(globals);

        RotationApi.register(globals);
        MiscApi.register(globals);
        BlockApi.register(globals);
        BasicNoiseApi.register(globals);
        CellularNoiseApi.register(globals);
        AggregateNoiseApi.register(globals);
        SpectralNoiseApi.register(globals);
    }

    public void setPos(int x, int y, int z) {
        globals.set("x", LuaValue.valueOf(x));
        globals.set("y", LuaValue.valueOf(y));
        globals.set("z", LuaValue.valueOf(z));
    }

    public void setIndex(int i) {
        globals.set("index", LuaValue.valueOf(i));
    }

    public void setGizmoPositions(List<net.minecraft.world.phys.Vec3> positions) {
        var t = new LuaTable();
        for (int i = 0; i < positions.size(); i++) {
            var v = positions.get(i);
            var pt = new LuaTable();
            pt.set(1, LuaValue.valueOf(v.x));
            pt.set(2, LuaValue.valueOf(v.y));
            pt.set(3, LuaValue.valueOf(v.z));
            t.set(i + 1, pt);
        }
        globals.set("gizmo_points", t);
        globals.set("gizmo_count", LuaValue.valueOf(positions.size()));
    }

    public LuaValue run(String code) {
        try {
            return globals.load(code).call();
        } catch (Exception e) {
            throw new RuntimeException("Script error: " + e.getMessage(), e);
        }
    }

    public LuaValue compile(String code) {
        return globals.load(code);
    }

    public LuaValue runCompiled(LuaValue fn) {
        try {
            return fn.call();
        } catch (Exception e) {
            throw new RuntimeException("Script error: " + e.getMessage(), e);
        }
    }

    public String[] splitOnce(String script) {
        String[] lines = script.split("\r?\n");
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].trim().equals("$once$")) {
                String before = String.join("\n", java.util.Arrays.copyOfRange(lines, 0, i));
                String after = String.join("\n", java.util.Arrays.copyOfRange(lines, i + 1, lines.length));
                return new String[]{before, after};
            }
        }
        return new String[]{script, null};
    }
}

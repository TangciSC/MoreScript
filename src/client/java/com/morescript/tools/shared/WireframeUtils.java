package com.morescript.tools.shared;

import com.github.quickhull3d.Point3d;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.core_rendering.AxiomRenderPipelines;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.core_rendering.AxiomRenderer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.render.AxiomWorldRenderContext;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.render.Shapes;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;

import com.moulberry.axiom.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.Vec3d;
import java.util.*;

public final class WireframeUtils {
    private static final com.mojang.blaze3d.vertex.VertexFormat LINES_FORMAT = com.mojang.blaze3d.vertex.VertexFormat.builder().add("Position", com.mojang.blaze3d.vertex.VertexFormatElement.POSITION).add("Color", com.mojang.blaze3d.vertex.VertexFormatElement.COLOR).add("Normal", com.mojang.blaze3d.vertex.VertexFormatElement.NORMAL).add("LineWidth", com.mojang.blaze3d.vertex.VertexFormatElement.LINE_WIDTH).build();

    public static long encodeEdge(int a, int b) {
        return a < b ? ((long) a << 32) | (b & 0xFFFFFFFFL) : ((long) b << 32) | (a & 0xFFFFFFFFL);
    }

    public static Set<Long> extractEdges(int[][] faces, Set<Long> diagonals) {
        Set<Long> edges = new HashSet<>();
        for (int[] face : faces) {
            for (int k = 0; k < face.length; k++) {
                int a = face[k], b = face[(k + 1) % face.length];
                long key = encodeEdge(a, b);
                if (diagonals == null || !diagonals.contains(key)) {
                    edges.add(key);
                }
            }
        }
        return edges;
    }

    public static void renderEdges(AxiomWorldRenderContext ctx, Point3d[] verts, Set<Long> edges, float r, float g, float b) {
        renderEdges(ctx, verts, edges, r, g, b, r, g, b, 0.35f);
    }

    public static void renderEdges(AxiomWorldRenderContext ctx, Point3d[] verts, Set<Long> edges,
        float or, float og, float ob, float tr, float tg, float tb, float ta) {
        var ps = ctx.poseStack();
        var vcp = VertexConsumerProvider.shared();
        var buf = vcp.begin(com.mojang.blaze3d.vertex.VertexFormat.DrawMode.LINES, LINES_FORMAT);
        ps.push();
        ps.translate(-ctx.position().x, -ctx.position().y, -ctx.position().z);
        var entry = ps.peek();

        for (long edge : edges) {
            int a = (int) (edge >>> 32);
            int d = (int) (edge & 0xFFFFFFFFL);
            Point3d p1 = verts[a];
            Point3d p2 = verts[d];
            Shapes.line(buf, entry, new Vec3d(p1.x, p1.y, p1.z), new Vec3d(p2.x, p2.y, p2.z));
        }

        ps.pop();
        var mesh = vcp.build();
        AxiomRenderer.setLineWidthLegacy(2.0f);
        AxiomRenderer.setShaderColour(or, og, ob, 1);
        AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_WITHOUT_WRITE_DEPTH, null, mesh, false);
        AxiomRenderer.setShaderColour(tr, tg, tb, ta);
        AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_IGNORE_DEPTH, null, mesh, true);
        AxiomRenderer.setLineWidthLegacy(1.0f);
        AxiomRenderer.setShaderColour(1, 1, 1, 1);
    }

    private WireframeUtils() {}
}

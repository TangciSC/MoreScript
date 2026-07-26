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
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.world.phys.Vec3;
import java.util.*;

public final class WireframeUtils {
    private static final com.mojang.blaze3d.vertex.VertexFormat LINES_FORMAT = com.mojang.blaze3d.vertex.DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH;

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
        var buf = vcp.begin(com.mojang.blaze3d.PrimitiveTopology.LINES, LINES_FORMAT);
        ps.pushPose();
        ps.translate(-ctx.position().x, -ctx.position().y, -ctx.position().z);
        var entry = ps.last();

        for (long edge : edges) {
            int a = (int) (edge >>> 32);
            int d = (int) (edge & 0xFFFFFFFFL);
            Point3d p1 = verts[a];
            Point3d p2 = verts[d];
            Shapes.line(buf, entry, new Vec3(p1.x, p1.y, p1.z), new Vec3(p2.x, p2.y, p2.z));
        }

        ps.popPose();
        var mesh = vcp.build();
        var drawBuf = new com.moulberry.axiom.core_rendering.AxiomDrawBuffer(com.moulberry.axiom.core_rendering.AxiomBufferUsage.STATIC_READ);
        drawBuf.upload(mesh);
        AxiomRenderer.setLineWidthLegacy(2.0f);
        AxiomRenderer.setShaderColour(or, og, ob, 1);
        AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_WITHOUT_WRITE_DEPTH, null, drawBuf);
        AxiomRenderer.setShaderColour(tr, tg, tb, ta);
        AxiomRenderer.renderPipeline(AxiomRenderPipelines.LINES_IGNORE_DEPTH, null, drawBuf);
        AxiomRenderer.setLineWidthLegacy(1.0f);
        AxiomRenderer.setShaderColour(1, 1, 1, 1);
    }

    private WireframeUtils() {}
}

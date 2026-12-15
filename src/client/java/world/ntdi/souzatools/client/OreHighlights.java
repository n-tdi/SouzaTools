package world.ntdi.souzatools.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelExtractionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import world.ntdi.souzatools.SouzaTools;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Face perimeters, not the glowing entity outline pass: terrain depth is always respected. */
final class OreHighlights {
    private static final int RADIUS = 12;
    private static final int MAX_ORES = 128;
    private static final int REFRESH_TICKS = 10;
    private static final double SURFACE_OFFSET = 0.0001;
    private static final int SEGMENTS = 8;
    private static final float LINE_WIDTH = 16.0f;
    private static final Direction[] DIRECTIONS = Direction.values();
    // The vanilla LINES pipeline uses the normal depth test. No view-offset transform,
    // outline framebuffer, or see-through/translucent-lines pipeline is used here.
    private static final RenderType LINES = RenderType.create("souzatools_ore_edges",
            RenderSetup.builder(fullbrightPipeline()).createRenderSetup());
    private static final RenderStateDataKey<Frame> FRAME = RenderStateDataKey.create(() -> "souzatools ore edges");

    private static RenderPipeline fullbrightPipeline() {
        var base = RenderPipelines.LINES;
        var builder = RenderPipeline.builder()
                .withLocation(SouzaTools.id("pipeline/fullbright_ore_edges"))
                .withVertexShader(base.getVertexShader())
                .withFragmentShader(SouzaTools.id("core/fullbright_ore_edges"))
                .withVertexBinding(0, base.getVertexFormatBinding(0))
                .withPrimitiveTopology(base.getPrimitiveTopology())
                .withDepthStencilState(base.getDepthStencilState())
                .withColorTargetState(base.getColorTargetState())
                .withCull(false);
        base.getBindGroupLayouts().forEach(builder::withBindGroupLayout);
        return RenderPipelines.register(builder.build());
    }

    private ClientLevel cachedLevel;
    private BlockPos scanCenter;
    private int ticksUntilScan;
    private List<BlockPos> candidates = List.of();

    private record Segment(Vec3 from, Vec3 to, float startHue, float endHue) { }
    private record Frame(List<Segment> segments, float phase) { }

    static void register() {
        OreHighlights highlights = new OreHighlights();
        ClientTickEvents.END_CLIENT_TICK.register(highlights::tick);
        LevelExtractionEvents.END_EXTRACTION.register(highlights::extract);
        LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
            Frame frame = context.levelState().getData(FRAME);
            if (frame == null || frame.segments().isEmpty()) return;
            // Extracted coordinates are already camera-relative. Capture only immutable frame data.
            context.submitNodeCollector().submitCustomGeometry(context.poseStack(), LINES,
                    (pose, vertices) -> draw(frame, pose, vertices));
        });
    }

    private void tick(Minecraft client) {
        if (client.level == null || client.player == null) {
            cachedLevel = null;
            candidates = List.of();
            scanCenter = null;
            return;
        }
        BlockPos center = client.gameRenderer.mainCamera().blockPosition();
        if (cachedLevel != client.level || scanCenter == null || scanCenter.distSqr(center) > 16) {
            ticksUntilScan = 0;
        }
        if (ticksUntilScan-- > 0) return;
        ticksUntilScan = REFRESH_TICKS - 1;
        cachedLevel = client.level;
        scanCenter = center.immutable();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RADIUS, -RADIUS, -RADIUS),
                center.offset(RADIUS, RADIUS, RADIUS))) {
            if (center.distSqr(pos) > RADIUS * RADIUS || !cachedLevel.hasChunkAt(pos)) continue;
            if (!isValuable(cachedLevel.getBlockState(pos))) continue;
            for (Direction direction : DIRECTIONS) {
                if (isExposed(cachedLevel, pos, direction)) {
                    found.add(pos.immutable());
                    break;
                }
            }
        }
        found.sort(Comparator.comparingDouble(center::distSqr));
        candidates = List.copyOf(found.subList(0, Math.min(MAX_ORES, found.size())));
    }

    static boolean isValuable(BlockState state) {
        return state.is(Blocks.ANCIENT_DEBRIS) || state.is(Blocks.DIAMOND_ORE)
                || state.is(Blocks.DEEPSLATE_DIAMOND_ORE) || state.is(Blocks.EMERALD_ORE)
                || state.is(Blocks.DEEPSLATE_EMERALD_ORE);
    }

    private static boolean isExposed(ClientLevel level, BlockPos pos, Direction direction) {
        BlockPos neighbor = pos.relative(direction);
        return level.hasChunkAt(neighbor) && !level.getBlockState(neighbor).isSolidRender();
    }

    private void extract(LevelExtractionContext context) {
        context.levelState().setData(FRAME, null);
        var client = Minecraft.getInstance();
        if (cachedLevel != context.level() || client.player == null || client.gui.hud.isHidden()
                || client.getDebugOverlay().showDebugScreen()) return;
        Vec3 camera = context.camera().position();
        List<Segment> segments = new ArrayList<>();
        for (BlockPos pos : candidates) {
            if (!context.level().hasChunkAt(pos) || !isValuable(context.level().getBlockState(pos))) continue;
            Vec3 center = Vec3.atCenterOf(pos);
            if (camera.distanceToSqr(center) > RADIUS * RADIUS
                    || !context.camera().getCullFrustum().isVisible(new AABB(pos))) continue;
            int edges = 0;
            for (Direction direction : DIRECTIONS) {
                Vec3 normal = Vec3.atLowerCornerOf(direction.getUnitVec3i());
                if (camera.subtract(center).dot(normal) <= 0.5 || !isExposed(context.level(), pos, direction)) continue;
                int axis = direction.getAxis().ordinal();
                int side = direction.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
                for (int edge = 0; edge < 12; edge++) {
                    int start = edgeStart(edge);
                    if (edge / 4 != axis && ((start >> axis) & 1) == side) edges |= 1 << edge;
                }
            }
            // Let terrain depth clip individual pixels, including faces whose center is hidden.
            if (edges != 0) {
                collectSegments(context, camera, pos, center, edges, segments);
            }
        }
        float phase = (System.nanoTime() % 6_000_000_000L) / 6_000_000_000f;
        context.levelState().setData(FRAME, new Frame(List.copyOf(segments), phase));
    }

    private static void collectSegments(LevelExtractionContext context, Vec3 camera, BlockPos ore,
                                              Vec3 center, int edges, List<Segment> output) {
        for (int edge = 0; edge < 12; edge++) {
            if ((edges & (1 << edge)) == 0) continue;
            int startVertex = edgeStart(edge);
            Vec3 from = corner(center, startVertex);
            Vec3 to = corner(center, startVertex | (1 << (edge / 4)));
            float hue = Integer.bitCount(startVertex) / 3f;
            for (int segment = 0; segment < SEGMENTS; segment++) {
                float start = segment / (float) SEGMENTS;
                float end = (segment + 1) / (float) SEGMENTS;
                Vec3 first = from.lerp(to, start);
                Vec3 last = from.lerp(to, end);
                Vec3 projectedFirst = null;
                Vec3 projectedLast = null;
                // Only move a segment forward if the hazard is visible along the edge.
                if (hazardFront(context, camera, first.lerp(last, 0.5).lerp(center, 0.002), ore) != null) {
                    projectedFirst = hazardFront(context, camera, first.lerp(center, 0.002), ore);
                    projectedLast = hazardFront(context, camera, last.lerp(center, 0.002), ore);
                }
                if (projectedFirst == null || projectedLast == null) {
                    projectedFirst = first.subtract(camera);
                    projectedLast = last.subtract(camera);
                }
                output.add(new Segment(projectedFirst, projectedLast, hue + start / 3, hue + end / 3));
            }
        }
    }

    private static Vec3 hazardFront(LevelExtractionContext context, Vec3 camera, Vec3 target, BlockPos ore) {
        var hazard = context.level().clip(new ClipContext(camera, target, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.ANY, context.camera().entity()) {
            @Override
            public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos pos) {
                return state.is(BlockTags.FIRE) ? Shapes.block() : super.getBlockShape(state, level, pos);
            }

            @Override
            public VoxelShape getFluidShape(FluidState state, BlockGetter level, BlockPos pos) {
                return state.is(FluidTags.LAVA) ? super.getFluidShape(state, level, pos) : Shapes.empty();
            }
        });
        if (hazard.getType() != HitResult.Type.BLOCK) return null;
        BlockPos hit = hazard.getBlockPos();
        if (!context.level().getFluidState(hit).is(FluidTags.LAVA)
                && !context.level().getBlockState(hit).is(BlockTags.FIRE)) return null;
        var solid = context.level().clip(new ClipContext(camera, target, ClipContext.Block.OUTLINE,
                ClipContext.Fluid.NONE, context.camera().entity()) {
            @Override
            public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos pos) {
                return state.is(BlockTags.FIRE) ? Shapes.empty() : super.getBlockShape(state, level, pos);
            }
        });
        if (solid.getType() != HitResult.Type.BLOCK || !solid.getBlockPos().equals(ore)) return null;
        // Keep the projected line depth-tested against geometry in front of the hazard.
        return hazard.getLocation().subtract(camera).scale(0.995);
    }

    // Vertices are XYZ bit masks. Each of the three axes has four unique edges.
    private static int edgeStart(int edge) {
        int axis = edge / 4;
        int lowMask = (1 << axis) - 1;
        int sides = edge % 4;
        return (sides & lowMask) | ((sides & ~lowMask) << 1);
    }

    private static Vec3 corner(Vec3 center, int vertex) {
        double half = 0.5;
        return center.add((vertex & 1) == 0 ? -half : half,
                (vertex & 2) == 0 ? -half : half, (vertex & 4) == 0 ? -half : half);
    }

    private static void draw(Frame frame, PoseStack.Pose pose, VertexConsumer vertices) {
        for (Segment segment : frame.segments()) {
            Vec3 tangent = segment.to().subtract(segment.from()).normalize();
            vertex(vertices, pose, segment.from(), tangent, rainbow(frame.phase() + segment.startHue()));
            vertex(vertices, pose, segment.to(), tangent, rainbow(frame.phase() + segment.endHue()));
        }
    }

    static int rainbow(float hue) {
        return 0xFF000000 | Mth.hsvToRgb(hue - (float) Math.floor(hue), 0.85f, 1f);
    }

    private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, Vec3 point, Vec3 tangent, int color) {
        vertices.addVertex(pose, (float) point.x, (float) point.y, (float) point.z).setColor(color)
                .setNormal(pose, (float) tangent.x, (float) tangent.y, (float) tangent.z).setLineWidth(LINE_WIDTH);
    }
}

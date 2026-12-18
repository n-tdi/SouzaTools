package world.ntdi.souzatools.client;

import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommands.literal;

final class AfkSleep {
    private static final int RETRY_TICKS = 100;

    private boolean enabled;
    private int cooldown;

    static void register() {
        AfkSleep mode = new AfkSleep();
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(literal("souzatools").then(literal("afk").executes(context -> {
                    mode.enabled = !mode.enabled;
                    mode.cooldown = 0;
                    context.getSource().sendFeedback(Component.literal(mode.enabled
                            ? "AFK sleep enabled. Stay within reach of a bed."
                            : "AFK sleep disabled."));
                    return 1;
                }))));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> mode.enabled = false);
        ClientTickEvents.END_CLIENT_TICK.register(mode::tick);
    }

    private void tick(Minecraft client) {
        var player = client.player;
        var level = client.level;
        if (!enabled || player == null || level == null || client.gameMode == null
                || !Level.OVERWORLD.equals(level.dimension()) || !player.isAlive()
                || player.isSleeping() || player.isSpectator() || player.isShiftKeyDown()
                || client.gui.screen() != null) return;

        long time = Math.floorMod(level.getOverworldClockTime(), 24000L);
        if (time < 12542 || time >= 23460) {
            cooldown = 0;
            return;
        }
        if (cooldown > 0) {
            cooldown--;
            return;
        }
        cooldown = RETRY_TICKS;

        Vec3 eye = player.getEyePosition();
        double reach = player.blockInteractionRange();
        int radius = (int) Math.ceil(reach);
        BlockPos center = BlockPos.containing(eye);
        BlockHitResult nearest = null;
        double nearestDistance = reach * reach;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-radius, -radius, -radius),
                center.offset(radius, radius, radius))) {
            if (!level.hasChunkAt(pos) || !player.isWithinBlockInteractionRange(pos, 0)) continue;
            var state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof BedBlock) || state.getValue(BedBlock.OCCUPIED)) continue;

            BlockPos head = state.getValue(BedBlock.PART) == BedPart.HEAD
                    ? pos : pos.relative(state.getValue(BedBlock.FACING));
            if (!level.hasChunkAt(head)) continue;
            var headState = level.getBlockState(head);
            if (headState.getBlock() != state.getBlock() || headState.getValue(BedBlock.PART) != BedPart.HEAD
                    || headState.getValue(BedBlock.OCCUPIED)) continue;
            var rule = level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, head);
            if (rule.explodes() || !rule.canSleep(level)) continue;

            BlockHitResult hit = level.clip(new ClipContext(eye, Vec3.atCenterOf(pos).add(0, -0.2, 0),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
            if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(pos)) continue;
            double distance = eye.distanceToSqr(hit.getLocation());
            if (distance <= nearestDistance) {
                nearest = hit;
                nearestDistance = distance;
            }
        }
        if (nearest != null) client.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, nearest);
    }
}

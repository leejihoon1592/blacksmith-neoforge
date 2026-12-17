package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID)
final class BellowsUse {
    // Older saves may contain just the front block. Defer world edits until the chunk ticks.
    @SubscribeEvent
    static void onChunkLoad(net.neoforged.neoforge.event.level.ChunkEvent.Load event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getChunk() instanceof net.minecraft.world.level.chunk.LevelChunk chunk)) return;
        chunk.findBlocks(state -> state.getBlock() instanceof BellowsBlock && !state.getValue(BellowsBlock.REAR),
                (pos, state) -> level.scheduleTick(pos.immutable(), state.getBlock(), 2));
    }

    private static final int PRESS_TICKS = 16;
    private static final int RETURN_TICKS = 4;
    private static final Map<ServerPlayer, Stroke> STROKES = new HashMap<>();

    enum Release implements CustomPacketPayload {
        INSTANCE;

        private static final Type<Release> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(BlacksmithMod.MODID, "release_bellows"));
        private static final StreamCodec<FriendlyByteBuf, Release> CODEC = StreamCodec.unit(INSTANCE);

        @Override public Type<Release> type() { return TYPE; }
    }

    private static final class Stroke {
        final ServerLevel level;
        final BlockPos pos;
        final long started;
        long blown = -1;
        int compressed;
        boolean released;
        boolean finished;

        Stroke(ServerLevel level, BlockPos pos) {
            this.level = level;
            this.pos = pos.immutable();
            started = level.getGameTime();
        }

        int heldTicks() {
            return (int) Math.clamp(level.getGameTime() - started, 0L, PRESS_TICKS);
        }

        void pose(int compression) {
            if (!level.hasChunkAt(pos)) return;
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof BellowsBlock && state.getValue(BellowsBlock.COMPRESSION) != compression) {
                BellowsBlock.setCompression(level, pos, state, compression);
            }
        }

        void blow() {
            int held = heldTicks();
            int heat = 20 + 80 * Math.max(0, held - 1) / (PRESS_TICKS - 1);
            compressed = Math.max(1, held * BellowsBlock.MAX_COMPRESSION / PRESS_TICKS);
            pose(compressed);
            blown = level.getGameTime();
            BellowsBlock.deliverAir(level.getBlockState(pos), level, pos, heat);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
                    0.2F + heat * 0.006F, 1.35F - heat * 0.004F);
        }
    }

    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Release.TYPE, Release.CODEC, (message, context) -> {
            if (!(context.player() instanceof ServerPlayer player)) return;
            Stroke stroke = STROKES.get(player);
            if (stroke == null || stroke.released) return;
            stroke.released = true;
            if (stroke.finished) STROKES.remove(player);
            else if (stroke.blown < 0 && valid(player, stroke)) stroke.blow();
        });
    }

    static void begin(ServerPlayer player, BlockPos pos) {
        ServerLevel level = player.serverLevel();
        if (STROKES.containsKey(player) || isMoving(level, pos)) return;
        STROKES.put(player, new Stroke(level, pos));
        level.scheduleTick(pos, level.getBlockState(pos).getBlock(), PRESS_TICKS + RETURN_TICKS + 1);
    }

    static boolean isMoving(ServerLevel level, BlockPos pos) {
        return STROKES.values().stream().anyMatch(stroke ->
                !stroke.finished && stroke.level == level && stroke.pos.equals(pos));
    }

    private static boolean valid(ServerPlayer player, Stroke stroke) {
        if (!player.isAlive() || player.serverLevel() != stroke.level || !stroke.level.hasChunkAt(stroke.pos)) return false;
        var head = stroke.level.getBlockState(stroke.pos);
        if (!(head.getBlock() instanceof BellowsBlock) || head.getValue(BellowsBlock.REAR)) return false;
        BlockPos rear = stroke.pos.relative(head.getValue(BellowsBlock.FACING).getOpposite());
        return player.canInteractWithBlock(stroke.pos, 0.0) || player.canInteractWithBlock(rear, 0.0);
    }

    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        Stroke stroke = STROKES.get(player);
        if (stroke == null || stroke.finished) return;
        if (!valid(player, stroke)) {
            stroke.pose(0);
            stroke.finished = true;
        } else if (stroke.blown >= 0) {
            int remaining = Math.max(0, RETURN_TICKS - (int) (stroke.level.getGameTime() - stroke.blown));
            stroke.pose((stroke.compressed * remaining + RETURN_TICKS - 1) / RETURN_TICKS);
            stroke.finished = remaining == 0;
        } else if (stroke.released || stroke.heldTicks() >= PRESS_TICKS) {
            stroke.blow();
        } else {
            stroke.pose(stroke.heldTicks() * BellowsBlock.MAX_COMPRESSION / PRESS_TICKS);
        }
        if (stroke.finished && stroke.released) STROKES.remove(player);
    }

    @SubscribeEvent
    static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Stroke stroke = STROKES.remove(player);
            if (stroke != null && !stroke.finished) stroke.pose(0);
        }
    }
}

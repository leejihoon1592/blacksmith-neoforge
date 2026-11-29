package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

final class BlueprintNetwork {
    private record Draft(int menuId, String model) implements CustomPacketPayload {
        private static final Type<Draft> TYPE = new Type<>(
                ResourceLocation.fromNamespaceAndPath(BlacksmithMod.MODID, "draft_blueprint"));
        private static final StreamCodec<FriendlyByteBuf, Draft> CODEC = StreamCodec.of(
                (buf, message) -> {
                    buf.writeVarInt(message.menuId());
                    buf.writeUtf(message.model(), 192);
                },
                buf -> new Draft(buf.readVarInt(), buf.readUtf(192)));

        @Override public Type<Draft> type() { return TYPE; }
    }

    private BlueprintNetwork() {}

    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(Draft.TYPE, Draft.CODEC, (message, context) -> {
            var player = context.player();
            if (player.containerMenu instanceof BlueprintMenu menu && menu.containerId == message.menuId()) {
                menu.draft(player, message.model());
            }
        });
    }

    static void draft(BlueprintMenu menu, ResourceLocation model) {
        PacketDistributor.sendToServer(new Draft(menu.containerId, model.getPath()));
    }
}

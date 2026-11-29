package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
final class BellowsClient {
    private static boolean pressing;

    static boolean begin() {
        if (pressing) return false;
        pressing = true;
        return true;
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (!pressing) return;
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            pressing = false;
        } else if (client.screen != null || !client.options.keyUse.isDown()) {
            pressing = false;
            PacketDistributor.sendToServer(BellowsUse.Release.INSTANCE);
        }
    }
}

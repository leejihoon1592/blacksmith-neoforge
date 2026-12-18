package io.github.leejihoon1592.blacksmith.building;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.world.level.GrassColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class TerrainColors {
    private TerrainColors() {}

    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Block event) {
        for (var entry : BlacksmithMod.BLOCKS.getEntries()) {
            if (entry.get() instanceof TerrainSoil.Slab || entry.get() instanceof TerrainSoil.Stairs) {
                event.register((state, level, pos, tint) -> level == null || pos == null
                        ? GrassColor.getDefaultColor() : BiomeColors.getAverageGrassColor(level, pos), entry.get());
            }
        }
    }
}

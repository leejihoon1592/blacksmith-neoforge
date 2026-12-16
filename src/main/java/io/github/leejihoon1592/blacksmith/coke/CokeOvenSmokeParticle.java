package io.github.leejihoon1592.blacksmith.coke;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.CampfireSmokeParticle;
import net.minecraft.client.particle.SpriteSet;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class CokeOvenSmokeParticle extends CampfireSmokeParticle {
    private CokeOvenSmokeParticle(ClientLevel level, double x, double y, double z,
                                  double dx, double dy, double dz, SpriteSet sprites, float brightness) {
        super(level, x, y, z, dx, dy, dz, false);
        setColor(brightness, brightness, brightness);
        pickSprite(sprites);
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(CokeOvenBlocks.BLACK_SMOKE.get(), sprites ->
                (options, level, x, y, z, dx, dy, dz) ->
                        new CokeOvenSmokeParticle(level, x, y, z, dx, dy, dz, sprites, 0.16F));
        event.registerSpriteSet(CokeOvenBlocks.GRAY_SMOKE.get(), sprites ->
                (options, level, x, y, z, dx, dy, dz) ->
                        new CokeOvenSmokeParticle(level, x, y, z, dx, dy, dz, sprites, 0.53F));
    }
}

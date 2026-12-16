package io.github.leejihoon1592.blacksmith.building;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.CampfireSmokeParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = BlacksmithMod.MODID, value = Dist.CLIENT)
public final class BuildingChimneySmokeParticle extends CampfireSmokeParticle {
    private BuildingChimneySmokeParticle(ClientLevel level, double x, double y, double z,
                                          double dx, double dy, double dz, SpriteSet sprites) {
        super(level, x, y, z, dx, dy, dz, false);
        pickSprite(sprites);
        // Scale vertical travel without changing particle lifetime or horizontal drift.
        if (level.getBlockEntity(BlockPos.containing(x, y, z).below()) instanceof BuildingChimneyEntity chimney) {
            var opening = chimney.opening();
            if (opening != null) {
                int steps = opening.size() - 1;
                quadSize *= opening.size() >= 3 ? opening.size() + 1.0F : 1.0F + 0.5F * steps;
                float rise = 1.0F + 0.25F * steps;
                yd *= rise;
                gravity *= rise;
            }
        }
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(BuildingChimneyBlock.SMOKE.get(), sprites ->
                (options, level, x, y, z, dx, dy, dz) ->
                        new BuildingChimneySmokeParticle(level, x, y, z, dx, dy, dz, sprites));
    }
}

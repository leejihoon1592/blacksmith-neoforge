package io.github.leejihoon1592.blacksmith.item;

import io.github.leejihoon1592.blacksmith.blueprint.DaggerStyle;
import io.github.leejihoon1592.blacksmith.smelting.ForgeHeat;
import io.github.leejihoon1592.blacksmith.smelting.MetalPalette;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

public final class ForgedBladeItem extends Item {
    private static final String MATERIAL = "BladeMaterial";

    public ForgedBladeItem(Properties properties) {
        super(properties);
    }

    @Override
    public net.minecraft.network.chat.Component getName(ItemStack stack) {
        return io.github.leejihoon1592.blacksmith.blueprint.ForgingQuality.gradedName(
                stack, DaggerStyle.partName(stack, super.getName(stack)));
    }

    public static CompoundTag material(ItemStack stack) {
        return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getCompound(MATERIAL);
    }

    public static int color(ItemStack stack) {
        CompoundTag material = material(stack);
        return material.contains("Color") ? material.getInt("Color") : MetalPalette.color("");
    }

    public static void setMaterial(ItemStack stack, CompoundTag material) {
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.put(MATERIAL, material.copy()));
    }

    @Override
    public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
        if (entity.level() instanceof ServerLevel level && ForgeHeat.temperature(stack, level.getGameTime()) > ForgeHeat.AMBIENT) {
            var pos = entity.blockPosition();
            var fluid = level.getFluidState(pos);
            if (fluid.is(FluidTags.WATER) && entity.getY() < pos.getY() + fluid.getHeight(level, pos)) {
                ItemStack cooled = stack.copy();
                ForgeHeat.clearTemperature(cooled);
                entity.setItem(cooled);
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 1.4F);
                level.sendParticles(ParticleTypes.CLOUD, entity.getX(), pos.getY() + fluid.getHeight(level, pos),
                        entity.getZ(), 8, 0.12, 0.06, 0.12, 0.01);
            }
        }
        return false;
    }
}

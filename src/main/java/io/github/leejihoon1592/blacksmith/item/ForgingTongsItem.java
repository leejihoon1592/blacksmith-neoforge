package io.github.leejihoon1592.blacksmith.item;

import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;

import java.util.List;

public final class ForgingTongsItem extends Item {
    public ForgingTongsItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack tongs = player.getItemInHand(hand);
        ItemStack held = held(tongs);
        if (!(held.getItem() instanceof ForgedBladeItem)) return InteractionResultHolder.pass(tongs);
        var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
        var pos = hit.getBlockPos();
        var fluid = level.getFluidState(pos);
        if (hit.getType() != HitResult.Type.BLOCK || !fluid.is(FluidTags.WATER)) {
            return InteractionResultHolder.pass(tongs);
        }
        if (!level.isClientSide) {
            double y = pos.getY() + fluid.getHeight(level, pos) * 0.5;
            var dropped = new ItemEntity(level, pos.getX() + 0.5, y, pos.getZ() + 0.5, held, 0, -0.05, 0);
            dropped.setDefaultPickUpDelay();
            if (!level.addFreshEntity(dropped)) return InteractionResultHolder.fail(tongs);
            tongs.remove(DataComponents.CONTAINER);
        }
        return InteractionResultHolder.sidedSuccess(tongs, level.isClientSide);
    }

    public static ItemStack held(ItemStack tongs) {
        return tongs.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyOne();
    }

    public static void transfer(ItemStack tongs, Container surface, int slot) {
        ItemStack held = held(tongs);
        ItemStack onSurface = surface.getItem(slot);
        if (held.isEmpty() && !onSurface.isEmpty()) {
            tongs.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(surface.removeItem(slot, 1))));
        } else if (!held.isEmpty() && onSurface.isEmpty()) {
            surface.setItem(slot, held);
            tongs.remove(DataComponents.CONTAINER);
        }
    }
}

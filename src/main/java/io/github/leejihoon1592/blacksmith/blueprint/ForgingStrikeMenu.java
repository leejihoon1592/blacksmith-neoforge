package io.github.leejihoon1592.blacksmith.blueprint;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;

final class ForgingStrikeMenu extends AbstractContainerMenu {
    static Component scoreLabel(int difficulty, int points, boolean legacy) {
        int maximum = ForgingQuality.maximumPoints(difficulty, legacy);
        return Component.literal(ForgingQuality.displayScore(difficulty, points) + " / "
                + ForgingQuality.displayScore(difficulty, maximum) + " (")
                .append(ForgingQuality.label(ForgingQuality.grade(difficulty, points, legacy)))
                .append(")");
    }

    final int duration;
    final int target;
    final int hit;
    final int total;
    final Component score;
    private final ForgingAnvilEntity anvil;
    private final long revision;
    private final ItemStack blueprint;
    private final long openedAt = System.nanoTime();
    private boolean resolved;

    ForgingStrikeMenu(int id, Inventory inventory, FriendlyByteBuf data) {
        this(id, data.readVarInt(), data.readVarInt(), data.readVarInt(), data.readVarInt(), scoreLabel(data.readVarInt(), data.readVarInt(), data.readBoolean()), null, ItemStack.EMPTY);
    }

    ForgingStrikeMenu(int id, int duration, int target, int hit, int total, Component score,
                      ForgingAnvilEntity anvil, ItemStack blueprint) {
        super(BlueprintTable.STRIKE_MENU.get(), id);
        this.duration = duration;
        this.target = target;
        this.hit = hit;
        this.total = total;
        this.score = score;
        this.anvil = anvil;
        this.blueprint = blueprint.copy();
        revision = anvil == null ? 0 : anvil.forgingRevision();
    }

    @Override
    public boolean clickMenuButton(Player player, int elapsed) {
        if (!(player instanceof ServerPlayer server) || resolved || elapsed < 0
                || !stillValid(player)) return false;
        long serverElapsed = (System.nanoTime() - openedAt) / 1_000_000;
        if (elapsed > serverElapsed + 100) return false;

        resolved = true;
        var strike = ForgingQuality.judge(elapsed, duration, target);
        ForgingAnvilBlock.finishStrike(server, anvil, blueprint, strike);
        server.closeContainer();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        if (anvil == null) return true;
        var pos = anvil.getBlockPos();
        return !anvil.isRemoved() && player.level() == anvil.getLevel()
                && player.distanceToSqr(pos.getCenter()) <= 64
                && anvil.forgingRevision() == revision
                && (player.getMainHandItem().is(BlueprintTable.HAMMER.get())
                || player.getOffhandItem().is(BlueprintTable.HAMMER.get()))
                && ForgingAnvilBlock.isAssembled(player.level(), pos);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }
}

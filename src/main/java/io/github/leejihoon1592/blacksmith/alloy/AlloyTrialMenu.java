package io.github.leejihoon1592.blacksmith.alloy;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.item.MetalIngotItem;
import io.github.leejihoon1592.blacksmith.research.thermal.ResearchData;
import io.github.leejihoon1592.blacksmith.smelting.AlloyCasting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.function.IntSupplier;
import java.util.function.Predicate;

final class AlloyTrialMenu extends AbstractContainerMenu {
    static final int SLOTS = 9;
    static final int STIR = 0;
    static final int CHANGE_TARGET = 1;
    static final int CAST = 2;
    static final int RESET = 3;
    private static final int TEST_TEMPERATURE = 2500;
    private final SimpleContainer inputs;
    private final DataSlot[] progress = new DataSlot[SLOTS];
    private final DataSlot target = addDataSlot(DataSlot.standalone());
    private final DataSlot status = addDataSlot(DataSlot.standalone());
    private final DataSlot bonus = addDataSlot(DataSlot.standalone());
    private final DataSlot colorHigh = addDataSlot(DataSlot.standalone());
    private final DataSlot colorLow = addDataSlot(DataSlot.standalone());
    private final DataSlot cast = addDataSlot(DataSlot.standalone());
    private final DataSlot remaining = addDataSlot(DataSlot.standalone());
    private final AlloyFurnaceEntity furnace;
    private final Player player;
    private final Predicate<Player> access;
    private final IntSupplier heat;
    private final DataSlot temperature = addDataSlot(DataSlot.standalone());
    private AlloyBatch batch;
    private long lastTick;

    AlloyTrialMenu(int id, Inventory inventory) {
        this(id, inventory, null);
    }

    AlloyTrialMenu(int id, Inventory inventory, AlloyBatch batch) {
        this(id, inventory, batch, null, viewer -> true, () -> TEST_TEMPERATURE);
    }

    AlloyTrialMenu(int id, Inventory inventory, AlloyFurnaceEntity furnace, Predicate<Player> access) {
        this(id, inventory, null, furnace, access, furnace::temperature);
    }

    private AlloyTrialMenu(int id, Inventory inventory, AlloyBatch batch, AlloyFurnaceEntity furnace,
                           Predicate<Player> access, IntSupplier heat) {
        super(AlloyTrial.MENU.get(), id);
        this.access = access;
        this.furnace = furnace;
        inputs = furnace == null ? new SimpleContainer(SLOTS) : furnace.inputs;
        this.heat = heat;
        this.batch = batch;
        player = inventory.player;
        lastTick = inventory.player.level().getGameTime();
        target.set(batch() == null ? 2 : batch().metalCount());
        for (int i = 0; i < SLOTS; i++) {
            progress[i] = addDataSlot(DataSlot.standalone());
            addSlot(new Slot(inputs, i, 12 + i % 3 * 26, 28 + i / 3 * 24) {
                @Override public boolean mayPlace(ItemStack stack) {
                    String metal = metalId(stack);
                    if (hasItem() || metal == null) return false;
                    if (batch() != null && ResearchData.material(metal) == null) return false;
                    AlloyBatch current = batch();
                    return getContainerSlot() < (current == null ? target.get() : current.metalCount())
                            && (current == null ? status() : current.status()) == AlloyBatch.Status.ACTIVE
                            && !hasMetal(metal);
                }
                @Override public boolean mayPickup(Player player) { return false; }
                @Override public int getMaxStackSize() { return 1; }

                @Override public void set(ItemStack stack) {
                    if (batch() != null && !stack.isEmpty()) {
                        String metal = metalId(stack);
                        var material = metal == null ? null : ResearchData.material(metal);
                        if (material == null || !batch().addIngot(
                                metal, material.point(), Math.max(1, (int) Math.round(material.seconds() * 20)))) return;
                    }
                    super.set(stack);
                }
            });
        }
        for (int i = 0; i < 27; i++) addSlot(new Slot(inventory, i + 9, 8 + i % 9 * 18, 136 + i / 9 * 18));
        for (int i = 0; i < 9; i++) addSlot(new Slot(inventory, i, 8 + i * 18, 194));
    }

    private AlloyBatch batch() { return furnace == null ? batch : furnace.batch; }

    private boolean hasMetal(String metal) {
        for (int i = 0; i < SLOTS; i++) {
            if (metal.equals(metalId(inputs.getItem(i)))) return true;
        }
        return false;
    }

    static String metalId(ItemStack stack) {
        if (!(stack.getItem() instanceof MetalIngotItem)) return null;
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        String path = id.getPath();
        if (!id.getNamespace().equals(BlacksmithMod.MODID) || !path.endsWith("_ingot")) return null;
        return path.substring(0, path.length() - "_ingot".length());
    }

    @Override
    public void broadcastChanges() {
        AlloyBatch batch = batch();
        if (batch != null) {
            target.set(batch.metalCount());
            temperature.set(heat.getAsInt());
            long now = player.level().getGameTime();
            if (furnace == null && now != lastTick) {
                batch.tick(temperature.get());
                lastTick = now;
            }
            var readings = batch.progress();
            for (int i = 0; i < SLOTS; i++) {
                String metal = metalId(inputs.getItem(i));
                int percent = 0;
                for (var reading : readings) {
                    if (reading.metal().equals(metal)) {
                        percent = (int) (100L * reading.meltedTicks() / reading.requiredTicks());
                        break;
                    }
                }
                progress[i].set(percent);
            }
            status.set(batch.status().ordinal());
            bonus.set(batch.bonusPercent());
            if (furnace != null) remaining.set(furnace.remainingPours());
            if (batch.status() == AlloyBatch.Status.SUCCEEDED && !inputs.isEmpty()) {
                int color = calculateProperties(inputs).color();
                colorHigh.set(color >> 12);
                colorLow.set(color & 0xfff);
            } else if (batch.status() != AlloyBatch.Status.SUCCEEDED) {
                colorHigh.set(0);
                colorLow.set(0);
            }
        }
        super.broadcastChanges();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        AlloyBatch batch = batch();
        if (batch == null || !stillValid(player)) return false;
        if (button == STIR) {
            batch.stir();
        } else if (button == CAST && batch.status() == AlloyBatch.Status.SUCCEEDED && !inputs.isEmpty()) {
            var result = batch.result().orElseThrow();
            CompoundTag data = castingData(result, calculateProperties(inputs));
            if (furnace != null) {
                if (!furnace.pour(data)) {
                    player.displayClientMessage(Component.translatable("alloy.blacksmith.need_installed_mould"), true);
                }
                broadcastChanges();
                return true;
            }
            if (!AlloyCasting.fillMoulds(player, data, result.metals().size())) {
                player.displayClientMessage(Component.translatable("alloy.blacksmith.need_moulds", result.metals().size()), true);
                return true;
            }
            inputs.clearContent();
            cast.set(1);
        } else if (button == RESET && batch.failed()) {
            if (furnace != null) {
                furnace.resetFailedBatch();
            } else {
                inputs.clearContent();
                this.batch = new AlloyBatch();
                cast.set(0);
            }
        } else if (button == CHANGE_TARGET && inputs.isEmpty() && batch.status() == AlloyBatch.Status.ACTIVE) {
            int count = batch.metalCount() == SLOTS ? 2 : batch.metalCount() + 1;
            if (furnace == null) this.batch = new AlloyBatch(count);
            else furnace.batch = new AlloyBatch(count);
        } else {
            return false;
        }
        if (furnace != null) furnace.setChanged();
        broadcastChanges();
        return true;
    }

    static AlloyFormula.Properties calculateProperties(SimpleContainer inputs) {
        var stats = new ArrayList<MetalIngotItem.Stats>(SLOTS);
        for (int i = 0; i < SLOTS; i++) {
            if (inputs.getItem(i).getItem() instanceof MetalIngotItem ingot) stats.add(ingot.baseStats());
        }
        return AlloyFormula.calculate(stats);
    }

    static CompoundTag castingData(AlloyBatch.Result result, AlloyFormula.Properties resultProperties) {
        CompoundTag data = new CompoundTag();
        ListTag metals = new ListTag();
        for (String metal : result.metals()) metals.add(StringTag.valueOf(metal));
        data.put("Metals", metals);
        data.putInt("BonusPercent", result.bonusPercent());
        var stats = resultProperties.finalStats();
        data.putDouble("Durability", stats.durability());
        data.putDouble("Polish", stats.polish());
        data.putDouble("Hardness", stats.hardness());
        data.putDouble("Elasticity", stats.elasticity());
        data.putDouble("Conductivity", stats.conductivity());
        data.putInt("Weight", resultProperties.weight());
        data.putInt("Difficulty", resultProperties.difficulty());
        data.putInt("MeltingPoint", resultProperties.meltingPoint());
        data.putInt("ForgingMinimum", resultProperties.forgingMinimum());
        data.putInt("ForgingMaximum", resultProperties.forgingMaximum());
        data.putInt("Color", resultProperties.color());
        return data;
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        if (batch != null) inputs.clearContent();
    }

    @Override public boolean stillValid(Player player) { return player.isAlive() && access.test(player); }

    @Override
    public void clicked(int slotId, int button, ClickType clickType, Player player) {
        if (slotId >= 0 && slotId < SLOTS && clickType == ClickType.CLONE) return;
        super.clicked(slotId, button, clickType, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (index < SLOTS || !slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (!moveItemStackTo(stack, 0, SLOTS, false)) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return original;
    }

    int remainingPours() { return remaining.get(); }

    int temperature() { return temperature.get(); }

    int target() { return target.get(); }
    int bonusPercent() { return bonus.get(); }
    int alloyColor() { return colorHigh.get() << 12 | colorLow.get(); }
    boolean canReset() {
        return status() == AlloyBatch.Status.EARLY_STIR || status() == AlloyBatch.Status.TIMED_OUT;
    }

    boolean canCast() { return status() == AlloyBatch.Status.SUCCEEDED && cast.get() == 0; }
    boolean canChangeTarget() { return inputs.isEmpty() && status() == AlloyBatch.Status.ACTIVE; }
    int progress(int slot) { return progress[slot].get(); }
    AlloyBatch.Status status() { return AlloyBatch.Status.values()[status.get()]; }
}

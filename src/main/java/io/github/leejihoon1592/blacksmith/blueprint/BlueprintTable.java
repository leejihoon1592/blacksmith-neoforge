package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.WorkstationMenus;
import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.item.ForgedBladeItem;
import io.github.leejihoon1592.blacksmith.item.ForgingTongsItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class BlueprintTable {
    static final DeferredHolder<Block, Block> BOARD = BlacksmithMod.BLOCKS.register(
            "blueprint_board", () -> new BlueprintBoardBlock(BlockBehaviour.Properties.of().strength(1.0F).noOcclusion()));
    public static final DeferredHolder<Item, Item> BOARD_ITEM = BlacksmithMod.ITEMS.register(
            "blueprint_board", () -> new BlockItem(BOARD.get(), new Item.Properties()));
    static final DeferredHolder<Block, Block> BLOCK = BlacksmithMod.BLOCKS.register(
            "blueprint_table", () -> new TableBlock(BlockBehaviour.Properties.of().strength(2.5F)));
    public static final DeferredHolder<Item, Item> ITEM = BlacksmithMod.ITEMS.register(
            "blueprint_table", () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    public static final DeferredHolder<Item, Item> PEN = BlacksmithMod.ITEMS.register(
            "blueprint_pen", () -> new Item(new Item.Properties().stacksTo(1)));
    static final DeferredHolder<Block, Block> FORGING_ANVIL = BlacksmithMod.BLOCKS.register(
            "forging_anvil", () -> new ForgingAnvilBlock(BlockBehaviour.Properties.of().strength(5.0F).noOcclusion()));
    public static final DeferredHolder<Item, Item> ANVIL_ITEM = BlacksmithMod.ITEMS.register(
            "forging_anvil", () -> new AnvilHalfItem("forging_anvil", new Item.Properties()));
    public static final DeferredHolder<Item, Item> ANVIL_RIGHT_ITEM = BlacksmithMod.ITEMS.register(
            "forging_anvil_right", () -> new AnvilHalfItem("forging_anvil_right", new Item.Properties()
                    .component(DataComponents.BLOCK_STATE,
                            BlockItemStateProperties.EMPTY.with(ForgingAnvilBlock.END, true))));
    static final DeferredHolder<Item, Item> BLUEPRINT = BlacksmithMod.ITEMS.register(
            "part_blueprint", () -> new PartBlueprintItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> TONGS = BlacksmithMod.ITEMS.register(
            "blacksmith_tongs", () -> new ForgingTongsItem(new Item.Properties().stacksTo(1)));
    static final DeferredHolder<Item, Item> FORGED_BLADE = BlacksmithMod.ITEMS.register(
            "forged_dagger_blade", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> CLASSIC_DAGGER = BlacksmithMod.ITEMS.register(
            "classic_dagger", BlueprintTable::forgedWeapon);
    static final DeferredHolder<Item, Item> DAGGER_GUARD = BlacksmithMod.ITEMS.register(
            "dagger_guard", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> DAGGER_GRIP = BlacksmithMod.ITEMS.register(
            "dagger_grip", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> DAGGER_POMMEL = BlacksmithMod.ITEMS.register(
            "dagger_pommel", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> SHORT_SWORD_BLADE = BlacksmithMod.ITEMS.register(
            "short_sword_blade", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> SHORT_SWORD_GUARD = BlacksmithMod.ITEMS.register(
            "short_sword_guard", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> SHORT_SWORD_GRIP = BlacksmithMod.ITEMS.register(
            "short_sword_grip", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> SHORT_SWORD_POMMEL = BlacksmithMod.ITEMS.register(
            "short_sword_pommel", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> SHORT_SWORD = BlacksmithMod.ITEMS.register(
            "short_sword", BlueprintTable::forgedWeapon);

    static final DeferredHolder<Item, Item> LONG_SWORD_BLADE = BlacksmithMod.ITEMS.register(
            "long_sword_blade", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> LONG_SWORD_GUARD = BlacksmithMod.ITEMS.register(
            "long_sword_guard", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> LONG_SWORD_GRIP = BlacksmithMod.ITEMS.register(
            "long_sword_grip", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> LONG_SWORD_POMMEL = BlacksmithMod.ITEMS.register(
            "long_sword_pommel", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> LONG_SWORD = BlacksmithMod.ITEMS.register(
            "long_sword", BlueprintTable::forgedWeapon);
    static final DeferredHolder<Item, Item> GREAT_SWORD_BLADE = BlacksmithMod.ITEMS.register(
            "great_sword_blade", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> GREAT_SWORD_GUARD = BlacksmithMod.ITEMS.register(
            "great_sword_guard", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> GREAT_SWORD_GRIP = BlacksmithMod.ITEMS.register(
            "great_sword_grip", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> GREAT_SWORD_POMMEL = BlacksmithMod.ITEMS.register(
            "great_sword_pommel", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> GREAT_SWORD = BlacksmithMod.ITEMS.register(
            "great_sword", BlueprintTable::forgedWeapon);
    static final DeferredHolder<Item, Item> ULTRA_GREAT_SWORD_BLADE = BlacksmithMod.ITEMS.register(
            "ultra_great_sword_blade", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> ULTRA_GREAT_SWORD_GUARD = BlacksmithMod.ITEMS.register(
            "ultra_great_sword_guard", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> ULTRA_GREAT_SWORD_GRIP = BlacksmithMod.ITEMS.register(
            "ultra_great_sword_grip", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> ULTRA_GREAT_SWORD_POMMEL = BlacksmithMod.ITEMS.register(
            "ultra_great_sword_pommel", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> ULTRA_GREAT_SWORD = BlacksmithMod.ITEMS.register(
            "ultra_great_sword", BlueprintTable::forgedWeapon);

    static final DeferredHolder<Item, Item> AXE_HEAD = BlacksmithMod.ITEMS.register(
            "axe_head", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> TWO_HANDED_AXE = BlacksmithMod.ITEMS.register(
            "two_handed_axe", BlueprintTable::forgedWeapon);
    static final DeferredHolder<Item, Item> ONE_HANDED_AXE = BlacksmithMod.ITEMS.register(
            "one_handed_axe", BlueprintTable::forgedWeapon);
    static final DeferredHolder<Item, Item> TWO_HANDED_MACE_HEAD = BlacksmithMod.ITEMS.register(
            "two_handed_mace_head", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> TWO_HANDED_MACE = BlacksmithMod.ITEMS.register(
            "two_handed_mace", BlueprintTable::forgedWeapon);
    static final DeferredHolder<Item, Item> MACE_HEAD = BlacksmithMod.ITEMS.register(
            "mace_head", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> MACE = BlacksmithMod.ITEMS.register(
            "mace", BlueprintTable::forgedWeapon);
    static final DeferredHolder<Item, Item> SHORT_SPEAR_BLADE = BlacksmithMod.ITEMS.register(
            "short_spear_blade", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> SHORT_SPEAR_GRIP = BlacksmithMod.ITEMS.register(
            "short_spear_grip", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> SHORT_SPEAR_POMMEL = BlacksmithMod.ITEMS.register(
            "short_spear_pommel", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> SHORT_SPEAR = BlacksmithMod.ITEMS.register(
            "short_spear", BlueprintTable::forgedWeapon);
    static final DeferredHolder<Item, Item> LONG_SPEAR_BLADE = BlacksmithMod.ITEMS.register(
            "long_spear_blade", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> LONG_SPEAR_GRIP = BlacksmithMod.ITEMS.register(
            "long_spear_grip", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> LONG_SPEAR_POMMEL = BlacksmithMod.ITEMS.register(
            "long_spear_pommel", () -> new ForgedBladeItem(new Item.Properties()));
    static final DeferredHolder<Item, Item> LONG_SPEAR = BlacksmithMod.ITEMS.register(
            "long_spear", BlueprintTable::forgedWeapon);

    private static Item forgedWeapon() {
        return new net.minecraft.world.item.SwordItem(net.minecraft.world.item.Tiers.IRON,
                new Item.Properties().attributes(net.minecraft.world.item.SwordItem.createAttributes(
                        net.minecraft.world.item.Tiers.IRON, 2, -2.0F))) {
            @Override
            public void inventoryTick(ItemStack stack, net.minecraft.world.level.Level level,
                                      net.minecraft.world.entity.Entity entity, int slot, boolean selected) {
                super.inventoryTick(stack, level, entity, slot, selected);
                if (!level.isClientSide) DaggerStats.updateLegacyStats(stack);
            }

            @Override
            public net.minecraft.network.chat.Component getName(ItemStack stack) {
                var parts = stack.getOrDefault(DataComponents.CONTAINER,
                        net.minecraft.world.item.component.ItemContainerContents.EMPTY);
                var style = DaggerStyle.of(parts.copyOne());
                return ForgingQuality.gradedName(stack,
                        style == DaggerStyle.CLASSIC || DaggerStyle.isSpear(style.category()) || stack.is(TWO_HANDED_AXE.get()) ? super.getName(stack) : style.name(""));
            }
        };
    }

    static final DeferredHolder<Block, Block> ASSEMBLY_TABLE = BlacksmithMod.BLOCKS.register(
            "assembly_table", () -> new AssemblyTableBlock(BlockBehaviour.Properties.of().strength(2.5F)));
    static final DeferredHolder<Item, Item> ASSEMBLY_TABLE_ITEM = BlacksmithMod.ITEMS.register(
            "assembly_table", () -> new BlockItem(ASSEMBLY_TABLE.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> FORGING_BILLET = BlacksmithMod.ITEMS.register(
            "forging_billet", () -> new ForgedBladeItem(new Item.Properties().stacksTo(1)));

    static final DeferredHolder<Item, Item> HAMMER = BlacksmithMod.ITEMS.register(
            "blacksmith_hammer", () -> new Item(new Item.Properties().stacksTo(1)));
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, BlacksmithMod.MODID);
    static final DeferredHolder<MenuType<?>, MenuType<AssemblyMenu>> ASSEMBLY_MENU =
            MENUS.register("assembly_table", () -> new MenuType<>(AssemblyMenu::new, FeatureFlags.DEFAULT_FLAGS));
    static final DeferredHolder<MenuType<?>, MenuType<BlueprintMenu>> MENU =
            MENUS.register("blueprint_table", () -> new MenuType<>(BlueprintMenu::new, FeatureFlags.DEFAULT_FLAGS));

    static final DeferredHolder<MenuType<?>, MenuType<ForgingStrikeMenu>> STRIKE_MENU =
            MENUS.register("forging_strike", () -> IMenuTypeExtension.create(ForgingStrikeMenu::new));

    static final DeferredHolder<MenuType<?>, MenuType<ForgingMenu>> FORGING_MENU =
            MENUS.register("forging_anvil", () -> new MenuType<>(ForgingMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BlacksmithMod.MODID);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ForgingAnvilEntity>> ANVIL_ENTITY =
            ENTITIES.register("forging_anvil", () ->
                    BlockEntityType.Builder.of(ForgingAnvilEntity::new, FORGING_ANVIL.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BlueprintBoardEntity>> BOARD_ENTITY =
            ENTITIES.register("blueprint_board", () ->
                    BlockEntityType.Builder.of(BlueprintBoardEntity::new, BOARD.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BlueprintTableEntity>> TABLE_ENTITY =
            ENTITIES.register("blueprint_table", () ->
                    BlockEntityType.Builder.of(BlueprintTableEntity::new, BLOCK.get()).build(null));
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, BlacksmithMod.MODID);
    static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AnvilAssemblyRecipe>> ANVIL_RECIPE =
            RECIPES.register("anvil_assembly", () -> new SimpleCraftingRecipeSerializer<>(AnvilAssemblyRecipe::new));
    static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<ForgingToolRecipe>> FORGING_TOOL_RECIPE =
            RECIPES.register("forging_tool", () -> new SimpleCraftingRecipeSerializer<>(ForgingToolRecipe::new));

    private BlueprintTable() {}

    public static void register(IEventBus bus) {
        MENUS.register(bus);
        ENTITIES.register(bus);
        RECIPES.register(bus);
        bus.addListener(BlueprintNetwork::register);
    }

    private static final class AnvilHalfItem extends BlockItem {
        private final String descriptionId;

        private AnvilHalfItem(String id, Properties properties) {
            super(FORGING_ANVIL.get(), properties);
            descriptionId = "item.blacksmith." + id;
        }

        @Override public String getDescriptionId() { return descriptionId; }
    }

    private static final class TableBlock extends Block implements EntityBlock {
        private TableBlock(Properties properties) { super(properties); }

        @Override
        public BlueprintTableEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new BlueprintTableEntity(pos, state);
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState nextState, boolean moving) {
            if (!state.is(nextState.getBlock())) WorkstationMenus.closeInvalid(level);
            if (!level.isClientSide && !state.is(nextState.getBlock())
                    && level.getBlockEntity(pos) instanceof BlueprintTableEntity table) {
                Containers.dropContents(level, pos, table.materials);
            }
            super.onRemove(state, level, pos, nextState, moving);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof BlueprintTableEntity table) {
                player.openMenu(new SimpleMenuProvider(
                        (id, inventory, viewer) -> new BlueprintMenu(id, inventory,
                                ContainerLevelAccess.create(level, pos), table.materials),
                        getName()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    private static final class AssemblyTableBlock extends Block {
        private AssemblyTableBlock(Properties properties) { super(properties); }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moved) {
            if (!state.is(next.getBlock())) WorkstationMenus.closeInvalid(level);
            super.onRemove(state, level, pos, next, moved);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                player.openMenu(new SimpleMenuProvider(
                        (id, inventory, viewer) -> new AssemblyMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
                        getName()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}

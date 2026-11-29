package io.github.leejihoon1592.blacksmith.blueprint;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;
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
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, BlacksmithMod.MODID);
    static final DeferredHolder<MenuType<?>, MenuType<BlueprintMenu>> MENU =
            MENUS.register("blueprint_table", () -> new MenuType<>(BlueprintMenu::new, FeatureFlags.DEFAULT_FLAGS));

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
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, BlacksmithMod.MODID);
    static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AnvilAssemblyRecipe>> ANVIL_RECIPE =
            RECIPES.register("anvil_assembly", () -> new SimpleCraftingRecipeSerializer<>(AnvilAssemblyRecipe::new));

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

    private static final class TableBlock extends Block {
        private TableBlock(Properties properties) { super(properties); }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                   Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                player.openMenu(new SimpleMenuProvider(
                        (id, inventory, viewer) -> new BlueprintMenu(id, inventory, ContainerLevelAccess.create(level, pos)),
                        getName()));
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }
}

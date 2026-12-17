package io.github.leejihoon1592.blacksmith.alloy;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import io.github.leejihoon1592.blacksmith.building.WoodBuildingBlocks;
import io.github.leejihoon1592.blacksmith.material.MetalIngots;
import io.github.leejihoon1592.blacksmith.smelting.SmeltingBlocks;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = BlacksmithMod.MODID)
public final class AlloyTrial {
    public static void onStructureBlockChanged(Level level, BlockPos pos, BlockState before, BlockState after) {
        if (!isStructurePart(before) && !isStructurePart(after)) return;

        var candidate = new BlockPos.MutableBlockPos();
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                for (int dy = -1; dy <= 1; dy++) {
                    candidate.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
                    if (level.hasChunkAt(candidate) && level.getBlockState(candidate).is(FURNACE.get())
                            && level.getBlockEntity(candidate) instanceof AlloyFurnaceEntity furnace) {
                        furnace.structurePartChanged(pos);
                    }
                }
            }
        }
    }

    private static boolean isStructurePart(BlockState state) {
        return state.is(Blocks.BRICKS) || state.is(CRUCIBLE.get())
                || SmeltingBlocks.matchesPart(state, SmeltingBlocks.BELLOWS_INLET.get()) || SmeltingBlocks.matchesPart(state, SmeltingBlocks.REFRACTORY_FIREBOX.get());
    }

    public static final DeferredHolder<Item, Item> ALLOY_INGOT = BlacksmithMod.ITEMS.register(
            "alloy_ingot", () -> new Item(new Item.Properties()));
    public static final DeferredHolder<Item, Item> ALLOY_BLOCK = BlacksmithMod.ITEMS.register(
            "alloy_block", () -> new Item(new Item.Properties()));
    static final DeferredHolder<Block, Block> FURNACE = BlacksmithMod.BLOCKS.register(
            "alloy_furnace", () -> new AlloyFurnaceBlock(BlockBehaviour.Properties.of().strength(2.0F)));
    static final DeferredHolder<Block, Block> CRUCIBLE = BlacksmithMod.BLOCKS.register(
            "alloy_crucible", () -> new CrucibleBlock(BlockBehaviour.Properties.of().strength(2.0F).noOcclusion()));
    private static final DeferredHolder<Item, Item> FURNACE_ITEM = BlacksmithMod.ITEMS.register(
            "alloy_furnace", () -> new BlockItem(FURNACE.get(), new Item.Properties()));
    static final DeferredHolder<Item, Item> CRUCIBLE_ITEM = item("alloy_crucible");
    static final DeferredHolder<Item, Item> UPPER_LEFT = item("crucible_upper_left");
    static final DeferredHolder<Item, Item> UPPER_RIGHT = item("crucible_upper_right");
    static final DeferredHolder<Item, Item> LOWER_LEFT = item("crucible_lower_left");
    static final DeferredHolder<Item, Item> LOWER_RIGHT = item("crucible_lower_right");
    static final DeferredHolder<Item, Item> STRAIGHT_WALL = item("crucible_straight_wall");
    private static final DeferredHolder<Item, Item> BASE = item("crucible_base");
    private static final DeferredHolder<Item, Item> UNFIRED = item("unfired_crucible");
    private static final DeferredRegister<RecipeSerializer<?>> RECIPES =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, BlacksmithMod.MODID);
    static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CruciblePartRecipe>> CRUCIBLE_PART_RECIPE =
            RECIPES.register("crucible_wall", () -> new SimpleCraftingRecipeSerializer<>(CruciblePartRecipe::new));

    static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<AlloyBlockRecipe>> ALLOY_BLOCK_RECIPE =
            RECIPES.register("alloy_block", () -> new SimpleCraftingRecipeSerializer<>(AlloyBlockRecipe::new));

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BlacksmithMod.MODID);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<AlloyFurnaceEntity>> FURNACE_ENTITY =
            ENTITIES.register("alloy_furnace", () ->
                    BlockEntityType.Builder.of(AlloyFurnaceEntity::new, FURNACE.get()).build(null));
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, BlacksmithMod.MODID);
    static final DeferredHolder<MenuType<?>, MenuType<AlloyTrialMenu>> MENU =
            MENUS.register("alloy_trial", () -> new MenuType<>(AlloyTrialMenu::new, FeatureFlags.DEFAULT_FLAGS));

    private AlloyTrial() {}

    public static void register(IEventBus bus) {
        MENUS.register(bus);
        ENTITIES.register(bus);
        RECIPES.register(bus);
        BlacksmithMod.CREATIVE_MODE_TABS.register("alloying", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.blacksmith.alloying"))
                .icon(() -> new ItemStack(FURNACE_ITEM.get()))
                .displayItems((parameters, output) ->
                        BlacksmithMod.ITEMS.getEntries().stream()
                                .filter(item -> !item.equals(BlacksmithMod.EXAMPLE_BLOCK_ITEM)
                                        && !item.equals(BlacksmithMod.EXAMPLE_ITEM))
                                .filter(item -> !MetalIngots.isInMaterialsTab(item))
                                .filter(item -> !WoodBuildingBlocks.isInBuildingTab(item))
                                .forEach(item -> output.accept(item.get())))
                .build());
    }

    private static DeferredHolder<Item, Item> item(String id) {
        return BlacksmithMod.ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    @SubscribeEvent
    public static void registerCommand(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("blacksmith")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("alloy_test").executes(context -> {
                    var player = context.getSource().getPlayerOrException();
                    player.openMenu(new SimpleMenuProvider(
                            (id, inventory, viewer) -> new AlloyTrialMenu(id, inventory, new AlloyBatch()),
                            Component.translatable("alloy.blacksmith.title")));
                    return 1;
                })));
    }
}

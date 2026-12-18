package io.github.leejihoon1592.blacksmith.smelting;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class SmeltingBlocks {
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, BlacksmithMod.MODID);
    static final DeferredHolder<MenuType<?>, MenuType<SmeltingScreenMenu>> FURNACE_MENU =
            MENUS.register("smelting_furnace",
                    () -> new MenuType<>(SmeltingScreenMenu::new, FeatureFlags.DEFAULT_FLAGS));

    static final DeferredHolder<MenuType<?>, MenuType<FireboxMenu>> FIREBOX_MENU =
            MENUS.register("firebox", () -> new MenuType<>(FireboxMenu::new, FeatureFlags.DEFAULT_FLAGS));

    static final DeferredHolder<MenuType<?>, MenuType<ForgeHearthMenu>> FORGE_HEARTH_MENU =
            MENUS.register("forge_hearth", () -> new MenuType<>(ForgeHearthMenu::new, FeatureFlags.DEFAULT_FLAGS));

    static final DeferredHolder<Block, Block> FORGE_HEARTH = BlacksmithMod.BLOCKS.register(
            "forge_hearth", () -> new ForgeHearthBlock(properties().noOcclusion().lightLevel(
                    state -> state.getValue(ForgeHearthBlock.LIT) ? 11 : 0)));
    static final DeferredHolder<Block, Block> CARBON_FORGE_HEARTH = BlacksmithMod.BLOCKS.register(
            "carbon_forge_hearth", () -> new ForgeHearthBlock(properties().noOcclusion().lightLevel(
                    state -> state.getValue(ForgeHearthBlock.LIT) ? 11 : 0)));

    static final DeferredHolder<Block, Block> BRICK_FURNACE =
            BlacksmithMod.BLOCKS.register("refractory_smelting_furnace", () -> new SmeltingFurnaceBlock(properties()));
    static final DeferredHolder<Block, Block> NETHER_BRICK_FURNACE =
            BlacksmithMod.BLOCKS.register("nether_refractory_smelting_furnace", () -> new SmeltingFurnaceBlock(properties()));
    static final DeferredHolder<Block, Block> CARBON_BRICK_FURNACE =
            BlacksmithMod.BLOCKS.register("carbon_refractory_smelting_furnace", () -> new SmeltingFurnaceBlock(properties()));
    static final DeferredHolder<Block, Block> BRICK_SPOUT =
            BlacksmithMod.BLOCKS.register("refractory_spout", () -> new BrickSpoutBlock(properties()));
    static final DeferredHolder<Block, Block> NETHER_BRICK_SPOUT =
            BlacksmithMod.BLOCKS.register("nether_refractory_spout", () -> new BrickSpoutBlock(properties()));
    static final DeferredHolder<Block, Block> CARBON_BRICK_SPOUT =
            BlacksmithMod.BLOCKS.register("carbon_refractory_spout", () -> new BrickSpoutBlock(properties()));
    static final DeferredHolder<Block, Block> FAUCET =
            BlacksmithMod.BLOCKS.register("refractory_faucet", () -> new FaucetBlock(properties().noOcclusion()));
    static final DeferredHolder<Block, Block> PLACED_CAST = BlacksmithMod.BLOCKS.register("placed_cast", () -> new PlacedMouldBlock(properties().noOcclusion()));
    public static final DeferredHolder<Block, Block> REFRACTORY_FIREBOX =
            BlacksmithMod.BLOCKS.register("refractory_firebox", () -> new FireboxBlock(properties().lightLevel(
                    state -> state.getValue(FireboxBlock.LIT) ? 13 : 0)));
    static final DeferredHolder<Block, Block> NETHER_REFRACTORY_FIREBOX =
            BlacksmithMod.BLOCKS.register("nether_refractory_firebox", () -> new FireboxBlock(properties().lightLevel(
                    state -> state.getValue(FireboxBlock.LIT) ? 13 : 0)));
    static final DeferredHolder<Block, Block> CARBON_REFRACTORY_FIREBOX =
            BlacksmithMod.BLOCKS.register("carbon_refractory_firebox", () -> new FireboxBlock(properties().lightLevel(
                    state -> state.getValue(FireboxBlock.LIT) ? 13 : 0)));
    public static final DeferredHolder<Block, Block> BELLOWS_INLET = inlet("bellows_inlet");
    static final DeferredHolder<Block, Block> NETHER_BELLOWS_INLET = inlet("nether_bellows_inlet");
    static final DeferredHolder<Block, Block> CARBON_BELLOWS_INLET = inlet("carbon_bellows_inlet");
    static final DeferredHolder<Block, Block> BELLOWS = BlacksmithMod.BLOCKS.register("bellows", () -> new BellowsBlock(properties().noOcclusion().pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK)));

    static final DeferredHolder<Item, Item> SOLIDIFIED_METAL =
            BlacksmithMod.ITEMS.register("solidified_metal", () -> new SolidifiedMetalItem(new Item.Properties()));

    static final DeferredHolder<Item, Item> INGOT_CAST =
            BlacksmithMod.ITEMS.register("ingot_cast", () -> new CastMouldItem(new Item.Properties(), 1));
    static final DeferredHolder<Item, Item> BLOCK_CAST =
            BlacksmithMod.ITEMS.register("block_cast", () -> new CastMouldItem(new Item.Properties(), 2));

    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BlacksmithMod.MODID);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ForgeHearthEntity>> FORGE_HEARTH_ENTITY =
            ENTITIES.register("forge_hearth", () -> BlockEntityType.Builder.of(
                    ForgeHearthEntity::new, FORGE_HEARTH.get(), CARBON_FORGE_HEARTH.get()).build(null));

    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<FireboxEntity>> FIREBOX_ENTITY =
            ENTITIES.register("firebox", () -> BlockEntityType.Builder.of(FireboxEntity::new,
                    REFRACTORY_FIREBOX.get(), NETHER_REFRACTORY_FIREBOX.get(), CARBON_REFRACTORY_FIREBOX.get()).build(null));
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmeltingFurnaceEntity>> FURNACE_ENTITY =
            ENTITIES.register("smelting_furnace",
                    () -> BlockEntityType.Builder.of(SmeltingFurnaceEntity::new,
                            BRICK_FURNACE.get(), NETHER_BRICK_FURNACE.get(), CARBON_BRICK_FURNACE.get()).build(null));

    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<PlacedMouldEntity>> PLACED_MOULD_ENTITY =
            ENTITIES.register("placed_cast",
                    () -> BlockEntityType.Builder.of(PlacedMouldEntity::new, PLACED_CAST.get()).build(null));

    static final DeferredHolder<Item, Item> WOODEN_MALLET =
            BlacksmithMod.ITEMS.register("wooden_mallet", () -> new Item(new Item.Properties().stacksTo(1)));
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, BlacksmithMod.MODID);
    static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<UnmouldRecipe>> UNMOULD_RECIPE =
            RECIPE_SERIALIZERS.register("unmould", () -> new SimpleCraftingRecipeSerializer<>(UnmouldRecipe::new));

    static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CrucibleHalfRecipe>> CRUCIBLE_HALF =
            RECIPE_SERIALIZERS.register("crucible_half", CrucibleHalfRecipe.Serializer::new);
    public static final DeferredHolder<Block, Block> SMELTING_CRUCIBLE =
            BlacksmithMod.BLOCKS.register("smelting_crucible", () -> new SmeltingCrucibleBlock(properties().noOcclusion()));

    private SmeltingBlocks() {}

    public static boolean isOutlet(net.minecraft.world.level.block.state.BlockState state, net.minecraft.core.Direction front) {
        return state.getBlock() instanceof BrickSpoutBlock && state.getValue(BrickSpoutBlock.FACING) == front;
    }

    public static boolean matchesPart(net.minecraft.world.level.block.state.BlockState state, Block expected) {
        if (expected == BELLOWS_INLET.get()) return state.getBlock() instanceof BellowsInletBlock;
        return expected == REFRACTORY_FIREBOX.get() ? state.getBlock() instanceof FireboxBlock : state.is(expected);
    }

    public static void register(IEventBus bus) {
        MENUS.register(bus);
        ENTITIES.register(bus);
        RECIPE_SERIALIZERS.register(bus);
        item("refractory_smelting_furnace", BRICK_FURNACE);
        item("nether_refractory_smelting_furnace", NETHER_BRICK_FURNACE);
        item("carbon_refractory_smelting_furnace", CARBON_BRICK_FURNACE);
        item("refractory_spout", BRICK_SPOUT);
        item("nether_refractory_spout", NETHER_BRICK_SPOUT);
        item("carbon_refractory_spout", CARBON_BRICK_SPOUT);
        item("refractory_faucet", FAUCET);
        item("smelting_crucible", SMELTING_CRUCIBLE);
        for (String id : new String[]{"nether_crucible_left", "nether_crucible_right"}) {
            BlacksmithMod.ITEMS.register(id, () -> new Item(new Item.Properties()));
        }
        item("bellows_inlet", BELLOWS_INLET);
        item("nether_bellows_inlet", NETHER_BELLOWS_INLET);
        item("carbon_bellows_inlet", CARBON_BELLOWS_INLET);
        item("bellows", BELLOWS);
        item("refractory_firebox", REFRACTORY_FIREBOX);
        item("nether_refractory_firebox", NETHER_REFRACTORY_FIREBOX);
        item("carbon_refractory_firebox", CARBON_REFRACTORY_FIREBOX);
        item("forge_hearth", FORGE_HEARTH);
        item("carbon_forge_hearth", CARBON_FORGE_HEARTH);
    }

    private static DeferredHolder<Block, Block> inlet(String id) {
        return BlacksmithMod.BLOCKS.register(id, () -> new BellowsInletBlock(properties().noOcclusion()));
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().strength(2.0F);
    }

    private static void item(String id, DeferredHolder<Block, Block> block) {
        BlacksmithMod.ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }
}

package io.github.leejihoon1592.blacksmith;

import io.github.leejihoon1592.blacksmith.guide.GuideNetwork;
import io.github.leejihoon1592.blacksmith.item.GuidebookItem;
import io.github.leejihoon1592.blacksmith.material.MetalIngots;
import io.github.leejihoon1592.blacksmith.research.ResearchRegistry;
import io.github.leejihoon1592.blacksmith.material.MiningToolPredicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

@Mod(BlacksmithMod.MODID)
public class BlacksmithMod
{
    public static final String MODID = "blacksmith";
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, MODID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Keep the original example IDs for saved worlds, outside creative tabs.
    public static final DeferredHolder<Block, Block> EXAMPLE_BLOCK = BLOCKS.register("example_block", () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)));
    public static final DeferredHolder<Item, Item> EXAMPLE_BLOCK_ITEM = ITEMS.register("example_block", () -> new BlockItem(EXAMPLE_BLOCK.get(), new Item.Properties()));

    public static final DeferredHolder<Item, Item> EXAMPLE_ITEM = ITEMS.register("example_item", () -> new Item(new Item.Properties().food(new FoodProperties.Builder()
            .alwaysEdible().nutrition(1).saturationModifier(2f).build())));

    public static final DeferredHolder<Item, Item> GUIDEBOOK = ITEMS.register("guidebook", () -> new GuidebookItem(GuidebookItem.Book.PRIMER));
    public static final DeferredHolder<Item, Item> MATERIAL_JOURNAL = ITEMS.register("material_journal", () -> new GuidebookItem(GuidebookItem.Book.MATERIALS));
    public static final DeferredHolder<Item, Item> WEAPON_LEDGER = ITEMS.register("weapon_ledger", () -> new GuidebookItem(GuidebookItem.Book.WEAPONS));

    public static final DeferredHolder<Item, Item> THRUST_TEST = ITEMS.register("thrust_test", ThrustTestItem::new);

    public BlacksmithMod(IEventBus modEventBus)
    {
        if (net.neoforged.fml.ModList.get().isLoaded("epicfight")) EpicFightCombat.register(modEventBus);
        modEventBus.addListener(GuideNetwork::register);
        MiningToolPredicate.TYPES.register(modEventBus);

        MetalIngots.registerCreativeTab();
        io.github.leejihoon1592.blacksmith.coke.CokeOvenBlocks.register(modEventBus);
        io.github.leejihoon1592.blacksmith.building.BuildingChimneyBlock.register(modEventBus);
        io.github.leejihoon1592.blacksmith.building.WoodBuildingBlocks.register();
        ResearchRegistry.register(modEventBus);
        io.github.leejihoon1592.blacksmith.blueprint.BlueprintTable.register(modEventBus);
        io.github.leejihoon1592.blacksmith.smelting.SmeltingBlocks.register(modEventBus);
        io.github.leejihoon1592.blacksmith.alloy.AlloyTrial.register(modEventBus);

        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
    }
}

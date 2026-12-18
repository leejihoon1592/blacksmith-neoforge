package io.github.leejihoon1592.blacksmith.coke;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredHolder;

public final class CokeOvenBlocks {
    static final DeferredHolder<Block, Block> REFRACTORY_BRICKS = block("refractory_bricks");
    public static final DeferredHolder<Block, Block> NETHER_REFRACTORY_BRICKS = block("nether_refractory_bricks");
    public static final DeferredHolder<Block, Block> CARBON_REFRACTORY_BRICKS = block("carbon_refractory_bricks");
    static final DeferredHolder<Block, Block> COKE_OVEN_CHIMNEY =
            BlacksmithMod.BLOCKS.register("coke_oven_chimney", () -> new CokeOvenChimneyBlock(properties()));
    public static final DeferredHolder<Block, Block> NETHER_REFRACTORY_CHIMNEY =
            BlacksmithMod.BLOCKS.register("nether_refractory_brick_chimney", () -> new CokeOvenChimneyBlock(properties()));
    public static final DeferredHolder<Block, Block> CARBON_REFRACTORY_CHIMNEY =
            BlacksmithMod.BLOCKS.register("carbon_refractory_brick_chimney", () -> new CokeOvenChimneyBlock(properties()));
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BlacksmithMod.MODID);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CokeOvenChimneyEntity>> CHIMNEY_ENTITY =
            ENTITIES.register("coke_oven_chimney", () -> BlockEntityType.Builder.of(
                    CokeOvenChimneyEntity::new, COKE_OVEN_CHIMNEY.get(), NETHER_REFRACTORY_CHIMNEY.get(), CARBON_REFRACTORY_CHIMNEY.get()).build(null));
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, BlacksmithMod.MODID);
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> BLACK_SMOKE =
            PARTICLES.register("coke_oven_black_smoke", () -> new SimpleParticleType(false));
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> GRAY_SMOKE =
            PARTICLES.register("coke_oven_gray_smoke", () -> new SimpleParticleType(false));
    private static final DeferredHolder<Block, Block> REFRACTORY_BRICK_DOOR =
            BlacksmithMod.BLOCKS.register("refractory_brick_door", () -> new CokeOvenDoorBlock(properties().noOcclusion()));
    static final DeferredHolder<Block, Block> NETHER_REFRACTORY_DOOR =
            BlacksmithMod.BLOCKS.register("nether_refractory_brick_door",
                    () -> new CokeOvenDoorBlock(properties().noOcclusion()));
    static final DeferredHolder<Block, Block> CARBON_REFRACTORY_DOOR =
            BlacksmithMod.BLOCKS.register("carbon_refractory_brick_door",
                    () -> new CokeOvenDoorBlock(properties().noOcclusion()));
    static final DeferredHolder<Block, Block> COKE_OVEN_COAL = pile("coke_oven_coal", false);
    static final DeferredHolder<Block, Block> COKE_OVEN_FIREWOOD = pile("coke_oven_firewood", true);
    static final DeferredHolder<Block, Block> COKE_OVEN_COKE =
            BlacksmithMod.BLOCKS.register("coke_oven_coke",
                    () -> new CokeOvenPileBlock(cokeProperties(), false));
    private static final DeferredHolder<Block, Block> COKE_BLOCK =
            BlacksmithMod.BLOCKS.register("coke_block", () -> new Block(cokeProperties()));

    static final DeferredHolder<Block, Block> RAW_CRUCIBLE = crucible("smelting_crucible_dough", false, true);
    static final DeferredHolder<Block, Block> RAW_NETHER = crucible("nether_crucible_dough", true, true);
    public static final DeferredHolder<Block, Block> NETHER_CRUCIBLE = crucible("nether_smelting_crucible", true, false);

    static final DeferredHolder<Block, Block> RAW_ALLOY = alloyCrucible("alloy_furnace_crucible_dough", true);
    public static final DeferredHolder<Block, Block> ALLOY_CRUCIBLE = alloyCrucible("alloy_furnace_crucible", false);

    private static DeferredHolder<Block, Block> alloyCrucible(String id, boolean raw) {
        return BlacksmithMod.BLOCKS.register(id, () -> new OvenCrucibleBlock.Alloy(properties().noOcclusion()
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), raw));
    }

    private static DeferredHolder<Block, Block> crucible(String id, boolean large, boolean raw) {
        return BlacksmithMod.BLOCKS.register(id, () -> new OvenCrucibleBlock(properties().noOcclusion()
                .pushReaction(net.minecraft.world.level.material.PushReaction.BLOCK), large, raw));
    }

    private CokeOvenBlocks() {}

    public static Block refractoryChimney() {
        return COKE_OVEN_CHIMNEY.get();
    }

    public static Block refractoryBricks() {
        return REFRACTORY_BRICKS.get();
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        item("refractory_brick_dough");
        item("refractory_brick");
        item("nether_refractory_brick_dough");
        item("carbon_refractory_brick_dough");
        item("nether_refractory_brick");
        item("carbon_refractory_brick");
        item("coke");
        for (String part : new String[]{"wall", "left", "right", "base"}) item("alloy_furnace_crucible_" + part);
        blockItem("alloy_furnace_crucible_dough", RAW_ALLOY);
        blockItem("alloy_furnace_crucible", ALLOY_CRUCIBLE);
        blockItem("smelting_crucible_dough", RAW_CRUCIBLE);
        blockItem("nether_crucible_dough", RAW_NETHER);
        blockItem("nether_smelting_crucible", NETHER_CRUCIBLE);
        blockItem("refractory_bricks", REFRACTORY_BRICKS);
        blockItem("nether_refractory_bricks", NETHER_REFRACTORY_BRICKS);
        blockItem("carbon_refractory_bricks", CARBON_REFRACTORY_BRICKS);
        blockItem("coke_oven_chimney", COKE_OVEN_CHIMNEY);
        blockItem("refractory_brick_door", REFRACTORY_BRICK_DOOR);
        blockItem("nether_refractory_brick_door", NETHER_REFRACTORY_DOOR);
        blockItem("carbon_refractory_brick_door", CARBON_REFRACTORY_DOOR);
        blockItem("nether_refractory_brick_chimney", NETHER_REFRACTORY_CHIMNEY);
        blockItem("carbon_refractory_brick_chimney", CARBON_REFRACTORY_CHIMNEY);
        blockItem("coke_block", COKE_BLOCK);
        NeoForge.EVENT_BUS.addListener(CokeOvenPileBlock::loadMaterial);
        NeoForge.EVENT_BUS.addListener(CokeOvenFiring::ignite);
    }

    private static DeferredHolder<Block, Block> block(String id) {
        return BlacksmithMod.BLOCKS.register(id, () -> new Block(properties()));
    }

    private static DeferredHolder<Block, Block> pile(String id, boolean firewood) {
        return BlacksmithMod.BLOCKS.register(id, () -> new CokeOvenPileBlock((firewood ? properties().noOcclusion() : properties()).lightLevel(state -> firewood && state.getValue(BlockStateProperties.LIT) ? 15 : 0), firewood));
    }

    private static void item(String id) {
        BlacksmithMod.ITEMS.register(id, () -> new Item(new Item.Properties()));
    }

    private static void blockItem(String id, DeferredHolder<Block, Block> block) {
        BlacksmithMod.ITEMS.register(id, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private static BlockBehaviour.Properties cokeProperties() {
        return BlockBehaviour.Properties.of().requiresCorrectToolForDrops().strength(5.0F, 6.0F);
    }

    private static BlockBehaviour.Properties properties() {
        return BlockBehaviour.Properties.of().strength(2.0F);
    }
}

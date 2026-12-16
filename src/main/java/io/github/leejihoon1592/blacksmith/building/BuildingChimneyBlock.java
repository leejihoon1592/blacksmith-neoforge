package io.github.leejihoon1592.blacksmith.building;

import io.github.leejihoon1592.blacksmith.BlacksmithMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.BlockTags;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class BuildingChimneyBlock extends Block implements EntityBlock {
    private static final String ID = "building_chimney";
    static final DeferredHolder<Block, BuildingChimneyBlock> BLOCK = BlacksmithMod.BLOCKS.register(ID,
            () -> new BuildingChimneyBlock(BlockBehaviour.Properties.of().strength(2.0F).noOcclusion()));
    static final DeferredHolder<Item, Item> ITEM = BlacksmithMod.ITEMS.register(ID,
            () -> new BlockItem(BLOCK.get(), new Item.Properties()));
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, BlacksmithMod.MODID);
    static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BuildingChimneyEntity>> ENTITY =
            ENTITIES.register(ID, () -> BlockEntityType.Builder.of(BuildingChimneyEntity::new, BLOCK.get()).build(null));

    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, BlacksmithMod.MODID);
    static final DeferredHolder<ParticleType<?>, SimpleParticleType> SMOKE =
            PARTICLES.register("building_chimney_smoke", () -> new SimpleParticleType(false));

    private BuildingChimneyBlock(Properties properties) {
        super(properties);
    }

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        PARTICLES.register(bus);
        NeoForge.EVENT_BUS.addListener(BuildingChimneyBlock::applyCover);
    }

    private static void applyCover(PlayerInteractEvent.RightClickBlock event) {
        var player = event.getEntity();
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (!player.isShiftKeyDown() || !level.getBlockState(pos).is(BLOCK.get())
                || !(event.getItemStack().getItem() instanceof BlockItem item)) return;

        BlockState cover = item.getBlock().defaultBlockState();
        if (cover.is(BLOCK.get())) return;
        if (!canCover(cover, level, pos)) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            return;
        }

        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof BuildingChimneyEntity chimney) {
            chimney.setCover(cover);
        }
    }

    static boolean canCover(BlockState state, Level level, BlockPos pos) {
        if (state.getRenderShape() != RenderShape.MODEL || state.is(BLOCK.get())
                || state.ignitedByLava() || state.is(BlockTags.FIRE) || state.is(BlockTags.CAMPFIRES)) return false;
        for (Direction face : Direction.values()) {
            if (state.isFlammable(level, pos, face) || state.getFireSpreadSpeed(level, pos, face) > 0) return false;
        }
        return true;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BuildingChimneyEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != ENTITY.get() ? null
                : (world, pos, block, entity) -> ((BuildingChimneyEntity) entity).emitSmoke();
    }
}

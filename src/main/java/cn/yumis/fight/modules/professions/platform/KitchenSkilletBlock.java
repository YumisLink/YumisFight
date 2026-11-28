package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 煎锅：放在热源上，最多两份食材，空手取成品。 */
public final class KitchenSkilletBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty SUPPORT=BooleanProperty.create("support");
    private static final VoxelShape SHAPE=Block.box(1,0,1,15,2,15);
    private static final MapCodec<KitchenSkilletBlock> CODEC=simpleCodec(KitchenSkilletBlock::new);
    public KitchenSkilletBlock(Properties properties){
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(SUPPORT,false));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,SUPPORT);}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return SHAPE;}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new KitchenSkilletBlockEntity(pos,state);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        BlockPos pos=context.getClickedPos();
        return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite())
            .setValue(SUPPORT,KitchenCookingPotBlock.heatSource(context.getLevel().getBlockState(pos.below())));
    }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,net.minecraft.world.level.block.entity.BlockEntityType<T> type){
        return level.isClientSide()?null:(l,p,s,be)->{if(be instanceof KitchenSkilletBlockEntity skillet)skillet.tick();};
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof KitchenSkilletBlockEntity skillet))return InteractionResult.PASS;
        if(skillet.hasResult())return skillet.take(player)?InteractionResult.SUCCESS:InteractionResult.PASS;
        return skillet.insert(player,stack)?InteractionResult.SUCCESS:InteractionResult.PASS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof KitchenSkilletBlockEntity skillet))return InteractionResult.PASS;
        if(player.isShiftKeyDown()){skillet.clear(player);return InteractionResult.SUCCESS;}
        if(skillet.take(player))return InteractionResult.SUCCESS;
        return skillet.takeBack(player)?InteractionResult.SUCCESS:InteractionResult.PASS;
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state,ServerLevel level,BlockPos pos,boolean moved){
        if(level.getBlockEntity(pos) instanceof KitchenSkilletBlockEntity skillet)skillet.dropContents();
        super.affectNeighborsAfterRemoval(state,level,pos,moved);
    }
}

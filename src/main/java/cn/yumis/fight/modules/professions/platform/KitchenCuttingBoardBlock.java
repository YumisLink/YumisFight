package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 切菜板：放上食材后用小刀、斧、镐、锹或剪刀切割，产物空手取走。 */
public final class KitchenCuttingBoardBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE=Block.box(0,0,0,16,1,16);
    public static final MapCodec<KitchenCuttingBoardBlock> CODEC=simpleCodec(KitchenCuttingBoardBlock::new);
    public KitchenCuttingBoardBlock(Properties properties){
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new KitchenCuttingBoardBlockEntity(pos,state);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return SHAPE;}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof KitchenCuttingBoardBlockEntity board))return InteractionResult.PASS;
        if(player.isShiftKeyDown())return board.busy()?(board.hasOutput()?board.take(player):board.takeBack(player))?InteractionResult.SUCCESS:InteractionResult.PASS:InteractionResult.PASS;
        if(board.hasInput()&&board.cut(player,stack)){
            level.playSound(null,pos,SoundEvents.WOOD_BREAK,SoundSource.BLOCKS,.7f,1f);
            return InteractionResult.SUCCESS;
        }
        if(!board.busy()&&!(stack.getItem() instanceof KitchenKnifeItem)&&board.place(player,stack))return InteractionResult.SUCCESS;
        return InteractionResult.PASS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof KitchenCuttingBoardBlockEntity board))return InteractionResult.PASS;
        if(board.hasOutput())return board.take(player)?InteractionResult.SUCCESS:InteractionResult.PASS;
        if(board.hasInput())return board.takeBack(player)?InteractionResult.SUCCESS:InteractionResult.PASS;
        return InteractionResult.PASS;
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state,ServerLevel level,BlockPos pos,boolean moved){
        if(level.getBlockEntity(pos) instanceof KitchenCuttingBoardBlockEntity board)board.dropContents();
        super.affectNeighborsAfterRemoval(state,level,pos,moved);
    }
}

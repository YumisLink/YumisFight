package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 烹饪锅：锅底有热源时自动把锅里的食材做成菜，空手取成品。 */
public final class KitchenCookingPotBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE=Shapes.or(Block.box(3,0,3,13,2,13),Block.box(2,2,2,14,8,14));
    public static final MapCodec<KitchenCookingPotBlock> CODEC=simpleCodec(KitchenCookingPotBlock::new);
    public KitchenCookingPotBlock(Properties properties){
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING);}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new KitchenCookingPotBlockEntity(pos,state);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){return SHAPE;}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    /** 锅底热源：火、岩浆、岩浆块、点燃的营火或熔炉类方块。 */
    public static boolean heatSource(BlockState state){
        if(state.is(BlockTags.FIRE)||state.is(Blocks.MAGMA_BLOCK)||state.is(Blocks.LAVA))return true;
        if(state.hasProperty(BlockStateProperties.LIT)&&state.getValue(BlockStateProperties.LIT))return true;
        return false;
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof KitchenCookingPotBlockEntity pot))return InteractionResult.PASS;
        if(pot.hasResult())return pot.take(player)?InteractionResult.SUCCESS:InteractionResult.PASS;
        if(pot.insert(player,stack))return InteractionResult.SUCCESS;
        return InteractionResult.PASS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof KitchenCookingPotBlockEntity pot))return InteractionResult.PASS;
        if(player.isShiftKeyDown()){pot.clear(player);return InteractionResult.SUCCESS;}
        if(pot.take(player))return InteractionResult.SUCCESS;
        return pot.takeBack(player)?InteractionResult.SUCCESS:InteractionResult.PASS;
    }
    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level level,BlockState state,net.minecraft.world.level.block.entity.BlockEntityType<T> type){
        return level.isClientSide()?null:(l,p,s,be)->{if(be instanceof KitchenCookingPotBlockEntity pot)pot.tick();};
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state,ServerLevel level,BlockPos pos,boolean moved){
        if(level.getBlockEntity(pos) instanceof KitchenCookingPotBlockEntity pot)pot.dropContents();
        super.affectNeighborsAfterRemoval(state,level,pos,moved);
    }
}

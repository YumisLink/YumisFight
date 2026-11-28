package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** 整张榻榻米席：两格一组，放下时自动补上另一半，拆一半另一半跟着消失。 */
public final class KitchenTatamiMatBlock extends Block {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<BedPart> PART=BlockStateProperties.BED_PART;
    public KitchenTatamiMatBlock(Properties properties){
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(PART,BedPart.FOOT));
    }
    @Override protected MapCodec<? extends Block> codec(){return simpleCodec(KitchenTatamiMatBlock::new);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,PART);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        Direction facing=context.getHorizontalDirection();
        BlockPos headPos=context.getClickedPos().relative(facing);
        if(!context.getLevel().getBlockState(headPos).canBeReplaced(context))return null;
        return defaultBlockState().setValue(FACING,facing).setValue(PART,BedPart.FOOT);
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
        super.setPlacedBy(level,pos,state,placer,stack);
        BlockPos headPos=pos.relative(state.getValue(FACING));
        level.setBlock(headPos,state.setValue(PART,BedPart.HEAD),3);
    }
    @Override protected BlockState updateShape(BlockState state,net.minecraft.world.level.LevelReader level,net.minecraft.world.level.ScheduledTickAccess ticks,BlockPos pos,Direction direction,BlockPos neighbourPos,BlockState neighbourState,net.minecraft.util.RandomSource random){
        if(direction==getNeighbourDirection(state,state.getValue(PART))){
            if(!neighbourState.is(this)||neighbourState.getValue(PART)==state.getValue(PART))return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state,level,ticks,pos,direction,neighbourPos,neighbourState,random);
    }
    private static Direction getNeighbourDirection(BlockState state,BedPart part){
        return part==BedPart.FOOT?state.getValue(FACING):state.getValue(FACING).getOpposite();
    }
}

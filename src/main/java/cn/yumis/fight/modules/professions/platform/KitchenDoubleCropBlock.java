package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** 双格作物：下半格长高，上半格跟随；拆任意一半两格一起消失。 */
public final class KitchenDoubleCropBlock extends Block {
    public static final IntegerProperty AGE=BlockStateProperties.AGE_7;
    public static final BooleanProperty UPPER=BooleanProperty.create("upper");
    public KitchenDoubleCropBlock(Properties properties){
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE,0).setValue(UPPER,false));
    }
    @Override protected MapCodec<? extends Block> codec(){return simpleCodec(KitchenDoubleCropBlock::new);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(AGE,UPPER);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        BlockPos above=context.getClickedPos().above();
        if(!context.getLevel().getBlockState(above).canBeReplaced(context))return null;
        return defaultBlockState();
    }
    @Override public void setPlacedBy(Level level,BlockPos pos,BlockState state,LivingEntity placer,ItemStack stack){
        super.setPlacedBy(level,pos,state,placer,stack);
        level.setBlock(pos.above(),state.setValue(UPPER,true),3);
    }
    @Override protected BlockState updateShape(BlockState state,LevelReader level,ScheduledTickAccess ticks,BlockPos pos,Direction direction,BlockPos neighbourPos,BlockState neighbourState,RandomSource random){
        Direction partner=direction==Direction.UP&&!state.getValue(UPPER)?Direction.UP:(direction==Direction.DOWN&&state.getValue(UPPER)?Direction.DOWN:null);
        if(partner!=null&&(!neighbourState.is(this)||neighbourState.getValue(UPPER)==state.getValue(UPPER)))return Blocks.AIR.defaultBlockState();
        return super.updateShape(state,level,ticks,pos,direction,neighbourPos,neighbourState,random);
    }
    @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        if(state.getValue(UPPER))return;
        int age=state.getValue(AGE);
        if(age>=AGE.getPossibleValues().size()-1)return;
        if(random.nextInt(5)!=0)return;
        int next=age+1;
        level.setBlock(pos,state.setValue(AGE,next),2);
        BlockPos above=pos.above();
        BlockState upper=level.getBlockState(above);
        if(upper.is(this)&&upper.getValue(UPPER))level.setBlock(above,upper.setValue(AGE,next),2);
    }
}

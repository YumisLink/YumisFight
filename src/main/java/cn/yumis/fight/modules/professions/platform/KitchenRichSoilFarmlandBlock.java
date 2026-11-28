package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;

/** 沃土耕地：保留原版湿度机制，额外给上方作物加速，并且不会被踩坏。 */
public final class KitchenRichSoilFarmlandBlock extends FarmlandBlock {
    private static final float BOOST_CHANCE=.25f;
    public KitchenRichSoilFarmlandBlock(Properties properties){super(properties);}
    @Override public MapCodec<FarmlandBlock> codec(){return FarmlandBlock.CODEC;}
    @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        super.randomTick(state,level,pos,random);
        BlockPos above=pos.above();
        BlockState aboveState=level.getBlockState(above);
        if(!(aboveState.getBlock() instanceof BonemealableBlock growable))return;
        if(!growable.isValidBonemealTarget(level,above,aboveState))return;
        if(random.nextFloat()>=BOOST_CHANCE)return;
        growable.performBonemeal(level,random,above,aboveState);
    }
    @Override public void fallOn(Level level,BlockState state,BlockPos pos,Entity entity,double fallDistance){}
}

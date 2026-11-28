package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** 有机肥堆：就近有水时更快腐熟，七段后变成沃土。 */
public final class KitchenOrganicCompostBlock extends Block {
    public static final int MAX_COMPOSTING=7;
    public static final IntegerProperty COMPOSTING=IntegerProperty.create("composting",0,MAX_COMPOSTING);
    public KitchenOrganicCompostBlock(Properties properties){
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(COMPOSTING,0));
    }
    @Override protected MapCodec<? extends Block> codec(){return simpleCodec(KitchenOrganicCompostBlock::new);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(COMPOSTING);}
    @Override protected void randomTick(BlockState state,ServerLevel level,BlockPos pos,RandomSource random){
        boolean water=false;
        for(var cell:BlockPos.betweenClosed(pos.offset(-1,-1,-1),pos.offset(1,1,1))){
            if(level.getFluidState(cell).is(FluidTags.WATER)){water=true;break;}
        }
        float chance=.15f+(water?.10f:0f);
        if(random.nextFloat()>chance)return;
        int stage=state.getValue(COMPOSTING);
        if(stage>=MAX_COMPOSTING)level.setBlock(pos,KitchenContent.RICH_SOIL.get().defaultBlockState(),3);
        else level.setBlock(pos,state.setValue(COMPOSTING,stage+1),3);
    }
}

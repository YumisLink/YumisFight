package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** 绳子：沿用原版栏杆的连接形状与水浸状态，多一个拴铃状态；绳子可用于安全网。 */
public final class KitchenRopeBlock extends IronBarsBlock {
    public static final BooleanProperty TIED_TO_BELL=BooleanProperty.create("tied_to_bell");
    public KitchenRopeBlock(Properties properties){
        super(properties);
        registerDefaultState(defaultBlockState().setValue(TIED_TO_BELL,false));
    }
    @Override public MapCodec<? extends IronBarsBlock> codec(){return simpleCodec(KitchenRopeBlock::new);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){
        super.createBlockStateDefinition(builder);
        builder.add(TIED_TO_BELL);
    }
}


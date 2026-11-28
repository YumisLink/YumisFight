package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** 蛋糕方块：右键吃一块，吃完消失；整块被破坏时掉回物品。 */
public abstract class KitchenCakeBlock extends Block {
    private static final FoodProperties SLICE=new FoodProperties.Builder().nutrition(2).saturationModifier(.1f).build();
    private final String satisfied;
    protected KitchenCakeBlock(Properties properties,String satisfied){
        super(properties);
        this.satisfied=satisfied;
        registerDefaultState(stateDefinition.any().setValue(bitesProperty(),0));
    }
    protected abstract IntegerProperty bitesProperty();
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(bitesProperty());}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,net.minecraft.core.BlockPos pos,Player player,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!player.canEat(false))return InteractionResult.PASS;
        player.getFoodData().eat(SLICE);
        if(satisfied!=null&&player instanceof net.minecraft.server.level.ServerPlayer server)KitchenBuffs.grant(server,satisfied);
        level.playSound(null,pos,SoundEvents.GENERIC_EAT.value(),SoundSource.PLAYERS,.6f,1f);
        int bites=state.getValue(bitesProperty());
        if(bites<bitesProperty().getPossibleValues().size()-1)level.setBlock(pos,state.setValue(bitesProperty(),bites+1),3);
        else level.removeBlock(pos,false);
        return InteractionResult.SUCCESS;
    }
    /** 七块切片的大蛋糕。 */
    public static final class Seven extends KitchenCakeBlock {
        public static final IntegerProperty BITES=IntegerProperty.create("bites",0,6);
        public Seven(Properties properties,String satisfied){super(properties,satisfied);}
        @Override protected IntegerProperty bitesProperty(){return BITES;}
        @Override protected MapCodec<? extends Block> codec(){return simpleCodec(properties->new Seven(properties,"cake"));}
    }
    /** 四块切片的月饼。 */
    public static final class Four extends KitchenCakeBlock {
        public static final IntegerProperty BITES=IntegerProperty.create("bites",0,3);
        public Four(Properties properties,String satisfied){super(properties,satisfied);}
        @Override protected IntegerProperty bitesProperty(){return BITES;}
        @Override protected MapCodec<? extends Block> codec(){return simpleCodec(properties->new Four(properties,null));}
    }
}

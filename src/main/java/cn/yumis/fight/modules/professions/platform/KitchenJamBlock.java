package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 果酱罐：拿面包右键蘸取对应果酱面包，五份用完打碎。 */
public final class KitchenJamBlock extends Block {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty SERVINGS=IntegerProperty.create("servings",0,4);
    private static final VoxelShape SHAPE=Block.box(3,0,3,13,6,13);
    private final String jamBread;
    private final String jamDoughnut;
    public KitchenJamBlock(Properties properties,String jamBread,String jamDoughnut){
        super(properties);
        this.jamBread=jamBread;
        this.jamDoughnut=jamDoughnut;
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(SERVINGS,4));
    }
    @Override protected MapCodec<? extends Block> codec(){return simpleCodec(properties->new KitchenJamBlock(properties,"apricot_bread","apricot_doughnut"));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,SERVINGS);}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,net.minecraft.core.BlockPos pos,CollisionContext context){return SHAPE;}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,net.minecraft.core.BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        int servings=state.getValue(SERVINGS);
        if(servings<=0)return breakJar(level,pos);
        String result=null;
        if(stack.is(Items.BREAD))result=jamBread;
        if(result==null)return InteractionResult.PASS;
        ItemStack food=cn.yumis.fight.platform.ItemRegistry.item(result,1);
        if(food.isEmpty())return InteractionResult.PASS;
        if(!player.getAbilities().instabuild)stack.shrink(1);
        if(!player.getInventory().add(food))player.drop(food,false);
        level.playSound(null,pos,SoundEvents.ITEM_PICKUP,SoundSource.PLAYERS,.6f,1f);
        int next=servings-1;
        level.setBlock(pos,state.setValue(SERVINGS,next),3);
        if(next<=0)breakJar(level,pos);
        return InteractionResult.SUCCESS;
    }
    private InteractionResult breakJar(Level level,net.minecraft.core.BlockPos pos){
        level.playSound(null,pos,SoundEvents.GLASS_BREAK,SoundSource.PLAYERS,.8f,.8f);
        level.destroyBlock(pos,true);
        return InteractionResult.SUCCESS;
    }
}

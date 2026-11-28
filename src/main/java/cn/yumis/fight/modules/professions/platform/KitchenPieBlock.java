package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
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

/** 派方块：四块切片，右键吃一块，吃完消失；未切的派被破坏时掉回物品。 */
public final class KitchenPieBlock extends Block {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    public static final IntegerProperty BITES=IntegerProperty.create("bites",0,3);
    private static final VoxelShape SHAPE=Block.box(2,0,2,14,4,14);
    private final String slice;
    public KitchenPieBlock(Properties properties,String slice){
        super(properties);
        this.slice=slice;
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(BITES,0));
    }
    @Override protected MapCodec<? extends Block> codec(){return simpleCodec(properties->new KitchenPieBlock(properties,"apple_pie_slice"));}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,BITES);}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,net.minecraft.core.BlockPos pos,CollisionContext context){return SHAPE;}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,net.minecraft.core.BlockPos pos,Player player,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        ItemStack stack=cn.yumis.fight.platform.ItemRegistry.item(slice,1);
        var food=stack.get(DataComponents.FOOD);
        if(food==null||!player.canEat(food.canAlwaysEat()))return InteractionResult.PASS;
        player.getFoodData().eat(food);
        level.playSound(null,pos,SoundEvents.GENERIC_EAT.value(),SoundSource.PLAYERS,.6f,1f);
        int bites=state.getValue(BITES);
        if(bites<BITES.getPossibleValues().size()-1)level.setBlock(pos,state.setValue(BITES,bites+1),3);
        else level.removeBlock(pos,false);
        return InteractionResult.SUCCESS;
    }
}


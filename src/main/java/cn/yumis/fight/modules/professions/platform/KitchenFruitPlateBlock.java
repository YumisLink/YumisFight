package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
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

/** 果盘：一份多块果切，空手右键取一块，取完消失。 */
public abstract class KitchenFruitPlateBlock extends Block {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE=Block.box(2,0,2,14,2,14);
    private final String slice;
    protected KitchenFruitPlateBlock(Properties properties,String slice){
        super(properties);
        this.slice=slice;
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(servingsProperty(),maxServings()));
    }
    protected abstract IntegerProperty servingsProperty();
    protected abstract int maxServings();
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,servingsProperty());}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,net.minecraft.core.BlockPos pos,CollisionContext context){return SHAPE;}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,net.minecraft.core.BlockPos pos,Player player,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        ItemStack sliceStack=cn.yumis.fight.platform.ItemRegistry.item(slice,1);
        if(sliceStack.isEmpty())return InteractionResult.PASS;
        if(!player.getInventory().add(sliceStack))player.drop(sliceStack,false);
        level.playSound(null,pos,SoundEvents.ITEM_PICKUP,SoundSource.PLAYERS,.6f,1f);
        int servings=state.getValue(servingsProperty());
        if(servings>1)level.setBlock(pos,state.setValue(servingsProperty(),servings-1),3);
        else level.removeBlock(pos,false);
        return InteractionResult.SUCCESS;
    }
    /** 三块果切。 */
    public static final class Three extends KitchenFruitPlateBlock {
        public static final IntegerProperty SERVINGS=IntegerProperty.create("servings",1,3);
        public Three(Properties properties,String slice){super(properties,slice);}
        @Override protected IntegerProperty servingsProperty(){return SERVINGS;}
        @Override protected int maxServings(){return 3;}
        @Override protected MapCodec<? extends Block> codec(){return simpleCodec(properties->new Three(properties,"pear_slice"));}
    }
    /** 空盘到三块果切（含 0 份空盘状态）。 */
    public static final class ZeroBased extends KitchenFruitPlateBlock {
        public static final IntegerProperty SERVINGS=IntegerProperty.create("servings",0,3);
        public ZeroBased(Properties properties,String slice){super(properties,slice);}
        @Override protected IntegerProperty servingsProperty(){return SERVINGS;}
        @Override protected int maxServings(){return 3;}
        @Override protected MapCodec<? extends Block> codec(){return simpleCodec(properties->new ZeroBased(properties,"mango_slice"));}
    }
}

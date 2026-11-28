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

/** 宴席方块：按份取餐，每份给一份成品，取完消失；未动过的宴席被破坏时掉回物品。 */
public abstract class KitchenFeastBlock extends Block {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape SHAPE=Block.box(1,0,1,15,6,15);
    private final String food;
    protected KitchenFeastBlock(Properties properties,String food){
        super(properties);
        this.food=food;
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(servingsProperty(),maxServings()));
    }
    protected abstract IntegerProperty servingsProperty();
    protected abstract int maxServings();
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,servingsProperty());}
    @Override protected VoxelShape getShape(BlockState state,BlockGetter level,net.minecraft.core.BlockPos pos,CollisionContext context){return SHAPE;}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,net.minecraft.core.BlockPos pos,Player player,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        ItemStack serving=cn.yumis.fight.platform.ItemRegistry.item(food,1);
        if(!player.getInventory().add(serving))player.drop(serving,false);
        level.playSound(null,pos,SoundEvents.ITEM_PICKUP,SoundSource.PLAYERS,.6f,1f);
        int servings=state.getValue(servingsProperty());
        if(servings>1)level.setBlock(pos,state.setValue(servingsProperty(),servings-1),3);
        else level.removeBlock(pos,false);
        return InteractionResult.SUCCESS;
    }
    /** 五份宴席。 */
    public static final class Five extends KitchenFeastBlock {
        public static final IntegerProperty SERVINGS=IntegerProperty.create("servings",0,4);
        public Five(Properties properties,String food){super(properties,food);}
        @Override protected IntegerProperty servingsProperty(){return SERVINGS;}
        @Override protected int maxServings(){return 4;}
        @Override protected MapCodec<? extends Block> codec(){return simpleCodec(properties->new Five(properties,"roast_chicken"));}
    }
    /** 九份宴席。 */
    public static final class Nine extends KitchenFeastBlock {
        public static final IntegerProperty SERVINGS=IntegerProperty.create("servings",0,8);
        public Nine(Properties properties,String food){super(properties,food);}
        @Override protected IntegerProperty servingsProperty(){return SERVINGS;}
        @Override protected int maxServings(){return 8;}
        @Override protected MapCodec<? extends Block> codec(){return simpleCodec(properties->new Nine(properties,"rice_roll_medley_block"));}
    }
}

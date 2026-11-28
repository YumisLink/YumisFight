package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

/** 榨汁机：放入水果与果汁杯，无热源即可榨汁，空手取成品。 */
public final class KitchenJuicerBlock extends BaseEntityBlock {
    public static final EnumProperty<Direction> FACING=BlockStateProperties.HORIZONTAL_FACING;
    public enum Stage implements StringRepresentable{
        NONE("none"),STIR("stir"),OVER("over");
        public static final Codec<Stage> CODEC=StringRepresentable.fromEnum(Stage::values);
        private final String name;
        Stage(String name){this.name=name;}
        @Override public String getSerializedName(){return name;}
    }
    public static final EnumProperty<Stage> STAGE=EnumProperty.create("stage",Stage.class);
    public static final MapCodec<KitchenJuicerBlock> CODEC=simpleCodec(KitchenJuicerBlock::new);
    public KitchenJuicerBlock(Properties properties){
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING,Direction.NORTH).setValue(STAGE,Stage.NONE));
    }
    @Override protected MapCodec<? extends BaseEntityBlock> codec(){return CODEC;}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(FACING,STAGE);}
    @Override public BlockEntity newBlockEntity(net.minecraft.core.BlockPos pos,BlockState state){return new KitchenJuicerBlockEntity(pos,state);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockState getStateForPlacement(BlockPlaceContext context){
        return defaultBlockState().setValue(FACING,context.getHorizontalDirection().getOpposite());
    }
    @Override public <T extends BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level level,BlockState state,net.minecraft.world.level.block.entity.BlockEntityType<T> type){
        return level.isClientSide()?null:(l,p,s,be)->{if(be instanceof KitchenJuicerBlockEntity juicer)juicer.tick();};
    }
    @Override protected InteractionResult useItemOn(ItemStack stack,BlockState state,Level level,net.minecraft.core.BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof KitchenJuicerBlockEntity juicer))return InteractionResult.PASS;
        if(juicer.hasResult())return juicer.take(player)?InteractionResult.SUCCESS:InteractionResult.PASS;
        if(juicer.insert(player,stack))return InteractionResult.SUCCESS;
        return InteractionResult.PASS;
    }
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,net.minecraft.core.BlockPos pos,Player player,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof KitchenJuicerBlockEntity juicer))return InteractionResult.PASS;
        if(player.isShiftKeyDown()){juicer.clear(player);return InteractionResult.SUCCESS;}
        if(juicer.take(player))return InteractionResult.SUCCESS;
        return juicer.takeBack(player)?InteractionResult.SUCCESS:InteractionResult.PASS;
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state,net.minecraft.server.level.ServerLevel level,net.minecraft.core.BlockPos pos,boolean moved){
        if(level.getBlockEntity(pos) instanceof KitchenJuicerBlockEntity juicer)juicer.dropContents();
        super.affectNeighborsAfterRemoval(state,level,pos,moved);
    }
}

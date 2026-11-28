package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** 树上果实：右键摘取，摘下后得到对应水果；自然成熟状态固定为 7。 */
public final class KitchenFruitClusterBlock extends Block {
    public static final IntegerProperty AGE=BlockStateProperties.AGE_7;
    public KitchenFruitClusterBlock(Properties properties){
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AGE,7));
    }
    @Override protected MapCodec<? extends Block> codec(){return simpleCodec(KitchenFruitClusterBlock::new);}
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(AGE);}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        String id=BuiltInRegistries.BLOCK.getKey(this).getPath();
        String family=id.endsWith("_crop")?id.substring(0,id.length()-"_crop".length()):id;
        ItemStack drop=cn.yumis.fight.platform.ItemRegistry.item(family,1);
        if(drop.isEmpty())drop=cn.yumis.fight.platform.ItemRegistry.item(family+"_block",1);
        if(drop.isEmpty())drop=new ItemStack(this);
        if(!player.getInventory().add(drop))player.drop(drop,false);
        level.playSound(null,pos,SoundEvents.ITEM_PICKUP,SoundSource.PLAYERS,.8f,1f);
        level.removeBlock(pos,false);
        return InteractionResult.SUCCESS;
    }
}

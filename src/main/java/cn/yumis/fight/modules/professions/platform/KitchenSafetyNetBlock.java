package cn.yumis.fight.modules.professions.platform;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** 安全网：踩上去不摔伤。 */
public final class KitchenSafetyNetBlock extends KitchenThinBlock {
    public KitchenSafetyNetBlock(Properties properties){super(properties);}
    @Override protected MapCodec<? extends Block> codec(){return simpleCodec(KitchenSafetyNetBlock::new);}
    @Override public void fallOn(Level level,BlockState state,BlockPos pos,Entity entity,double fallDistance){}
}

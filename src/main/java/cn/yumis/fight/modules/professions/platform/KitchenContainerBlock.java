package cn.yumis.fight.modules.professions.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** 容器方块基类：右键打开原版箱子界面，破坏时掉出内容物。 */
public abstract class KitchenContainerBlock extends BaseEntityBlock implements KitchenContainerSized {
    protected KitchenContainerBlock(Properties properties){super(properties);}
    @Override protected RenderShape getRenderShape(BlockState state){return RenderShape.MODEL;}
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new KitchenContainerBlockEntity(pos,state);}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit){
        if(level.isClientSide())return InteractionResult.SUCCESS;
        if(!(level.getBlockEntity(pos) instanceof KitchenContainerBlockEntity box))return InteractionResult.PASS;
        int rows=Math.max(1,Math.min(3,box.getContainerSize()/9));
        MenuType<ChestMenu> type=switch(rows){
            case 1->MenuType.GENERIC_9x1;
            case 2->MenuType.GENERIC_9x2;
            default->MenuType.GENERIC_9x3;
        };
        String id=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        player.openMenu(new SimpleMenuProvider((containerId,inventory,ignored)->new ChestMenu(type,containerId,inventory,box,rows),
            Component.translatable("block."+cn.yumis.fight.platform.ItemData.NS+"."+id)));
        return InteractionResult.SUCCESS;
    }
    @Override protected void affectNeighborsAfterRemoval(BlockState state,ServerLevel level,BlockPos pos,boolean moved){
        if(level.getBlockEntity(pos) instanceof KitchenContainerBlockEntity box)box.dropContents();
        super.affectNeighborsAfterRemoval(state,level,pos,moved);
    }
}

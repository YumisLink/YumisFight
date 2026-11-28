package cn.yumis.fight.modules.professions.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 橱柜与篮子的共用容器方块实体。 */
public final class KitchenContainerBlockEntity extends BlockEntity implements Container {
    private final NonNullList<ItemStack> items;
    public KitchenContainerBlockEntity(BlockPos pos,BlockState state){
        super(KitchenContent.CONTAINER_BE.get(),pos,state);
        int size=state.getBlock() instanceof KitchenContainerSized sized?sized.containerSize():27;
        this.items=NonNullList.withSize(size,ItemStack.EMPTY);
    }
    @Override public int getContainerSize(){return items.size();}
    @Override public boolean isEmpty(){return items.stream().allMatch(ItemStack::isEmpty);}
    @Override public ItemStack getItem(int slot){return items.get(slot);}
    @Override public ItemStack removeItem(int slot,int count){
        ItemStack result=ContainerHelper.removeItem(items,slot,count);
        if(!result.isEmpty())setChanged();
        return result;
    }
    @Override public ItemStack removeItemNoUpdate(int slot){return ContainerHelper.takeItem(items,slot);}
    @Override public void setItem(int slot,ItemStack stack){
        items.set(slot,stack);
        stack.limitSize(getMaxStackSize(stack));
        setChanged();
    }
    @Override public boolean stillValid(Player player){return Container.stillValidBlockEntity(this,player);}
    @Override public void clearContent(){items.clear();}
    /** 方块被破坏时把内容物掉在原地。 */
    public void dropContents(){
        if(getLevel()!=null)net.minecraft.world.Containers.dropContents(getLevel(),worldPosition,this);
        clearContent();
    }
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);
        out.putInt("container_schema",1);
        ContainerHelper.saveAllItems(out,items);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);
        clearContent();
        if(in.getIntOr("container_schema",0)!=1)return;
        ContainerHelper.loadAllItems(in,items);
    }
}

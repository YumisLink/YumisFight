package cn.yumis.fight.modules.professions.platform;

import cn.yumis.fight.platform.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import java.util.*;

/** 榨汁机：最多 4 份水果 + 1 个果汁杯，凑齐配方后自动榨汁。 */
public final class KitchenJuicerBlockEntity extends BlockEntity {
    public static final int SLOTS=4;
    private final List<ItemStack> contents=new ArrayList<>();
    private ItemStack container=ItemStack.EMPTY;
    private ItemStack result=ItemStack.EMPTY;
    private int progress;

    public KitchenJuicerBlockEntity(BlockPos pos,BlockState state){super(KitchenContent.JUICER_BE.get(),pos,state);}
    public boolean hasResult(){return !result.isEmpty();}

    /** 放入水果或果汁杯；有成品时拒绝。 */
    public boolean insert(Player player,ItemStack stack){
        if(stack.isEmpty()||hasResult())return false;
        if(isContainer(stack)){
            if(!container.isEmpty())return false;
            container=stack.copyWithCount(1);
        }else{
            if(contents.size()>=SLOTS)return false;
            contents.add(stack.copyWithCount(1));
        }
        if(!player.getAbilities().instabuild)stack.shrink(1);
        setChanged();
        return true;
    }
    /** 取回最后放入的水果，没有水果时取回果汁杯。 */
    public boolean takeBack(Player player){
        if(hasResult())return false;
        ItemStack stack;
        if(!contents.isEmpty())stack=contents.remove(contents.size()-1);
        else if(!container.isEmpty()){stack=container;container=ItemStack.EMPTY;}
        else return false;
        if(!player.getInventory().add(stack))player.drop(stack,false);
        setChanged();
        return true;
    }
    /** 取出成品。 */
    public boolean take(Player player){
        if(result.isEmpty())return false;
        ItemStack stack=result;
        result=ItemStack.EMPTY;
        if(!player.getInventory().add(stack))player.drop(stack,false);
        if(player instanceof net.minecraft.server.level.ServerPlayer server)
            cn.yumis.fight.modules.professions.application.ProfessionEvents.cooked(server,BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
        setChanged();
        stage(KitchenJuicerBlock.Stage.NONE);
        return true;
    }
    /** 倒空榨汁机。 */
    public void clear(Player player){
        for(ItemStack stack:contents)if(!player.getInventory().add(stack))player.drop(stack,false);
        contents.clear();
        if(!container.isEmpty()){if(!player.getInventory().add(container))player.drop(container,false);container=ItemStack.EMPTY;}
        if(!result.isEmpty()){if(!player.getInventory().add(result))player.drop(result,false);result=ItemStack.EMPTY;}
        progress=0;
        setChanged();
        stage(KitchenJuicerBlock.Stage.NONE);
    }
    /** 服务端每刻推进榨汁进度。 */
    public void tick(){
        var level=getLevel();
        if(level==null||level.isClientSide()||isRemoved())return;
        if(!result.isEmpty()){stage(KitchenJuicerBlock.Stage.OVER);return;}
        if(contents.isEmpty()||container.isEmpty())return;
        var recipe=KitchenStationRecipes.juice(ids());
        if(recipe==null||!containerId().equals(recipe.container())){progress=0;stage(KitchenJuicerBlock.Stage.NONE);return;}
        progress++;
        if(progress<recipe.time()){stage(KitchenJuicerBlock.Stage.STIR);return;}
        contents.clear();
        container.shrink(1);
        if(container.isEmpty())container=ItemStack.EMPTY;
        progress=0;
        result=stack(recipe.item(),recipe.count());
        setChanged();
        stage(KitchenJuicerBlock.Stage.OVER);
    }
    private void stage(KitchenJuicerBlock.Stage value){
        var level=getLevel();
        if(level==null||level.isClientSide())return;
        BlockState state=getBlockState();
        if(state.getValue(KitchenJuicerBlock.STAGE)!=value)level.setBlock(worldPosition,state.setValue(KitchenJuicerBlock.STAGE,value),2);
    }
    private boolean isContainer(ItemStack stack){
        return KitchenContent.JUICER_CONTAINERS.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
    }
    private String containerId(){return BuiltInRegistries.ITEM.getKey(container.getItem()).toString();}
    private List<String> ids(){
        List<String> ids=new ArrayList<>(contents.size());
        for(ItemStack stack:contents)ids.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        return ids;
    }
    /** 方块被破坏时把水果、果汁杯与成品掉在原地。 */
    public void dropContents(){
        var level=getLevel();
        if(level==null)return;
        SimpleContainer box=new SimpleContainer(contents.size()+2);
        for(int index=0;index<contents.size();index++)box.setItem(index,contents.get(index));
        box.setItem(contents.size(),container);
        box.setItem(contents.size()+1,result);
        net.minecraft.world.Containers.dropContents(level,worldPosition,box);
        contents.clear();
        container=ItemStack.EMPTY;
        result=ItemStack.EMPTY;
        progress=0;
    }
    private static ItemStack stack(String id,int count){
        if(id.indexOf(':')<0)return ItemRegistry.item(id,count);
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)),count);
    }
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);
        out.putInt("juicer_schema",1);
        var list=out.childrenList("contents");
        for(ItemStack stack:contents){var child=list.addChild();child.store("stack",ItemStack.OPTIONAL_CODEC,stack);}
        out.store("container",ItemStack.OPTIONAL_CODEC,container);
        out.store("result",ItemStack.OPTIONAL_CODEC,result);
        out.putInt("progress",progress);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);
        contents.clear();
        if(in.getIntOr("juicer_schema",0)!=1){container=ItemStack.EMPTY;result=ItemStack.EMPTY;progress=0;return;}
        for(var child:in.childrenListOrEmpty("contents"))contents.add(child.read("stack",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        container=in.read("container",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        result=in.read("result",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        progress=in.getIntOr("progress",0);
    }
}

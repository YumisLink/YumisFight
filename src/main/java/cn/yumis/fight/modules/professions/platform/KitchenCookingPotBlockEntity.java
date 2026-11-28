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

/** 烹饪锅：最多 8 份食材，锅底有热源时自动烹饪；空手取成品或取回食材。 */
public final class KitchenCookingPotBlockEntity extends BlockEntity {
    public static final int SLOTS=8;
    private final List<ItemStack> contents=new ArrayList<>();
    private ItemStack result=ItemStack.EMPTY;
    private int progress;

    public KitchenCookingPotBlockEntity(BlockPos pos,BlockState state){super(KitchenContent.COOKING_POT_BE.get(),pos,state);}
    public boolean hasResult(){return !result.isEmpty();}
    public boolean hasContents(){return !contents.isEmpty();}
    public int size(){return contents.size();}

    /** 放入一份食材；满锅时拒绝。 */
    public boolean insert(Player player,ItemStack stack){
        if(stack.isEmpty()||hasResult()||contents.size()>=SLOTS)return false;
        contents.add(stack.copyWithCount(1));
        if(!player.getAbilities().instabuild)stack.shrink(1);
        setChanged();
        return true;
    }
    /** 取回最后放入的一份食材。 */
    public boolean takeBack(Player player){
        if(hasResult()||contents.isEmpty())return false;
        var stack=contents.remove(contents.size()-1);
        if(!player.getInventory().add(stack))player.drop(stack,false);
        setChanged();
        return true;
    }
    /** 取出成品。 */
    public boolean take(Player player){
        if(result.isEmpty())return false;
        var stack=result;
        result=ItemStack.EMPTY;
        if(!player.getInventory().add(stack))player.drop(stack,false);
        setChanged();
        return true;
    }
    /** 倒空锅里所有东西。 */
    public void clear(Player player){
        for(var stack:contents)if(!player.getInventory().add(stack))player.drop(stack,false);
        contents.clear();
        if(!result.isEmpty()){if(!player.getInventory().add(result))player.drop(result,false);result=ItemStack.EMPTY;}
        progress=0;
        setChanged();
    }
    /** 服务端每刻推进烹饪进度。 */
    public void tick(){
        var level=getLevel();
        if(level==null||level.isClientSide()||isRemoved())return;
        if(!result.isEmpty()||contents.isEmpty())return;
        if(!KitchenCookingPotBlock.heatSource(level.getBlockState(worldPosition.below())))return;
        var recipe=KitchenStationRecipes.cook(ids());
        if(recipe==null){progress=0;return;}
        progress++;
        if(progress<recipe.time()){
            if(progress%20==0)setChanged();
            return;
        }
        contents.clear();
        progress=0;
        result=stack(recipe.item(),recipe.count());
        setChanged();
    }
    private List<String> ids(){
        List<String> ids=new ArrayList<>(contents.size());
        for(var stack:contents)ids.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        return ids;
    }
    /** 方块被破坏时把食材与成品掉在原地。 */
    public void dropContents(){
        var level=getLevel();
        if(level==null)return;
        SimpleContainer container=new SimpleContainer(contents.size()+1);
        for(int index=0;index<contents.size();index++)container.setItem(index,contents.get(index));
        container.setItem(contents.size(),result);
        net.minecraft.world.Containers.dropContents(level,worldPosition,container);
        contents.clear();
        result=ItemStack.EMPTY;
        progress=0;
    }
    private static ItemStack stack(String id,int count){
        if(id.indexOf(':')<0)return ItemRegistry.item(id,count);
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)),count);
    }
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);
        out.putInt("pot_schema",1);
        var list=out.childrenList("contents");
        for(var stack:contents){var child=list.addChild();child.store("stack",ItemStack.OPTIONAL_CODEC,stack);}
        out.store("result",ItemStack.OPTIONAL_CODEC,result);
        out.putInt("progress",progress);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);
        contents.clear();
        if(in.getIntOr("pot_schema",0)!=1){result=ItemStack.EMPTY;progress=0;return;}
        for(var child:in.childrenListOrEmpty("contents"))contents.add(child.read("stack",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY));
        result=in.read("result",ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
        progress=in.getIntOr("progress",0);
    }
}

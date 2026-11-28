package cn.yumis.fight.modules.professions.platform;

import cn.yumis.fight.platform.ItemRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** 冰棍机方块实体：记录果汁与成型进度。 */
public final class KitchenPopsicleMachineBlockEntity extends BlockEntity {
    private static final int STAGE_TICKS=200;
    private String juice="";
    private int timer;
    public KitchenPopsicleMachineBlockEntity(BlockPos pos,BlockState state){super(KitchenContent.POPSICLE_MACHINE_BE.get(),pos,state);}
    public boolean use(Player player,ItemStack stack){
        BlockState state=getBlockState();
        int stage=state.getValue(KitchenPopsicleMachineBlock.STAGE);
        if(stage>=3){
            String popsicle=KitchenContent.POPSICLE_JUICES.get(juice);
            if(popsicle==null)return false;
            ItemStack result=ItemRegistry.item(popsicle,1);
            if(result.isEmpty())return false;
            if(!player.getInventory().add(result))player.drop(result,false);
            juice="";
            timer=0;
            if(getLevel()!=null)getLevel().setBlock(worldPosition,state.setValue(KitchenPopsicleMachineBlock.STAGE,0),2);
            setChanged();
            return true;
        }
        if(stage==0&&stack.getCount()>=2){
            String id=BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            if(!KitchenContent.POPSICLE_JUICES.containsKey(id))return false;
            juice=id;
            timer=0;
            if(!player.getAbilities().instabuild)stack.shrink(2);
            if(getLevel()!=null)getLevel().setBlock(worldPosition,state.setValue(KitchenPopsicleMachineBlock.STAGE,1),2);
            setChanged();
            return true;
        }
        return false;
    }
    public void tick(){
        var level=getLevel();
        if(level==null||level.isClientSide()||isRemoved()||juice.isEmpty())return;
        BlockState state=getBlockState();
        int stage=state.getValue(KitchenPopsicleMachineBlock.STAGE);
        if(stage<=0||stage>=3)return;
        if(++timer<STAGE_TICKS)return;
        timer=0;
        int next=stage+1;
        level.setBlock(worldPosition,state.setValue(KitchenPopsicleMachineBlock.STAGE,next),2);
        setChanged();
    }
    public void dropContents(){
        var level=getLevel();
        if(level==null||juice.isEmpty())return;
        var box=new net.minecraft.world.SimpleContainer(1);
        box.setItem(0,ItemRegistry.item(juice,1));
        net.minecraft.world.Containers.dropContents(level,worldPosition,box);
        juice="";
        timer=0;
    }
    @Override protected void saveAdditional(ValueOutput out){
        super.saveAdditional(out);
        out.putInt("popsicle_schema",1);
        out.putString("juice",juice);
        out.putInt("timer",timer);
    }
    @Override protected void loadAdditional(ValueInput in){
        super.loadAdditional(in);
        juice="";
        timer=0;
        if(in.getIntOr("popsicle_schema",0)!=1)return;
        juice=in.getStringOr("juice","");
        timer=in.getIntOr("timer",0);
    }
}

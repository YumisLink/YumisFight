package cn.yumis.fight.bootstrap;
import cn.yumis.fight.modules.presentation.api.ModText;
import cn.yumis.fight.modules.economy.api.CurrencyRules;
import cn.yumis.fight.modules.equipment.api.EquipmentItems;
import cn.yumis.fight.platform.ItemRegistry;
import cn.yumis.fight.platform.ItemData;
import cn.yumis.fight.modules.equipment.api.MaterialCatalog;
import cn.yumis.fight.modules.equipment.api.MageBlood;
import cn.yumis.fight.modules.equipment.api.EquipmentTemplates;
import cn.yumis.fight.modules.equipment.api.Rarity;

import net.minecraft.core.registries.Registries;

import net.minecraft.world.item.*;
import net.neoforged.neoforge.registries.*;
import java.util.*;
public final class CreativeCatalog {
    public static final DeferredRegister<CreativeModeTab> TABS=DeferredRegister.create(Registries.CREATIVE_MODE_TAB,ItemData.NS);
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> EPIC=TABS.register("epic_equipment",()->CreativeModeTab.builder().title(ModText.of("AYD-史诗装备")).icon(()->EquipmentItems.gear(EquipmentTemplates.creative(Rarity.EPIC).getFirst())).displayItems((p,o)->EquipmentTemplates.creative(Rarity.EPIC).forEach(g->o.accept(EquipmentItems.gear(g)))).build());
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> MYTHIC=TABS.register("mythic_equipment",()->CreativeModeTab.builder().withTabsBefore(EPIC.getId()).withTabsAfter(net.minecraft.resources.Identifier.fromNamespaceAndPath(ItemData.NS,"industry")).title(ModText.of("AYD-神话装备")).icon(()->EquipmentItems.gear(MageBlood.create(new Random(0)))).displayItems((p,o)->EquipmentTemplates.creative(Rarity.MYTHIC).forEach(g->o.accept(EquipmentItems.gear(g)))).build());
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> PRIMORDIAL=TABS.register("primordial_equipment",()->CreativeModeTab.builder().withTabsBefore(MYTHIC.getId()).title(ModText.of("AYD-太初装备")).icon(()->EquipmentItems.gear(EquipmentTemplates.creative(Rarity.PRIMORDIAL).getFirst())).displayItems((p,o)->EquipmentTemplates.creative(Rarity.PRIMORDIAL).forEach(g->o.accept(EquipmentItems.gear(g)))).build());
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> CURRENCY=TABS.register("currency",()->CreativeModeTab.builder().withTabsBefore(MYTHIC.getId()).title(ModText.of("AYD-通货")).icon(()->ItemRegistry.item("chaos_stone",1)).displayItems((p,o)->{for(var currency:CurrencyRules.ALL)if(!Set.of("set_stone","affix_gem").contains(currency.id())){var gem=cn.yumis.fight.modules.equipment.api.Gemstones.find(currency.id());o.accept(gem==null?ItemRegistry.item(currency.id(),1):cn.yumis.fight.modules.equipment.api.Gemstones.item(gem));}o.accept(ItemRegistry.item(CurrencyRules.COLORLESS_CRYSTAL.id(),1));}).build());
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> MATERIALS=TABS.register("materials",()->CreativeModeTab.builder().withTabsBefore(CURRENCY.getId()).title(ModText.of("AYD-材料")).icon(()->cn.yumis.fight.modules.industry.platform.IndustrialContent.stack("vanadium_ingot",1)).displayItems((parameters,output)->cn.yumis.fight.modules.industry.platform.IndustrialContent.ALL_ITEMS.entrySet().stream().filter(e->cn.yumis.fight.modules.industry.api.IndustrialTechnology.materialItem(cn.yumis.fight.modules.industry.platform.IndustrialContent.id(e.getKey()).toString())).map(e->new ItemStack(e.getValue().get())).sorted(Comparator.comparingInt(stack->cn.yumis.fight.modules.economy.api.ItemRarity.rarity(stack).ordinal())).forEach(output::accept)).build());
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> TAB=TABS.register("equipment",()->CreativeModeTab.builder().withTabsBefore(MATERIALS.getId()).title(ModText.of("AYD-其他")).icon(()->ItemRegistry.item("katana",1)).displayItems((parameters,output)->{
        for(var gear:EquipmentTemplates.creative())output.accept(EquipmentItems.gear(gear));for(var material:MaterialCatalog.current().materials.values())output.accept(EquipmentItems.material(material.id(),1));for(var entry:ItemRegistry.ALL.entrySet())if(!EquipmentItems.GEAR_IDS.contains(entry.getKey())&&CurrencyRules.find(entry.getKey())==null&&!entry.getKey().equals(CurrencyRules.COLORLESS_CRYSTAL.id())&&!Set.of("crafting_material","treasure_chest","loot_jar").contains(entry.getKey())&&ProfessionItemDisplay.rarity(entry.getKey())==null&&!cn.yumis.fight.modules.professions.platform.KitchenContent.ALL_ITEM_IDS.contains(entry.getKey()))output.accept(entry.getValue().get());
        for(String definition:cn.yumis.fight.modules.economy.api.JarDefinitions.current().jars.keySet())output.accept(cn.yumis.fight.modules.economy.api.LootJarItem.create(definition,1));output.accept(FightBlock());output.accept(new ItemStack(cn.yumis.fight.modules.equipment.api.EquipmentContentTypes.HORADRIC_CUBE.get()));
    }
    ).build());
    /** 副职业产出内容的独立页签；成员与顺序由 ProfessionItemDisplay 的登记表决定。 */
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> PROFESSIONS=TABS.register("professions",()->CreativeModeTab.builder().withTabsBefore(TAB.getId()).title(ModText.of("AYD-副职业")).icon(()->ItemRegistry.item("sickle",1)).displayItems((parameters,output)->ProfessionItemDisplay.ids().stream().filter(id->!cn.yumis.fight.modules.professions.platform.KitchenContent.ALL_ITEM_IDS.contains(id)).forEach(id->output.accept(ItemRegistry.item(id,1)))).build());
    /** 烹饪栏目独立页签；食物在 ProfessionItemDisplay 登记稀有度，但只在此页签与「其他」互斥展示。 */
    public static final DeferredHolder<CreativeModeTab,CreativeModeTab> COOKING=TABS.register("cooking",()->CreativeModeTab.builder().withTabsBefore(TAB.getId()).withTabsAfter(PROFESSIONS.getId()).title(ModText.of("AYD-烹饪")).icon(()->ItemRegistry.item("cooking_pot",1)).displayItems((parameters,output)->{
        for(String id:cn.yumis.fight.modules.professions.platform.KitchenContent.ALL_ITEM_IDS){var stack=ItemRegistry.item(id,1);if(!stack.isEmpty())output.accept(stack);}
    }).build());
    private static ItemStack FightBlock(){
        return new ItemStack(cn.yumis.fight.modules.equipment.api.EquipmentContentTypes.FABRICATOR.get());
    }
    private CreativeCatalog(){
    }
}

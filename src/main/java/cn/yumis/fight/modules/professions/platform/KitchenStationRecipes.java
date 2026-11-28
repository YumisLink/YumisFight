package cn.yumis.fight.modules.professions.platform;
import java.util.*;
/** 厨房工作台配方：切菜板切割与烹饪锅烹饪；数据来源见 tools/kitchen_content.json。 */
public final class KitchenStationRecipes {
    public enum Tool{KNIFE,AXE,PICKAXE,SHOVEL,SHEARS}
    public record Output(String item,int count){}
    public record Cut(Tool tool,List<Output> outputs){}
    public record Cook(String item,int count,int time){}
    public record Juice(String item,int count,String container,int time){}
    private static final Map<String,Cut> CUTS=new LinkedHashMap<>();
    private static final Map<String,Cook> COOKS=new LinkedHashMap<>();
    private static final Map<String,Juice> JUICES=new LinkedHashMap<>();
    static{
        cut("minecraft:acacia_log",Tool.AXE,new Output("minecraft:stripped_acacia_log",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:acacia_wood",Tool.AXE,new Output("minecraft:stripped_acacia_wood",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:beef",Tool.KNIFE,new Output("yumis_dungeon_and_fight:minced_beef",2));
        cut("minecraft:birch_log",Tool.AXE,new Output("minecraft:stripped_birch_log",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:birch_wood",Tool.AXE,new Output("minecraft:stripped_birch_wood",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:cake",Tool.KNIFE,new Output("yumis_dungeon_and_fight:cake_slice",7));
        cut("minecraft:cherry_log",Tool.AXE,new Output("minecraft:stripped_cherry_log",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:cherry_wood",Tool.AXE,new Output("minecraft:stripped_cherry_wood",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:chicken",Tool.KNIFE,new Output("yumis_dungeon_and_fight:chicken_cuts",2),new Output("minecraft:bone_meal",1));
        cut("minecraft:cod",Tool.KNIFE,new Output("yumis_dungeon_and_fight:cod_slice",2),new Output("minecraft:bone_meal",1));
        cut("minecraft:cooked_chicken",Tool.KNIFE,new Output("yumis_dungeon_and_fight:cooked_chicken_cuts",2),new Output("minecraft:bone_meal",1));
        cut("minecraft:cooked_cod",Tool.KNIFE,new Output("yumis_dungeon_and_fight:cooked_cod_slice",2),new Output("minecraft:bone_meal",1));
        cut("minecraft:cooked_mutton",Tool.KNIFE,new Output("yumis_dungeon_and_fight:cooked_mutton_chops",2));
        cut("minecraft:cooked_salmon",Tool.KNIFE,new Output("yumis_dungeon_and_fight:cooked_salmon_slice",2),new Output("minecraft:bone_meal",1));
        cut("minecraft:crimson_hyphae",Tool.AXE,new Output("minecraft:stripped_crimson_hyphae",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:crimson_stem",Tool.AXE,new Output("minecraft:stripped_crimson_stem",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:dark_oak_log",Tool.AXE,new Output("minecraft:stripped_dark_oak_log",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:dark_oak_wood",Tool.AXE,new Output("minecraft:stripped_dark_oak_wood",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:jungle_log",Tool.AXE,new Output("minecraft:stripped_jungle_log",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:jungle_wood",Tool.AXE,new Output("minecraft:stripped_jungle_wood",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:mangrove_log",Tool.AXE,new Output("minecraft:stripped_mangrove_log",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:mangrove_wood",Tool.AXE,new Output("minecraft:stripped_mangrove_wood",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:mutton",Tool.KNIFE,new Output("yumis_dungeon_and_fight:mutton_chops",2));
        cut("minecraft:oak_log",Tool.AXE,new Output("minecraft:stripped_oak_log",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:oak_wood",Tool.AXE,new Output("minecraft:stripped_oak_wood",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:porkchop",Tool.KNIFE,new Output("yumis_dungeon_and_fight:bacon",2));
        cut("minecraft:pumpkin",Tool.KNIFE,new Output("yumis_dungeon_and_fight:pumpkin_slice",4));
        cut("minecraft:salmon",Tool.KNIFE,new Output("yumis_dungeon_and_fight:salmon_slice",2),new Output("minecraft:bone_meal",1));
        cut("minecraft:spruce_log",Tool.AXE,new Output("minecraft:stripped_spruce_log",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:spruce_wood",Tool.AXE,new Output("minecraft:stripped_spruce_wood",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:warped_hyphae",Tool.AXE,new Output("minecraft:stripped_warped_hyphae",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("minecraft:warped_stem",Tool.AXE,new Output("minecraft:stripped_warped_stem",1),new Output("yumis_dungeon_and_fight:tree_bark",1));
        cut("yumis_dungeon_and_fight:apple_pie",Tool.KNIFE,new Output("yumis_dungeon_and_fight:apple_pie_slice",4));
        cut("yumis_dungeon_and_fight:cabbage",Tool.KNIFE,new Output("yumis_dungeon_and_fight:cabbage_leaf",2));
        cut("yumis_dungeon_and_fight:chocolate_pie",Tool.KNIFE,new Output("yumis_dungeon_and_fight:chocolate_pie_slice",4));
        cut("yumis_dungeon_and_fight:kelp_roll",Tool.KNIFE,new Output("yumis_dungeon_and_fight:kelp_roll_slice",3));
        cut("yumis_dungeon_and_fight:rice_panicle",Tool.KNIFE,new Output("yumis_dungeon_and_fight:rice",1),new Output("yumis_dungeon_and_fight:straw",1));
        cut("yumis_dungeon_and_fight:sweet_berry_cheesecake",Tool.KNIFE,new Output("yumis_dungeon_and_fight:sweet_berry_cheesecake_slice",4));
        cut("yumis_dungeon_and_fight:wild_cabbages",Tool.KNIFE,new Output("yumis_dungeon_and_fight:cabbage_seeds",1),new Output("minecraft:yellow_dye",2));
        cut("yumis_dungeon_and_fight:wild_onions",Tool.KNIFE,new Output("yumis_dungeon_and_fight:onion",1),new Output("minecraft:magenta_dye",2),new Output("minecraft:lime_dye",1));
        cut("yumis_dungeon_and_fight:wild_rice",Tool.KNIFE,new Output("yumis_dungeon_and_fight:rice",1),new Output("yumis_dungeon_and_fight:straw",1));
        cut("yumis_dungeon_and_fight:wild_tomatoes",Tool.KNIFE,new Output("yumis_dungeon_and_fight:tomato_seeds",1),new Output("yumis_dungeon_and_fight:tomato",1),new Output("minecraft:green_dye",1));
        cut("yumis_dungeon_and_fight:beating_melons",Tool.KNIFE,new Output("yumis_dungeon_and_fight:beating_melons_slice",2));
        cut("yumis_dungeon_and_fight:chinese_pear_leaved_block",Tool.KNIFE,new Output("yumis_dungeon_and_fight:chinese_pear_leaved_slice",2));
        cut("yumis_dungeon_and_fight:golden_pure_sheep_horn_honey",Tool.KNIFE,new Output("yumis_dungeon_and_fight:golden_pure_sheep_horn_honey_slice",2));
        cut("yumis_dungeon_and_fight:ground_cucumber",Tool.KNIFE,new Output("yumis_dungeon_and_fight:ground_cucumber_slice",2));
        cut("yumis_dungeon_and_fight:holboellia_latifolia",Tool.KNIFE,new Output("yumis_dungeon_and_fight:holboellia_latifolia_slice",2));
        cut("yumis_dungeon_and_fight:huoshen_fruit",Tool.KNIFE,new Output("yumis_dungeon_and_fight:huoshen_fruit_slice",2));
        cut("yumis_dungeon_and_fight:litchi_block",Tool.KNIFE,new Output("yumis_dungeon_and_fight:litchi_slice",2));
        cut("yumis_dungeon_and_fight:mango_block",Tool.KNIFE,new Output("yumis_dungeon_and_fight:mango_slice",2));
        cut("yumis_dungeon_and_fight:peach_block",Tool.KNIFE,new Output("yumis_dungeon_and_fight:peach_slice",2));
        cut("yumis_dungeon_and_fight:pear_block",Tool.KNIFE,new Output("yumis_dungeon_and_fight:pear_slice",2));
        cut("yumis_dungeon_and_fight:pitaya",Tool.KNIFE,new Output("yumis_dungeon_and_fight:pitaya_slice",2));
        cook("minecraft:beef,minecraft:carrot,minecraft:potato",new Cook("yumis_dungeon_and_fight:beef_stew",1,200));
        cook("minecraft:beetroot,minecraft:carrot,minecraft:potato,yumis_dungeon_and_fight:cabbage",new Cook("yumis_dungeon_and_fight:vegetable_soup",1,200));
        cook("minecraft:beetroot,minecraft:carrot,yumis_dungeon_and_fight:onion,yumis_dungeon_and_fight:tomato",new Cook("yumis_dungeon_and_fight:ratatouille",1,200));
        cook("minecraft:bread,minecraft:egg,minecraft:wheat,yumis_dungeon_and_fight:blueberries,yumis_dungeon_and_fight:blueberries",new Cook("yumis_dungeon_and_fight:blueberries_barquillo",1,100));
        cook("minecraft:brown_mushroom,minecraft:carrot,minecraft:carrot,yumis_dungeon_and_fight:cabbage,yumis_dungeon_and_fight:raw_pasta",new Cook("yumis_dungeon_and_fight:vegetable_noodles",1,200));
        cook("minecraft:brown_mushroom,minecraft:carrot,minecraft:cooked_porkchop,yumis_dungeon_and_fight:chinese_pear_leaved_slice,yumis_dungeon_and_fight:chinese_pear_leaved_slice,yumis_dungeon_and_fight:glutinous_rice,yumis_dungeon_and_fight:glutinous_rice,yumis_dungeon_and_fight:glutinous_rice",new Cook("yumis_dungeon_and_fight:chinese_pear_leaved_rolls",1,100));
        cook("minecraft:brown_mushroom,minecraft:carrot,minecraft:potato,minecraft:sweet_berries,yumis_dungeon_and_fight:onion,yumis_dungeon_and_fight:rice",new Cook("yumis_dungeon_and_fight:stuffed_pumpkin_block",1,400));
        cook("minecraft:carrot,minecraft:carrot,minecraft:chicken,yumis_dungeon_and_fight:cabbage",new Cook("yumis_dungeon_and_fight:chicken_soup",1,200));
        cook("minecraft:carrot,minecraft:egg,yumis_dungeon_and_fight:onion,yumis_dungeon_and_fight:rice",new Cook("yumis_dungeon_and_fight:fried_rice",1,200));
        cook("minecraft:cod,minecraft:egg,minecraft:potato,yumis_dungeon_and_fight:tomato",new Cook("yumis_dungeon_and_fight:baked_cod_stew",1,200));
        cook("minecraft:cod,minecraft:ink_sac,yumis_dungeon_and_fight:raw_pasta,yumis_dungeon_and_fight:tomato",new Cook("yumis_dungeon_and_fight:squid_ink_pasta",1,200));
        cook("minecraft:cod,yumis_dungeon_and_fight:onion,yumis_dungeon_and_fight:tomato_sauce",new Cook("yumis_dungeon_and_fight:fish_stew",1,200));
        cook("minecraft:dried_kelp,minecraft:porkchop,yumis_dungeon_and_fight:fried_egg,yumis_dungeon_and_fight:raw_pasta",new Cook("yumis_dungeon_and_fight:noodle_soup",1,200));
        cook("minecraft:egg,minecraft:glow_berries,minecraft:milk_bucket,minecraft:sugar",new Cook("yumis_dungeon_and_fight:glow_berry_custard",1,200));
        cook("minecraft:egg,yumis_dungeon_and_fight:blueberries,yumis_dungeon_and_fight:glutinous_rice,yumis_dungeon_and_fight:pitaya,yumis_dungeon_and_fight:pitaya_slice",new Cook("yumis_dungeon_and_fight:pitaya_rice_and_vegetable_roll",1,100));
        cook("minecraft:egg,yumis_dungeon_and_fight:holboellia_latifolia_slice,yumis_dungeon_and_fight:onion,yumis_dungeon_and_fight:tomato,yumis_dungeon_and_fight:tomato_sauce",new Cook("yumis_dungeon_and_fight:onion_tomato_holboellia_latifolia",1,200));
        cook("minecraft:milk_bucket,minecraft:porkchop,yumis_dungeon_and_fight:cabbage,yumis_dungeon_and_fight:pumpkin_slice",new Cook("yumis_dungeon_and_fight:pumpkin_soup",1,200));
        cook("minecraft:mutton,yumis_dungeon_and_fight:raw_pasta,yumis_dungeon_and_fight:tomato_sauce",new Cook("yumis_dungeon_and_fight:pasta_with_mutton_chop",1,200));
        cook("minecraft:porkchop,minecraft:wheat,minecraft:wheat,yumis_dungeon_and_fight:hamimelon",new Cook("yumis_dungeon_and_fight:prosciutto_cantaloupe",1,150));
        cook("minecraft:wheat,yumis_dungeon_and_fight:fish_skin",new Cook("yumis_dungeon_and_fight:sago_soup",1,150));
        cook("yumis_dungeon_and_fight:cabbage,yumis_dungeon_and_fight:cabbage",new Cook("yumis_dungeon_and_fight:cabbage_rolls",1,100));
        cook("yumis_dungeon_and_fight:minced_beef,yumis_dungeon_and_fight:raw_pasta,yumis_dungeon_and_fight:tomato_sauce",new Cook("yumis_dungeon_and_fight:pasta_with_meatballs",1,200));
        cook("yumis_dungeon_and_fight:rice",new Cook("yumis_dungeon_and_fight:cooked_rice",1,100));
        cook("yumis_dungeon_and_fight:tomato,yumis_dungeon_and_fight:tomato",new Cook("yumis_dungeon_and_fight:tomato_sauce",1,100));
        cook("minecraft:bone,yumis_dungeon_and_fight:rice",new Cook("yumis_dungeon_and_fight:bone_broth",1,200));
        cook("minecraft:brown_mushroom,yumis_dungeon_and_fight:cooked_rice",new Cook("yumis_dungeon_and_fight:mushroom_rice",1,200));
        cook("minecraft:wheat,yumis_dungeon_and_fight:litchi_block",new Cook("yumis_dungeon_and_fight:crispy_litchi_ball",1,200));
        cook("yumis_dungeon_and_fight:cooked_rice,yumis_dungeon_and_fight:hamimelon",new Cook("yumis_dungeon_and_fight:hamimelon_sago_soup",1,200));
        cook("minecraft:cooked_chicken,yumis_dungeon_and_fight:hamimelon",new Cook("yumis_dungeon_and_fight:honey_melon_chicken_balls",1,200));
        cook("yumis_dungeon_and_fight:cooked_rice,yumis_dungeon_and_fight:litchi_block",new Cook("yumis_dungeon_and_fight:litchi_river_noodles",1,200));
        cook("minecraft:cooked_chicken,yumis_dungeon_and_fight:plum",new Cook("yumis_dungeon_and_fight:sour_plum_chicken",1,200));
        cook("minecraft:milk_bucket,minecraft:sugar",new Cook("yumis_dungeon_and_fight:stir_fried_yogurt",1,200));
        cook("minecraft:charcoal,minecraft:cooked_beef",new Cook("yumis_dungeon_and_fight:the_burnt_dish",1,200));
        juice("yumis_dungeon_and_fight:apricot,yumis_dungeon_and_fight:apricot,yumis_dungeon_and_fight:apricot",new Juice("yumis_dungeon_and_fight:apricot_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:apricot,yumis_dungeon_and_fight:apricot,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:apricot_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:beating_melons_slice,yumis_dungeon_and_fight:beating_melons_slice,yumis_dungeon_and_fight:beating_melons_slice",new Juice("yumis_dungeon_and_fight:beating_melons_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:beating_melons_slice,yumis_dungeon_and_fight:beating_melons_slice,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:beating_melons_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:blueberries,yumis_dungeon_and_fight:blueberries,yumis_dungeon_and_fight:blueberries",new Juice("yumis_dungeon_and_fight:blueberries_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:blueberries,yumis_dungeon_and_fight:blueberries,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:blueberries_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:chinese_pear_leaved_slice,yumis_dungeon_and_fight:chinese_pear_leaved_slice,yumis_dungeon_and_fight:chinese_pear_leaved_slice",new Juice("yumis_dungeon_and_fight:chinese_pear_leaved_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:chinese_pear_leaved_slice,yumis_dungeon_and_fight:chinese_pear_leaved_slice,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:chinese_pear_leaved_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:golden_pure_sheep_horn_honey_slice,yumis_dungeon_and_fight:golden_pure_sheep_horn_honey_slice,yumis_dungeon_and_fight:golden_pure_sheep_horn_honey_slice",new Juice("yumis_dungeon_and_fight:golden_pure_sheep_horn_honey_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:golden_pure_sheep_horn_honey_slice,yumis_dungeon_and_fight:golden_pure_sheep_horn_honey_slice,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:golden_pure_sheep_horn_honey_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:grape,yumis_dungeon_and_fight:grape,yumis_dungeon_and_fight:grape",new Juice("yumis_dungeon_and_fight:grape_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:grape,yumis_dungeon_and_fight:grape,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:grape_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:green_plum,yumis_dungeon_and_fight:green_plum,yumis_dungeon_and_fight:green_plum",new Juice("yumis_dungeon_and_fight:green_plum_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:green_plum,yumis_dungeon_and_fight:green_plum,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:green_plum_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:ground_cucumber_slice,yumis_dungeon_and_fight:ground_cucumber_slice,yumis_dungeon_and_fight:ground_cucumber_slice",new Juice("yumis_dungeon_and_fight:ground_cucumber_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:ground_cucumber_slice,yumis_dungeon_and_fight:ground_cucumber_slice,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:ground_cucumber_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:hamimelon,yumis_dungeon_and_fight:hamimelon,yumis_dungeon_and_fight:hamimelon",new Juice("yumis_dungeon_and_fight:hamimelon_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:hamimelon,yumis_dungeon_and_fight:hamimelon,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:hamimelon_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:holboellia_latifolia_slice,yumis_dungeon_and_fight:holboellia_latifolia_slice,yumis_dungeon_and_fight:holboellia_latifolia_slice",new Juice("yumis_dungeon_and_fight:holboellia_latifolia_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:holboellia_latifolia_slice,yumis_dungeon_and_fight:holboellia_latifolia_slice,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:holboellia_latifolia_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:huoshen_fruit_slice,yumis_dungeon_and_fight:huoshen_fruit_slice,yumis_dungeon_and_fight:huoshen_fruit_slice",new Juice("yumis_dungeon_and_fight:huoshen_fruit_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:huoshen_fruit_slice,yumis_dungeon_and_fight:huoshen_fruit_slice,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:huoshen_fruit_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:jujube,yumis_dungeon_and_fight:jujube,yumis_dungeon_and_fight:jujube",new Juice("yumis_dungeon_and_fight:jujube_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:jujube,yumis_dungeon_and_fight:jujube,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:jujube_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:litchi_slice,yumis_dungeon_and_fight:litchi_slice,yumis_dungeon_and_fight:litchi_slice",new Juice("yumis_dungeon_and_fight:litchi_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:litchi_slice,yumis_dungeon_and_fight:litchi_slice,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:litchi_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:mango_slice,yumis_dungeon_and_fight:mango_slice,yumis_dungeon_and_fight:mango_slice",new Juice("yumis_dungeon_and_fight:mango_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:mango_slice,yumis_dungeon_and_fight:mango_slice,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:mango_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:maythorn,yumis_dungeon_and_fight:maythorn,yumis_dungeon_and_fight:maythorn",new Juice("yumis_dungeon_and_fight:maythorn_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:maythorn,yumis_dungeon_and_fight:maythorn,yumis_dungeon_and_fight:milky_tea",new Juice("yumis_dungeon_and_fight:maythorn_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:milky_tea,yumis_dungeon_and_fight:peach_slice,yumis_dungeon_and_fight:peach_slice",new Juice("yumis_dungeon_and_fight:peach_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:milky_tea,yumis_dungeon_and_fight:pear_slice,yumis_dungeon_and_fight:pear_slice",new Juice("yumis_dungeon_and_fight:pear_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:milky_tea,yumis_dungeon_and_fight:pitaya_slice,yumis_dungeon_and_fight:pitaya_slice",new Juice("yumis_dungeon_and_fight:pitaya_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:milky_tea,yumis_dungeon_and_fight:plum,yumis_dungeon_and_fight:plum",new Juice("yumis_dungeon_and_fight:plum_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:milky_tea,yumis_dungeon_and_fight:red_bayberry,yumis_dungeon_and_fight:red_bayberry",new Juice("yumis_dungeon_and_fight:red_bayberry_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:milky_tea,yumis_dungeon_and_fight:september_melon,yumis_dungeon_and_fight:september_melon",new Juice("yumis_dungeon_and_fight:september_melon_milk_tea",1,"yumis_dungeon_and_fight:milk_tea_cup",200));
        juice("yumis_dungeon_and_fight:peach_slice,yumis_dungeon_and_fight:peach_slice,yumis_dungeon_and_fight:peach_slice",new Juice("yumis_dungeon_and_fight:peach_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:pear_slice,yumis_dungeon_and_fight:pear_slice,yumis_dungeon_and_fight:pear_slice",new Juice("yumis_dungeon_and_fight:pear_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:pitaya_slice,yumis_dungeon_and_fight:pitaya_slice,yumis_dungeon_and_fight:pitaya_slice",new Juice("yumis_dungeon_and_fight:pitaya_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:plum,yumis_dungeon_and_fight:plum,yumis_dungeon_and_fight:plum",new Juice("yumis_dungeon_and_fight:plum_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:red_bayberry,yumis_dungeon_and_fight:red_bayberry,yumis_dungeon_and_fight:red_bayberry",new Juice("yumis_dungeon_and_fight:red_bayberry_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
        juice("yumis_dungeon_and_fight:september_melon,yumis_dungeon_and_fight:september_melon,yumis_dungeon_and_fight:september_melon",new Juice("yumis_dungeon_and_fight:september_melon_juice",1,"yumis_dungeon_and_fight:juice_cup",200));
    }
    private KitchenStationRecipes(){}
    private static void cut(String input,Tool tool,Output... outputs){CUTS.put(input,new Cut(tool,List.of(outputs)));}
    private static void cook(String key,Cook value){COOKS.put(key,value);}
    private static void juice(String key,Juice value){JUICES.put(key,value);}
    public static Cut cut(String input){return CUTS.get(input);}
    /** 按食材多重集合查烹饪配方；顺序无关。 */
    public static Cook cook(List<String> ingredients){var sorted=new ArrayList<>(ingredients);Collections.sort(sorted);return COOKS.get(String.join(",",sorted));}
    /** 按食材多重集合查榨汁配方；顺序无关。 */
    public static Juice juice(List<String> ingredients){var sorted=new ArrayList<>(ingredients);Collections.sort(sorted);return JUICES.get(String.join(",",sorted));}
    public static int cuts(){return CUTS.size();}
    public static int cooks(){return COOKS.size();}
    public static int juices(){return JUICES.size();}
}

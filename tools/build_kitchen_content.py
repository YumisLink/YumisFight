"""烹饪内容制作源：读取 tools/kitchen_content.json，生成注册代码与资源。

清单是唯一数据源，支持多个素材来源（`sources` 中的 `assetNamespace` 对应参考工程资源命名空间）：
    python tools/build_kitchen_content.py                     # 全量生成
    python tools/build_kitchen_content.py --no-assets         # 只生成 Java
    python tools/build_kitchen_content.py --check             # 只校验贴图与清单
    python tools/build_kitchen_content.py --root fruitstack=D:/path/to/fruitstack

贴图从参考工程复制，已存在时不覆盖；模型、方块状态、配方、战利品表与语言每次重写。
"""

import argparse
import json
import re
import os
import shutil
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
PROJECT = os.path.dirname(HERE)
MANIFEST = os.path.join(HERE, "kitchen_content.json")
NS = "yumis_dungeon_and_fight"
ASSETS = os.path.join(PROJECT, "src", "main", "resources", "assets", NS)
DATA = os.path.join(PROJECT, "src", "main", "resources", "data", NS)
JAVA = os.path.join(PROJECT, "src", "main", "java", "cn", "yumis", "fight", "modules", "professions", "platform")
DEFAULT_ROOTS = {
    "farmerdelight": r"E:\mod\farmers-delight-fabric-master\farmers-delight-fabric-master",
    "fruitstack": r"E:\mod\fruitstack-1.20.4",
}
# 原始食材：不计入厨师“菜品”经验；Farmer's Delight 的明示清单。
RAW_IDS = {
    "cabbage", "tomato", "onion", "rice", "rice_panicle", "cabbage_leaf", "pumpkin_slice",
    "minced_beef", "chicken_cuts", "bacon", "cod_slice", "salmon_slice", "mutton_chops", "ham",
}
# 烹饪内容以“是否为加工成品”判定：没有下列后缀的水果/原料视为原始食材。
PRODUCT_SUFFIXES = ("_slice", "_bread", "_cookie", "_doughnut", "_pie_slice", "_cake_slice", "_popsicle",
                    "_rice_dumpling", "_soup", "_juice", "_milk_tea", "_filling", "_barquillo", "_ice_cream",
                    "_noodles", "_dumpling", "_jam", "_roll", "_ball", "_tea", "_soda")


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as handle:
        handle.write(text)


def write_json(path, value):
    write(path, json.dumps(value, ensure_ascii=False, indent=2) + "\n")


def load_manifest():
    with open(MANIFEST, encoding="utf-8") as handle:
        return json.load(handle)


def source_roots(args):
    roots = dict(DEFAULT_ROOTS)
    for item in args.root or []:
        key, _, path = item.partition("=")
        if not key or not path:
            raise SystemExit("--root 需要 key=路径")
        roots[key] = path
    return roots


def source_assets(manifest, roots, source):
    config = manifest.get("sources", {}).get(source, {})
    namespace = config.get("assetNamespace", source)
    root = roots.get(source)
    if not root:
        return None, namespace
    return os.path.join(root, "src", "main", "resources", "assets", namespace), namespace


def food_float(value):
    text = ("%.4f" % float(value)).rstrip("0").rstrip(".")
    if "." not in text:
        text += ".0"
    return text + "f"


def is_dish(row):
    if not row.get("food"):
        return False
    item_id = row["id"]
    if row.get("source", "farmerdelight") != "farmerdelight":
        return any(item_id.endswith(suffix) for suffix in PRODUCT_SUFFIXES)
    return item_id not in RAW_IDS


def dish_ids(manifest):
    return [row["id"] for row in manifest["items"] if is_dish(row)]



def _fix_block_registration(text):
    """把 BLOCKS.register 改成带 id 的 registerBlock，并把预设属性改成 UnaryOperator。"""
    pattern = re.compile(r'^(\s*public static final DeferredHolder<Block,[^>]+> \w+=)BLOCKS\.register\("(\w+)",\(\)->(.+)\);$', re.MULTILINE)

    def replace(match):
        prefix, block_id, body = match.group(1), match.group(2), match.group(3)
        helper = re.search(r'(\w+)\(\)', body)
        if not helper:
            return match.group(0)
        name = helper.group(1)
        body2 = body.replace(name + "()", "p")
        return '%sBLOCKS.registerBlock("%s",p->%s,p->%s(p));' % (prefix, block_id, body2, name)

    return pattern.sub(replace, text)


def java_content(manifest):
    items = manifest["items"]
    crops = manifest["crops"]
    plants = manifest.get("plants", [])
    saplings = manifest.get("saplings", [])
    stations = manifest.get("stations", [])
    knives = manifest.get("knives", [])
    feasts = manifest.get("feasts", [])
    buildings = manifest.get("buildings", [])
    containers = manifest.get("containers", [])
    desserts = manifest.get("desserts", [])
    juicing = manifest.get("juicing", [])
    wine_barrels = manifest.get("wine_barrels", [])
    dishes = dish_ids(manifest)
    seeds = {crop["seed"]: crop for crop in crops}

    lines = []
    lines.append("package cn.yumis.fight.modules.professions.platform;")
    lines.append("import cn.yumis.fight.platform.ItemData;")
    lines.append("import cn.yumis.fight.platform.ItemRegistry;")
    lines.append("import java.util.*;")
    lines.append("import net.minecraft.core.registries.Registries;")
    lines.append("import net.minecraft.resources.Identifier;")
    lines.append("import net.minecraft.resources.ResourceKey;")
    lines.append("import net.minecraft.world.food.FoodProperties;")
    if any(row.get("effects") for row in items):
        lines.append("import net.minecraft.core.component.DataComponents;")
    lines.append("import net.minecraft.world.item.BlockItem;")
    lines.append("import net.minecraft.world.item.Item;")
    lines.append("import net.minecraft.world.item.Items;")
    lines.append("import net.minecraft.world.item.ToolMaterial;")
    lines.append("import net.minecraft.world.item.component.Consumables;")
    lines.append("import net.minecraft.world.level.block.Block;")
    lines.append("import net.minecraft.world.level.block.BushBlock;")
    lines.append("import net.minecraft.world.level.block.HayBlock;")
    lines.append("import net.minecraft.world.level.block.RotatedPillarBlock;")
    lines.append("import net.minecraft.world.level.block.SaplingBlock;")
    lines.append("import net.minecraft.world.level.block.SoundType;")
    lines.append("import net.minecraft.world.level.block.entity.BlockEntityType;")
    lines.append("import net.minecraft.world.level.block.grower.TreeGrower;")
    lines.append("import net.minecraft.world.level.block.state.BlockBehaviour;")
    lines.append("import net.minecraft.world.level.material.MapColor;")
    lines.append("import net.minecraft.world.level.material.PushReaction;")
    lines.append("import net.neoforged.bus.api.IEventBus;")
    lines.append("import net.neoforged.neoforge.registries.DeferredHolder;")
    lines.append("import net.neoforged.neoforge.registries.DeferredRegister;")
    lines.append("")
    lines.append("/** 烹饪第一批：作物、树苗、野生植物、食材、食物与饮品。数据与配方来源见 tools/kitchen_content.json。 */")
    lines.append("public final class KitchenContent {")
    lines.append("    private KitchenContent(){}")
    lines.append('    public static final String NS_PREFIX=ItemData.NS+":";')
    lines.append("    public static final DeferredRegister.Blocks BLOCKS=DeferredRegister.createBlocks(ItemData.NS);")
    if stations or containers:
        lines.append("    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES=DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE,ItemData.NS);")
    lines.append("    /** 树苗长成的树：第一批统一用原版橡树，果树木套在后续批次替换。 */")
    lines.append("    private static final TreeGrower SAPLING_TREE=new TreeGrower(\"ydnf_fruit\",Optional.empty(),Optional.of(ResourceKey.create(Registries.CONFIGURED_FEATURE,Identifier.withDefaultNamespace(\"oak\"))),Optional.empty());")
    lines.append("    /** 熟食与菜品：制作、熔炼与烹饪计厨师经验。 */")
    lines.append("    public static final Set<String> DISH_IDS=Set.of(")
    for index in range(0, len(dishes), 6):
        chunk = ",".join('"%s"' % value for value in dishes[index:index + 6])
        tail = "," if index + 6 < len(dishes) else ""
        lines.append("        " + chunk + tail)
    lines.append("    );")
    if plants:
        lines.append("    /** 野生植物：破坏时计入草药（采集）经验。 */")
        lines.append("    public static final Set<String> WILD_IDS=Set.of(%s);"
                     % ",".join('"%s"' % plant["id"] for plant in plants))
    lines.append("    private static FoodProperties food(int nutrition,float saturation,boolean always){var builder=new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation);if(always)builder.alwaysEdible();return builder.build();}")

    kitchen_ids = [row["id"] for row in items]
    kitchen_ids += [row["id"] for row in stations]
    kitchen_ids += [row["id"] for row in knives]
    kitchen_ids += [row["id"] for row in buildings]
    kitchen_ids += [row["id"] for row in containers]
    kitchen_ids += [row["id"] for row in desserts]
    kitchen_ids += [row["id"] for row in feasts]
    kitchen_ids += [crop["seed"] for crop in crops]
    kitchen_ids += [row["id"] for row in plants]
    kitchen_ids += [row["id"] for row in saplings]
    seen_ids = []
    for item_id in kitchen_ids:
        if item_id not in seen_ids:
            seen_ids.append(item_id)
    lines.append("    /** 烹饪创造栏的物品清单。 */")
    lines.append("    public static final List<String> ALL_ITEM_IDS=java.util.List.of(%s);" % ",".join('"%s"' % item_id for item_id in seen_ids))
    food_ids = [row["id"] for row in manifest["items"] if row.get("food")]
    lines.append("    /** 烹饪食物清单（副职业稀有度登记用）。 */")
    lines.append("    public static final List<String> ALL_FOOD_IDS=java.util.List.of(%s);" % ",".join('"%s"' % item_id for item_id in food_ids))
    feast_ids = [row["id"] for row in manifest.get("feasts", []) if row.get("kind") == "feast"]
    cake_ids = [row["id"] for row in manifest.get("desserts", []) if row.get("kind") == "cake"]
    lines.append("    /** 大餐拼盘方块清单（神话稀有度）。 */")
    lines.append("    public static final List<String> ALL_FEAST_IDS=java.util.List.of(%s);" % ",".join('"%s"' % item_id for item_id in feast_ids))
    lines.append("    /** 蛋糕方块清单（神话稀有度）。 */")
    lines.append("    public static final List<String> ALL_CAKE_IDS=java.util.List.of(%s);" % ",".join('"%s"' % item_id for item_id in cake_ids))
    satisfied_food_ids = [row["id"] for row in manifest["items"] if row.get("satisfied")]
    cake_slice_ids = [row["id"] + "_slice" for row in manifest.get("desserts", []) if row.get("kind") == "cake"]
    lines.append("    /** 心满意足菜品清单（神话稀有度）。 */")
    lines.append("    public static final List<String> ALL_SATISFIED_FOOD_IDS=java.util.List.of(%s);" % ",".join('"%s"' % item_id for item_id in satisfied_food_ids))
    lines.append("    /** 蛋糕切片产物（神话稀有度）。 */")
    lines.append("    public static final List<String> ALL_CAKE_SLICE_IDS=java.util.List.of(%s);" % ",".join('"%s"' % item_id for item_id in cake_slice_ids))
    lines.append("    private static BlockBehaviour.Properties crop(BlockBehaviour.Properties p){return p.noCollision().randomTicks().instabreak().sound(SoundType.CROP).noOcclusion().mapColor(MapColor.PLANT).pushReaction(PushReaction.DESTROY);}")
    lines.append("    private static BlockBehaviour.Properties plant(BlockBehaviour.Properties p){return p.noCollision().instabreak().sound(SoundType.GRASS).noOcclusion().mapColor(MapColor.PLANT).offsetType(BlockBehaviour.OffsetType.XZ).pushReaction(PushReaction.DESTROY);}")
    lines.append("    private static BlockBehaviour.Properties sapling(BlockBehaviour.Properties p){return p.noCollision().randomTicks().instabreak().sound(SoundType.GRASS).noOcclusion().mapColor(MapColor.PLANT).pushReaction(PushReaction.DESTROY);}")
    if stations:
        lines.append("    private static BlockBehaviour.Properties station(BlockBehaviour.Properties p){return p.noOcclusion().strength(2f,3f).sound(SoundType.WOOD).mapColor(MapColor.WOOD);}")
    if feasts:
        lines.append("    private static BlockBehaviour.Properties pie(BlockBehaviour.Properties p){return p.noOcclusion().strength(.5f).sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY);}")
        lines.append("    private static BlockBehaviour.Properties feast(BlockBehaviour.Properties p){return p.noOcclusion().strength(.5f).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY);}")
    if desserts:
        lines.append("    private static BlockBehaviour.Properties cake(BlockBehaviour.Properties p){return p.noOcclusion().strength(.5f).sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY);}")
    lines.append("")
    for crop in crops:
        if crop.get("double"):
            lines.append('    public static final DeferredHolder<Block,KitchenDoubleCropBlock> %s=BLOCKS.register("%s",()->new KitchenDoubleCropBlock(crop()));' % (crop["id"].upper(), crop["id"]))
            continue
        kind = "Eight" if crop["stages"] == 8 else "Four"
        field = crop["id"].upper()
        lines.append('    public static final DeferredHolder<Block,KitchenCropBlock.%s> %s=BLOCKS.register("%s",()->new KitchenCropBlock.%s(crop(),"%s"));'
                     % (kind, field, crop["id"], kind, crop["seed"]))
    for plant in plants:
        lines.append('    public static final DeferredHolder<Block,BushBlock> %s=BLOCKS.register("%s",()->new BushBlock(plant()));'
                     % (plant["id"].upper(), plant["id"]))
    for sapling in saplings:
        if sapling.get("tree"):
            lines.append('    public static final DeferredHolder<Block,KitchenFruitSaplingBlock> %s=BLOCKS.register("%s",()->new KitchenFruitSaplingBlock(sapling(),"%s","%s"));'
                         % (sapling["id"].upper(), sapling["id"], sapling["tree"], sapling.get("fruit", sapling["tree"])))
        else:
            lines.append('    public static final DeferredHolder<Block,SaplingBlock> %s=BLOCKS.register("%s",()->new SaplingBlock(SAPLING_TREE,sapling()));'
                         % (sapling["id"].upper(), sapling["id"]))
    for station in stations:
        if station["kind"] == "cutting_board":
            lines.append('    /** 切菜板：放上食材后用手持工具切割，产物右键取走。 */')
            lines.append('    public static final DeferredHolder<Block,KitchenCuttingBoardBlock> CUTTING_BOARD=BLOCKS.register("cutting_board",()->new KitchenCuttingBoardBlock(station()));')
            lines.append('    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<KitchenCuttingBoardBlockEntity>> CUTTING_BOARD_BE=BLOCK_ENTITIES.register("cutting_board",()->new BlockEntityType<>(KitchenCuttingBoardBlockEntity::new,Set.of(CUTTING_BOARD.get())));')
        elif station["kind"] == "cooking_pot":
            lines.append('    /** 烹饪锅：锅底有热源时自动烹饪锅里的食材。 */')
            lines.append('    public static final DeferredHolder<Block,KitchenCookingPotBlock> COOKING_POT=BLOCKS.register("cooking_pot",()->new KitchenCookingPotBlock(station()));')
            lines.append('    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<KitchenCookingPotBlockEntity>> COOKING_POT_BE=BLOCK_ENTITIES.register("cooking_pot",()->new BlockEntityType<>(KitchenCookingPotBlockEntity::new,Set.of(COOKING_POT.get())));')
        elif station["kind"] == "juicer":
            lines.append('    /** 榨汁机：水果与对应饮料杯凑齐配方后自动榨汁。 */')
            juice_containers=sorted({entry["container"] for entry in juicing})
            lines.append('    public static final Set<String> JUICER_CONTAINERS=Set.of(%s);' % ",".join('"%s"' % container for container in juice_containers))
            lines.append('    public static final DeferredHolder<Block,KitchenJuicerBlock> JUICER=BLOCKS.register("juicer",()->new KitchenJuicerBlock(station()));')
            lines.append('    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<KitchenJuicerBlockEntity>> JUICER_BE=BLOCK_ENTITIES.register("juicer",()->new BlockEntityType<>(KitchenJuicerBlockEntity::new,Set.of(JUICER.get())));')
        elif station["kind"] == "skillet":
            field = station["id"].upper()
            lines.append('    /** 煎锅类：放在热源上烹饪最多两份食材。 */')
            lines.append('    public static final DeferredHolder<Block,KitchenSkilletBlock> %s=BLOCKS.register("%s",()->new KitchenSkilletBlock(station()));' % (field, station["id"]))
            lines.append('    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<KitchenSkilletBlockEntity>> %s_BE=BLOCK_ENTITIES.register("%s",()->new BlockEntityType<>(KitchenSkilletBlockEntity::new,Set.of(%s.get())));' % (field, station["id"], field))
    for feast in feasts:
        field = feast["id"].upper()
        if feast["kind"] == "pie":
            lines.append('    /** 派：四块切片。 */')
            lines.append('    public static final DeferredHolder<Block,KitchenPieBlock> %s=BLOCKS.register("%s",()->new KitchenPieBlock(pie(),"%s"));'
                         % (field, feast["id"], feast["slice"]))
        else:
            kind = "Nine" if feast["servings"] >= 9 else "Five"
            lines.append('    /** 宴席：按份取餐。 */')
            lines.append('    public static final DeferredHolder<Block,KitchenFeastBlock.%s> %s=BLOCKS.register("%s",()->new KitchenFeastBlock.%s(feast(),"%s"));'
                         % (kind, field, feast["id"], kind, feast["food"]))
    if buildings:
        lines.append("    private static BlockBehaviour.Properties building(BlockBehaviour.Properties p){return p.randomTicks().strength(1.8f,3f).sound(SoundType.WOOD).mapColor(MapColor.WOOD);}")
    if any(building["kind"] == "leaves" for building in buildings):
        lines.append("    private static BlockBehaviour.Properties leaves(BlockBehaviour.Properties p){return p.strength(.2f).sound(SoundType.GRASS).noOcclusion().mapColor(MapColor.PLANT).pushReaction(PushReaction.DESTROY);}")
    if any(building["kind"] == "fruit_cluster" for building in buildings):
        lines.append("    private static BlockBehaviour.Properties cluster(BlockBehaviour.Properties p){return p.noCollision().instabreak().sound(SoundType.GRASS).noOcclusion().mapColor(MapColor.PLANT).pushReaction(PushReaction.DESTROY);}")
    if any(building["kind"] == "jam" for building in buildings):
        lines.append("    private static BlockBehaviour.Properties jam(BlockBehaviour.Properties p){return p.noOcclusion().strength(.3f).sound(SoundType.GLASS).pushReaction(PushReaction.DESTROY);}")
    if any(building["kind"] == "fruit_plate" for building in buildings):
        lines.append("    private static BlockBehaviour.Properties plate(BlockBehaviour.Properties p){return p.noOcclusion().strength(.5f).sound(SoundType.WOOD).pushReaction(PushReaction.DESTROY);}")
    if containers:
        lines.append("    private static BlockBehaviour.Properties container(BlockBehaviour.Properties p){return p.strength(2f,3f).sound(SoundType.WOOD).mapColor(MapColor.WOOD);}")
    for building in buildings:
        field = building["id"].upper()
        kind = building["kind"]
        if kind == "cube":
            call = "new Block(building())"
            holder = "Block"
        elif kind == "hay":
            call = "new HayBlock(building())"
            holder = "HayBlock"
        elif kind == "facing":
            call = "new KitchenFacingBlock(building())"
            holder = "KitchenFacingBlock"
        elif kind == "thin":
            call = "new KitchenThinBlock(building())"
            holder = "KitchenThinBlock"
        elif kind == "rope":
            call = "new KitchenRopeBlock(building())"
            holder = "KitchenRopeBlock"
        elif kind == "tatami":
            call = "new KitchenTatamiBlock(building())"
            holder = "KitchenTatamiBlock"
        elif kind == "tatami_half":
            call = "new KitchenTatamiHalfMatBlock(building())"
            holder = "KitchenTatamiHalfMatBlock"
        elif kind == "tatami_mat":
            call = "new KitchenTatamiMatBlock(building())"
            holder = "KitchenTatamiMatBlock"
        elif kind == "compost":
            call = "new KitchenOrganicCompostBlock(building())"
            holder = "KitchenOrganicCompostBlock"
        elif kind == "rich_soil":
            call = "new KitchenRichSoilBlock(building())"
            holder = "KitchenRichSoilBlock"
        elif kind == "rich_soil_farmland":
            call = "new KitchenRichSoilFarmlandBlock(building())"
            holder = "KitchenRichSoilFarmlandBlock"
        elif kind == "stove":
            call = "new KitchenStoveBlock(building())"
            holder = "KitchenStoveBlock"
        elif kind == "jam":
            call = 'new KitchenJamBlock(jam(),"%s","%s")' % (building["bread"], building.get("doughnut", ""))
            holder = "KitchenJamBlock"
        elif kind == "leaves":
            call = "new Block(leaves())"
            holder = "Block"
        elif kind == "fruit_cluster":
            call = "new KitchenFruitClusterBlock(cluster())"
            holder = "KitchenFruitClusterBlock"
        elif kind == "fruit_plate":
            variant = "ZeroBased" if building.get("servings_min", 1) == 0 else "Three"
            call = 'new KitchenFruitPlateBlock.%s(plate(),"%s")' % (variant, building["slice"])
            holder = "KitchenFruitPlateBlock.%s" % variant
        elif kind == "pillar":
            call = "new RotatedPillarBlock(building())"
            holder = "RotatedPillarBlock"
        elif kind == "popsicle_machine":
            lines.append('    /** 果汁 → 冰棍。 */')
            item_ids = {row["id"] for row in items}
            pairs = []
            for item_id in sorted(item_ids):
                if not item_id.endswith("_popsicle"):
                    continue
                juice = item_id[:-len("_popsicle")] + "_juice"
                if juice in item_ids:
                    pairs.append('java.util.Map.entry("%s:%s","%s:%s")' % (NS, juice, NS, item_id))
            lines.append("    public static final java.util.Map<String,String> POPSICLE_JUICES=java.util.Map.ofEntries(%s);" % ",".join(pairs))
            lines.append('    public static final DeferredHolder<Block,KitchenPopsicleMachineBlock> POPSICLE_MACHINE=BLOCKS.register("%s",()->new KitchenPopsicleMachineBlock(container()));' % building["id"])
            lines.append('    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<KitchenPopsicleMachineBlockEntity>> POPSICLE_MACHINE_BE=BLOCK_ENTITIES.register("%s",()->new BlockEntityType<>(KitchenPopsicleMachineBlockEntity::new,Set.of(POPSICLE_MACHINE.get())));' % building["id"])
            continue
        elif kind == "wine_barrel":
            call = "new KitchenWineBarrelBlock(container())"
            holder = "KitchenWineBarrelBlock"
        else:
            call = "new KitchenSafetyNetBlock(building())"
            holder = "KitchenSafetyNetBlock"
        lines.append('    public static final DeferredHolder<Block,%s> %s=BLOCKS.register("%s",()->%s);'
                     % (holder, field, building["id"], call))
    if any(building["kind"] == "wine_barrel" for building in buildings):
        lines.append('    public static final String CANN_ITEM="%s:cann";' % NS)
        fruit_ids = {row["id"] for row in items}
        block_ids = {row["id"] for section in ("buildings", "containers", "desserts", "feasts", "stations")
                     for row in manifest.get(section, [])}
        families = sorted({row["texture"][:-5] for row in items if row.get("texture", "").endswith("_wine")})
        family_inputs = {}
        for family in families:
            if family in fruit_ids:
                family_inputs[family] = family
            elif family + "_block" in block_ids:
                family_inputs[family] = family + "_block"
            elif family in block_ids:
                family_inputs[family] = family
        entries = ['java.util.Map.entry("%s:%s","%s")' % (NS, input_id, family)
                   for family, input_id in family_inputs.items()]
        lines.append("    /** 可陈酿的水果：物品 id → 果酒家族前缀。 */")
        lines.append("    public static final java.util.Map<String,String> WINE_FRUITS=java.util.Map.ofEntries(%s);" % ",".join(entries))
        lines.append('    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<KitchenWineBarrelBlockEntity>> WINE_BARREL_BE=BLOCK_ENTITIES.register("wine_barrel",()->new BlockEntityType<>(KitchenWineBarrelBlockEntity::new,Set.of(WINE_BARREL.get())));')
    for container in containers:
        field = container["id"].upper()
        klass = "KitchenCabinetBlock" if container["kind"] == "cabinet" else "KitchenBasketBlock"
        lines.append('    public static final DeferredHolder<Block,%s> %s=BLOCKS.register("%s",()->new %s(container()));'
                     % (klass, field, container["id"], klass))
    if containers:
        lines.append('    /** 橱柜与篮子的共用容器方块实体。 */')
        lines.append('    public static final DeferredHolder<BlockEntityType<?>,BlockEntityType<KitchenContainerBlockEntity>> CONTAINER_BE=BLOCK_ENTITIES.register("kitchen_container",()->new BlockEntityType<>(KitchenContainerBlockEntity::new,Set.<Block>of(%s)));'
                     % ",".join("%s.get()" % container["id"].upper() for container in containers))
    for dessert in desserts:
        field = dessert["id"].upper()
        if dessert["kind"] == "pie":
            lines.append('    public static final DeferredHolder<Block,KitchenPieBlock> %s=BLOCKS.register("%s",()->new KitchenPieBlock(pie(),"%s"));'
                         % (field, dessert["id"], dessert["slice"]))
        else:
            variant = "Seven" if dessert["bites"] >= 6 else "Four"
            satisfied = '"cake"' if dessert.get("kind") == "cake" else "null"
            lines.append('    public static final DeferredHolder<Block,KitchenCakeBlock.%s> %s=BLOCKS.register("%s",()->new KitchenCakeBlock.%s(cake(),%s));'
                         % (variant, field, dessert["id"], variant, satisfied))
    lines.append("")
    lines.append("    public static void register(IEventBus bus){")
    lines.append("        BLOCKS.register(bus);")
    if stations:
        lines.append("        BLOCK_ENTITIES.register(bus);")
    lines.append("        // 种子与方块物品")
    food_by_id = {row["id"]: row.get("food") for row in items}
    effects_by_id = {row["id"]: row.get("effects") for row in items}

    def comfort_ticks(item_id):
        for effect in effects_by_id.get(item_id) or []:
            if effect.get("id") == "comfort":
                return int(effect.get("duration", 600))
        return 0

    for crop in crops:
        seed_id = crop["seed"]
        food = food_by_id.get(seed_id)
        props = ""
        if food:
            props = ".food(food(%d,%s,%s))" % (food["nutrition"], food_float(food["saturation"]), "true" if food.get("always") else "false")
        lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",p->new BlockItem(%s.get(),p%s)));'
                     % (seed_id, seed_id, crop["id"].upper(), props))
    for plant in plants:
        lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",p->new BlockItem(%s.get(),p)));'
                     % (plant["id"], plant["id"], plant["id"].upper()))
    for sapling in saplings:
        lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",p->new BlockItem(%s.get(),p)));'
                     % (sapling["id"], sapling["id"], sapling["id"].upper()))
    lines.append("        // 食材、食物与饮品")
    for row in items:
        if row["id"] in seeds or row.get("kind") == "knife":
            continue
        food = row.get("food")
        if not food:
            lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",Item::new));' % (row["id"], row["id"]))
            continue
        value = "food(%d,%s,%s)" % (food["nutrition"], food_float(food["saturation"]), "true" if food.get("always") else "false")
        extra = ".component(DataComponents.CONSUMABLE,KitchenEffects.comfortFood(%d))" % comfort_ticks(row["id"]) if comfort_ticks(row["id"]) > 0 else ""
        satisfied_buff = "satisfied_" + row["satisfied"] if row.get("satisfied") else None
        if satisfied_buff is None and row["id"].endswith("_cake_slice"):
            satisfied_buff = "satisfied_cake"
        if row["id"].startswith("best_") and row.get("container") == "cann":
            call = "p->new KitchenBestWineItem(p.stacksTo(16))"
            lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",%s));' % (row["id"], row["id"], call))
            continue
        if row.get("container") == "bowl":
            call = "p->new Item(p.stacksTo(16).food(%s).usingConvertsTo(Items.BOWL)%s)" % (value, extra)
        elif row.get("container") in ("bottle", "juice_cup", "cann", "milk_tea_cup"):
            call = "p->new Item(p.stacksTo(16).food(%s,Consumables.DEFAULT_DRINK).usingConvertsTo(Items.GLASS_BOTTLE)%s)" % (value, extra)
        else:
            call = "p->new Item(p.food(%s)%s)" % (value, extra)
        if satisfied_buff is not None:
            call = call.replace("new Item(", "new KitchenSatisfiedFoodItem(", 1)
            call = call[:-1] + ',"%s")' % satisfied_buff
        lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",%s));' % (row["id"], row["id"], call))
    if knives:
        lines.append("        // 刀具：伤害与攻速沿用原始模组的刀面板")
        for knife in knives:
            lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",p->new KitchenKnifeItem(p.sword(ToolMaterial.%s,0.5f,-1.8f))));'
                         % (knife["id"], knife["id"], knife["material"]))
    if stations:
        lines.append("        // 厨具与工作台")
        for station in stations:
            lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",p->new BlockItem(%s.get(),p)));'
                         % (station["id"], station["id"], station["id"].upper()))
    if feasts:
        lines.append("        // 派与宴席方块")
        for feast in feasts:
            lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",p->new BlockItem(%s.get(),p)));'
                         % (feast["id"], feast["id"], feast["id"].upper()))
    if buildings:
        lines.append("        // 建筑与容器方块")
        for building in buildings:
            lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",p->new BlockItem(%s.get(),p)));'
                         % (building["id"], building["id"], building["id"].upper()))
    if containers:
        lines.append("        // 橱柜与篮子")
        for container in containers:
            lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",p->new BlockItem(%s.get(),p)));'
                         % (container["id"], container["id"], container["id"].upper()))
    if desserts:
        lines.append("        // 蛋糕与派")
        for dessert in desserts:
            lines.append('        ItemRegistry.ALL.put("%s",ItemRegistry.ITEMS.registerItem("%s",p->new BlockItem(%s.get(),p)));'
                         % (dessert["id"], dessert["id"], dessert["id"].upper()))
    lines.append("    }")
    lines.append("}")
    return "\n".join(lines) + "\n"


def station_recipes(manifest):
    cuts = manifest.get("cutting", [])
    cooking = manifest.get("cooking", [])
    juicing = manifest.get("juicing", [])
    wine_barrels = manifest.get("wine_barrels", [])
    lines = []
    lines.append("package cn.yumis.fight.modules.professions.platform;")
    lines.append("import java.util.*;")
    lines.append("/** 厨房工作台配方：切菜板切割与烹饪锅烹饪；数据来源见 tools/kitchen_content.json。 */")
    lines.append("public final class KitchenStationRecipes {")
    lines.append("    public enum Tool{KNIFE,AXE,PICKAXE,SHOVEL,SHEARS}")
    lines.append("    public record Output(String item,int count){}")
    lines.append("    public record Cut(Tool tool,List<Output> outputs){}")
    lines.append("    public record Cook(String item,int count,int time){}")
    lines.append("    public record Juice(String item,int count,String container,int time){}")
    lines.append("    private static final Map<String,Cut> CUTS=new LinkedHashMap<>();")
    lines.append("    private static final Map<String,Cook> COOKS=new LinkedHashMap<>();")
    lines.append("    private static final Map<String,Juice> JUICES=new LinkedHashMap<>();")
    lines.append("    static{")
    for cut in cuts:
        outputs = ",".join('new Output("%s",%d)' % (out["id"], out["count"]) for out in cut["outputs"])
        lines.append('        cut("%s",Tool.%s,%s);' % (cut["input"], cut["tool"], outputs))
    for recipe in cooking:
        lines.append('        cook("%s",new Cook("%s",%d,%d));'
                     % (recipe["key"], recipe["result"]["id"], recipe["result"]["count"], recipe["time"]))
    for recipe in juicing:
        lines.append('        juice("%s",new Juice("%s",%d,"%s",%d));'
                     % (recipe["key"], recipe["result"]["id"], recipe["result"]["count"], recipe["container"],
                        recipe["time"]))
    lines.append("    }")
    lines.append("    private KitchenStationRecipes(){}")
    lines.append("    private static void cut(String input,Tool tool,Output... outputs){CUTS.put(input,new Cut(tool,List.of(outputs)));}")
    lines.append("    private static void cook(String key,Cook value){COOKS.put(key,value);}")
    lines.append("    private static void juice(String key,Juice value){JUICES.put(key,value);}")
    lines.append("    public static Cut cut(String input){return CUTS.get(input);}")
    lines.append("    /** 按食材多重集合查烹饪配方；顺序无关。 */")
    lines.append("    public static Cook cook(List<String> ingredients){var sorted=new ArrayList<>(ingredients);Collections.sort(sorted);return COOKS.get(String.join(\",\",sorted));}")
    lines.append("    /** 按食材多重集合查榨汁配方；顺序无关。 */")
    lines.append("    public static Juice juice(List<String> ingredients){var sorted=new ArrayList<>(ingredients);Collections.sort(sorted);return JUICES.get(String.join(\",\",sorted));}")
    lines.append("    public static int cuts(){return CUTS.size();}")
    lines.append("    public static int cooks(){return COOKS.size();}")
    lines.append("    public static int juices(){return JUICES.size();}")
    lines.append("}")
    write(os.path.join(JAVA, "KitchenStationRecipes.java"), "\n".join(lines) + "\n")


def _remap_ns(value, namespace):
    if isinstance(value, str):
        return NS + value[len(namespace):] if value.startswith(namespace + ":") else value
    if isinstance(value, list):
        return [_remap_ns(item, namespace) for item in value]
    if isinstance(value, dict):
        return {key: _remap_ns(item, namespace) for key, item in value.items()}
    return value


def _collect_models(node, found):
    if isinstance(node, dict):
        model = node.get("model")
        if isinstance(model, str):
            found.add(model.split(":", 1)[-1])
        for value in node.values():
            _collect_models(value, found)
    elif isinstance(node, list):
        for value in node:
            _collect_models(value, found)


def _copy_model(source, model_path, copy_textures, missing, seen):
    base, namespace = source
    if model_path in seen:
        return
    seen.add(model_path)
    path = os.path.join(base, "models", model_path + ".json")
    if not os.path.exists(path):
        missing.append("model " + model_path)
        return
    with open(path, encoding="utf-8") as handle:
        data = json.load(handle)
    parent = data.get("parent")
    if isinstance(parent, str) and parent.startswith(namespace + ":"):
        child = parent.split(":", 1)[1]
        data["parent"] = NS + ":" + child
        _copy_model(source, child, copy_textures, missing, seen)
    textures = data.get("textures", {})
    for key, texture in list(textures.items()):
        if isinstance(texture, str) and texture.startswith(namespace + ":"):
            name = texture.split(":", 1)[1]
            textures[key] = NS + ":" + name
            folder, _, file = name.partition("/")
            if not folder or not file:
                continue
            source_png = os.path.join(base, "textures", folder, file + ".png")
            if not os.path.exists(source_png):
                if key == "particle":
                    existing = [value for other, value in textures.items() if other != key and isinstance(value, str)]
                    if existing:
                        textures[key] = existing[0]
                    else:
                        del textures[key]
                    continue
                missing.append(name)
                continue
            target = os.path.join(ASSETS, "textures", folder, file + ".png")
            if copy_textures and not os.path.exists(target):
                os.makedirs(os.path.dirname(target), exist_ok=True)
                shutil.copyfile(source_png, target)
    textures = data.get("textures", {})
    texture_keys = [key for key in textures if key != "particle"]
    fallback = "#" + texture_keys[0] if texture_keys else None
    if fallback is not None:
        for element in data.get("elements", []):
            for face in element.get("faces", {}).values():
                if face.get("texture") == "#missing":
                    face["texture"] = fallback

    write_json(os.path.join(ASSETS, "models", model_path + ".json"), data)


def assets(manifest, roots, copy_textures):
    missing = []

    def copy(source, name, kind, target_dir):
        """kind: item|block，必要时回退到另一种贴图目录。"""
        base, namespace = source
        if base is None:
            return False
        for folder in ((kind, "item", "block") if kind == "item" else ("block", "item")):
            candidate = os.path.join(base, "textures", folder, name + ".png")
            if os.path.exists(candidate):
                target = os.path.join(target_dir, name + ".png")
                if copy_textures and not os.path.exists(target):
                    os.makedirs(target_dir, exist_ok=True)
                    shutil.copyfile(candidate, target)
                return True
        missing.append(name)
        return False

    our_item = os.path.join(ASSETS, "textures", "item")
    our_block = os.path.join(ASSETS, "textures", "block")
    seeds = {crop["seed"] for crop in manifest["crops"]}
    sources = {key: source_assets(manifest, roots, key) for key in manifest.get("sources", {})}

    for row in manifest["items"]:
        item_id = row["id"]
        if item_id in seeds:
            continue
        source = sources[row.get("source", "farmerdelight")]
        texture = row.get("texture", item_id)
        copy(source, texture, "item", our_item)
        write_json(os.path.join(ASSETS, "items", item_id + ".json"),
                   {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, item_id)}})
        write_json(os.path.join(ASSETS, "models", "item", item_id + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/%s" % (NS, texture)}})

    for crop in manifest["crops"]:
        source = sources[crop.get("source", "farmerdelight")]
        crop_id = crop["id"]
        if crop.get("double"):
            state_source = os.path.join(source[0], "blockstates", crop_id + ".json")
            with open(state_source, encoding="utf-8") as handle:
                state = json.load(handle)
            write_json(os.path.join(ASSETS, "blockstates", crop_id + ".json"), _remap_ns(state, source[1]))
            models = set()
            _collect_models(state, models)
            for model in sorted(models):
                _copy_model(source, model, copy_textures, missing, set())
            seed = crop["seed"]
            copy(source, seed, "item", our_item)
            write_json(os.path.join(ASSETS, "items", seed + ".json"),
                       {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, seed)}})
            write_json(os.path.join(ASSETS, "models", "item", seed + ".json"),
                       {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/%s" % (NS, seed)}})
            continue
        variants = {}
        for stage in range(crop["stages"]):
            texture = "%s%d" % (crop["texture"], stage)
            copy(source, texture, "block", our_block)
            variants["age=%d" % stage] = {"model": "%s:block/%s_stage%d" % (NS, crop_id, stage)}
            write_json(os.path.join(ASSETS, "models", "block", "%s_stage%d.json" % (crop_id, stage)),
                       {"parent": "minecraft:block/crop", "textures": {"crop": "%s:block/%s" % (NS, texture)}})
        write_json(os.path.join(ASSETS, "blockstates", crop_id + ".json"), {"variants": variants})
        seed = crop["seed"]
        copy(source, seed, "item", our_item)
        write_json(os.path.join(ASSETS, "items", seed + ".json"),
                   {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, seed)}})
        write_json(os.path.join(ASSETS, "models", "item", seed + ".json"),
                   {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/%s" % (NS, seed)}})

    for plant in manifest.get("plants", []):
        source = sources[plant.get("source", "farmerdelight")]
        plant_id = plant["id"]
        texture = plant.get("texture", plant_id)
        copy(source, texture, "block", our_block)
        write_json(os.path.join(ASSETS, "models", "block", plant_id + ".json"),
                   {"parent": "minecraft:block/cross", "textures": {"cross": "%s:block/%s" % (NS, texture)}})
        write_json(os.path.join(ASSETS, "blockstates", plant_id + ".json"),
                   {"variants": {"": {"model": "%s:block/%s" % (NS, plant_id)}}})
        write_json(os.path.join(ASSETS, "items", plant_id + ".json"),
                   {"model": {"type": "minecraft:model", "model": "%s:block/%s" % (NS, plant_id)}})

    for sapling in manifest.get("saplings", []):
        source = sources[sapling.get("source", "farmerdelight")]
        sapling_id = sapling["id"]
        texture = sapling.get("texture", sapling_id)
        copy(source, texture, "block", our_block)
        write_json(os.path.join(ASSETS, "models", "block", sapling_id + ".json"),
                   {"parent": "minecraft:block/cross", "textures": {"cross": "%s:block/%s" % (NS, texture)}})
        write_json(os.path.join(ASSETS, "blockstates", sapling_id + ".json"),
                   {"variants": {"": {"model": "%s:block/%s" % (NS, sapling_id)}}})
        write_json(os.path.join(ASSETS, "items", sapling_id + ".json"),
                   {"model": {"type": "minecraft:model", "model": "%s:block/%s" % (NS, sapling_id)}})

    for knife in manifest.get("knives", []):
        source = sources[knife.get("source", "farmerdelight")]
        knife_id = knife["id"]
        copy(source, knife_id, "item", our_item)
        write_json(os.path.join(ASSETS, "items", knife_id + ".json"),
                   {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, knife_id)}})
        write_json(os.path.join(ASSETS, "models", "item", knife_id + ".json"),
                   {"parent": "minecraft:item/handheld", "textures": {"layer0": "%s:item/%s" % (NS, knife_id)}})

    for station in manifest.get("stations", []):
        station_source = station.get("source", "farmerdelight")
        source = sources[station_source]
        station_id = station["id"]
        base, namespace = source
        if station["kind"] == "skillet" and station_source == "fruitstack":
            _copy_model(source, "block/frying_pan", copy_textures, missing, set())
            rotations = {"north": 180, "east": 270, "south": 0, "west": 90}
            variants = {"facing=%s,support=%s" % (facing, support): {"model": "%s:block/frying_pan" % NS, "y": angle}
                        for facing, angle in rotations.items() for support in ("false", "true")}
            write_json(os.path.join(ASSETS, "blockstates", station_id + ".json"), {"variants": variants})
        elif station["kind"] in ("juicer", "skillet"):
            state_source = os.path.join(base, "blockstates", station_id + ".json") if base else None
            if state_source and os.path.exists(state_source):
                with open(state_source, encoding="utf-8") as handle:
                    state = json.load(handle)
                write_json(os.path.join(ASSETS, "blockstates", station_id + ".json"), _remap_ns(state, namespace))
                models = set()
                _collect_models(state, models)
                seen = set()
                for model in sorted(models):
                    _copy_model(source, model, copy_textures, missing, seen)
            else:
                missing.append(station_id + " blockstate")
        else:
            model_source = os.path.join(base, "models", "block", station_id + ".json") if base else None
            if model_source and os.path.exists(model_source):
                with open(model_source, encoding="utf-8") as handle:
                    model = json.load(handle)
                text = json.dumps(model, ensure_ascii=False, indent=2).replace(namespace + ":", NS + ":")
                write(os.path.join(ASSETS, "models", "block", station_id + ".json"), text + "\n")
                for texture in model.get("textures", {}).values():
                    if isinstance(texture, str) and texture.startswith(namespace + ":"):
                        name = texture.split(":", 1)[1].split("/")[-1]
                        copy(source, name, "block", our_block)
            else:
                missing.append(station_id + " model")
                copy(source, station_id, "block", our_block)
            rotations = {"north": 0, "east": 90, "south": 180, "west": 270}
            write_json(os.path.join(ASSETS, "blockstates", station_id + ".json"),
                       {"variants": {"facing=" + facing: {"model": "%s:block/%s" % (NS, station_id), "y": angle}
                                     for facing, angle in rotations.items()}})
        write_json(os.path.join(ASSETS, "items", station_id + ".json"),
                   {"model": {"type": "minecraft:model", "model": "%s:block/%s" % (NS, station_id)}})
        write_json(os.path.join(ASSETS, "models", "item", station_id + ".json"),
                   {"parent": "%s:block/%s" % (NS, station_id)})

    for feast in manifest.get("feasts", []):
        source = sources[feast.get("source", "farmerdelight")]
        base, namespace = source
        feast_id = feast["id"]
        state_source = os.path.join(base, "blockstates", feast_id + ".json") if base else None
        if state_source and os.path.exists(state_source):
            with open(state_source, encoding="utf-8") as handle:
                state = json.load(handle)
            write_json(os.path.join(ASSETS, "blockstates", feast_id + ".json"), _remap_ns(state, namespace))
            models = set()
            _collect_models(state, models)
            seen = set()
            for model in sorted(models):
                _copy_model(source, model, copy_textures, missing, seen)
        else:
            missing.append(feast_id + " blockstate")
        write_json(os.path.join(ASSETS, "items", feast_id + ".json"),
                   {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, feast_id)}})
        item_source = os.path.join(base, "models", "item", feast_id + ".json") if base else None
        if item_source and os.path.exists(item_source):
            _copy_model(source, "item/" + feast_id, copy_textures, missing, set())
        else:
            write_json(os.path.join(ASSETS, "models", "item", feast_id + ".json"),
                       {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/%s" % (NS, feast_id)}})
            copy(source, feast_id, "item", our_item)

    for building in manifest.get("buildings", []):
        source = sources[building.get("source", "farmerdelight")]
        base, namespace = source
        block_id = building["id"]
        state_source = os.path.join(base, "blockstates", block_id + ".json") if base else None
        if state_source and os.path.exists(state_source):
            with open(state_source, encoding="utf-8") as handle:
                state = json.load(handle)
            write_json(os.path.join(ASSETS, "blockstates", block_id + ".json"), _remap_ns(state, namespace))
            models = set()
            _collect_models(state, models)
            seen = set()
            for model in sorted(models):
                _copy_model(source, model, copy_textures, missing, seen)
        else:
            missing.append(block_id + " blockstate")
        write_json(os.path.join(ASSETS, "items", block_id + ".json"),
                   {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, block_id)}})
        if building["kind"] == "fruit_cluster":
            for stage in range(8):
                model_path = os.path.join(ASSETS, "models", "block", "%s_stage%d.json" % (block_id, stage))
                if not os.path.exists(model_path):
                    continue
                with open(model_path, encoding="utf-8") as handle:
                    model_data = json.load(handle)
                changed = False
                for texture_key, texture_value in list(model_data.get("textures", {}).items()):
                    if not isinstance(texture_value, str) or not texture_value.startswith(NS + ":item/"):
                        continue
                    texture_name = texture_value.split(":", 1)[1][len("item/"):]
                    source_png = os.path.join(base, "textures", "item", texture_name + ".png")
                    if not os.path.exists(source_png):
                        continue
                    if copy_textures:
                        target_png = os.path.join(ASSETS, "textures", "block", texture_name + ".png")
                        if not os.path.exists(target_png):
                            shutil.copyfile(source_png, target_png)
                    model_data["textures"][texture_key] = NS + ":block/" + texture_name
                    changed = True
                if changed:
                    write_json(model_path, model_data)
        if building["id"].endswith("_leaves"):
            leaf_model = os.path.join(ASSETS, "models", "block", block_id + ".json")
            if os.path.exists(leaf_model):
                with open(leaf_model, encoding="utf-8") as handle:
                    leaf_data = json.load(handle)
                if leaf_data.get("render_type") != "minecraft:cutout_mipped":
                    leaf_data["render_type"] = "minecraft:cutout_mipped"
                    write_json(leaf_model, leaf_data)

        if building["kind"] == "fruit_cluster":
            for stage in range(8):
                cluster_model = os.path.join(ASSETS, "models", "block", "%s_stage%d.json" % (block_id, stage))
                if not os.path.exists(cluster_model):
                    continue
                with open(cluster_model, encoding="utf-8") as handle:
                    cluster_data = json.load(handle)
                if cluster_data.get("render_type") != "minecraft:cutout":
                    cluster_data["render_type"] = "minecraft:cutout"
                    write_json(cluster_model, cluster_data)
        item_source = os.path.join(base, "models", "item", block_id + ".json") if base else None
        if item_source and os.path.exists(item_source):
            _copy_model(source, "item/" + block_id, copy_textures, missing, set())
        elif building["kind"] == "fruit_cluster":
            fruit_name = block_id[:-len("_crop")] if block_id.endswith("_crop") else block_id
            write_json(os.path.join(ASSETS, "models", "item", block_id + ".json"),
                       {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:block/%s" % (NS, fruit_name)}})
        else:
            write_json(os.path.join(ASSETS, "models", "item", block_id + ".json"),
                       {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/%s" % (NS, block_id)}})
            copy(source, block_id, "item", our_item)

    for container in manifest.get("containers", []):
        source = sources[container.get("source", "farmerdelight")]
        base, namespace = source
        block_id = container["id"]
        state_source = os.path.join(base, "blockstates", block_id + ".json") if base else None
        if state_source and os.path.exists(state_source):
            with open(state_source, encoding="utf-8") as handle:
                state = json.load(handle)
            write_json(os.path.join(ASSETS, "blockstates", block_id + ".json"), _remap_ns(state, namespace))
            models = set()
            _collect_models(state, models)
            seen = set()
            for model in sorted(models):
                _copy_model(source, model, copy_textures, missing, seen)
        else:
            missing.append(block_id + " blockstate")
        write_json(os.path.join(ASSETS, "items", block_id + ".json"),
                   {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, block_id)}})
        item_source = os.path.join(base, "models", "item", block_id + ".json") if base else None
        if item_source and os.path.exists(item_source):
            _copy_model(source, "item/" + block_id, copy_textures, missing, set())
        else:
            write_json(os.path.join(ASSETS, "models", "item", block_id + ".json"),
                       {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/%s" % (NS, block_id)}})
            copy(source, block_id, "item", our_item)

    for dessert in manifest.get("desserts", []):
        source = sources[dessert.get("source", "fruitstack")]
        base, namespace = source
        block_id = dessert["id"]
        state_source = os.path.join(base, "blockstates", block_id + ".json") if base else None
        if state_source and os.path.exists(state_source):
            with open(state_source, encoding="utf-8") as handle:
                state = json.load(handle)
            write_json(os.path.join(ASSETS, "blockstates", block_id + ".json"), _remap_ns(state, namespace))
            models = set()
            _collect_models(state, models)
            seen = set()
            for model in sorted(models):
                _copy_model(source, model, copy_textures, missing, seen)
        else:
            missing.append(block_id + " blockstate")
        write_json(os.path.join(ASSETS, "items", block_id + ".json"),
                   {"model": {"type": "minecraft:model", "model": "%s:item/%s" % (NS, block_id)}})
        item_source = os.path.join(base, "models", "item", block_id + ".json") if base else None
        if item_source and os.path.exists(item_source):
            _copy_model(source, "item/" + block_id, copy_textures, missing, set())
        else:
            write_json(os.path.join(ASSETS, "models", "item", block_id + ".json"),
                       {"parent": "minecraft:item/generated", "textures": {"layer0": "%s:item/%s" % (NS, block_id)}})
            copy(source, block_id, "item", our_item)
    return missing


def loot_tables(manifest):
    def state_property(block, age):
        return {"condition": "minecraft:block_state_property", "block": block, "properties": {"age": str(age)}}

    for crop in manifest["crops"]:
        block = "%s:%s" % (NS, crop["id"])
        produce = "%s:%s" % (NS, crop["produce"])
        seed = "%s:%s" % (NS, crop["seed"])
        if crop.get("double"):
            table = {"type": "minecraft:block", "pools": [
                {"rolls": 1,
                 "conditions": [{"condition": "minecraft:block_state_property", "block": block,
                                 "properties": {"upper": "false"}}],
                 "entries": [{"type": "minecraft:alternatives", "children": [
                     {"type": "minecraft:item", "name": produce,
                      "conditions": [state_property(block, crop["stages"] - 1)]},
                     {"type": "minecraft:item", "name": seed}]}]},
                {"rolls": 1,
                 "conditions": [state_property(block, crop["stages"] - 1),
                                {"condition": "minecraft:block_state_property", "block": block,
                                 "properties": {"upper": "false"}}],
                 "entries": [{"type": "minecraft:item", "name": seed,
                              "functions": [{"function": "minecraft:apply_bonus",
                                             "enchantment": "minecraft:fortune",
                                             "formula": "minecraft:binomial_with_bonus_count",
                                             "parameters": {"extra": 3, "probability": 0.5714286}}]}]}]}
            write_json(os.path.join(DATA, "loot_table", "blocks", crop["id"] + ".json"), table)
            continue
        table = {
            "type": "minecraft:block",
            "pools": [
                {"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
                    {"type": "minecraft:item", "name": produce,
                     "conditions": [state_property(block, crop["stages"] - 1)]},
                    {"type": "minecraft:item", "name": seed}]}]},
                {"rolls": 1, "conditions": [state_property(block, crop["stages"] - 1)],
                 "entries": [{"type": "minecraft:item", "name": seed,
                              "functions": [{"function": "minecraft:apply_bonus",
                                             "enchantment": "minecraft:fortune",
                                             "formula": "minecraft:binomial_with_bonus_count",
                                             "parameters": {"extra": 3, "probability": 0.5714286}}]}]},
            ],
            "functions": [{"function": "minecraft:explosion_decay"}],
        }
        write_json(os.path.join(DATA, "loot_table", "blocks", crop["id"] + ".json"), table)

    for plant in manifest.get("plants", []):
        pools = []
        for drop, count in plant["drops"]:
            entry = {"type": "minecraft:item", "name": drop if ":" in drop else "%s:%s" % (NS, drop)}
            if count != 1:
                entry["functions"] = [{"function": "minecraft:set_count", "count": count}]
            pools.append({"rolls": 1, "entries": [entry],
                          "conditions": [{"condition": "minecraft:survives_explosion"}]})
        write_json(os.path.join(DATA, "loot_table", "blocks", plant["id"] + ".json"),
                   {"type": "minecraft:block", "pools": pools})

    for feast in manifest.get("feasts", []):
        block = "%s:%s" % (NS, feast["id"])
        if feast["kind"] == "pie":
            properties = {"bites": "0"}
        else:
            properties = {"servings": str(feast["servings"] - 1)}
        table = {"type": "minecraft:block",
                 "pools": [{"rolls": 1,
                            "entries": [{"type": "minecraft:item", "name": block,
                                         "conditions": [{"condition": "minecraft:block_state_property",
                                                         "block": block, "properties": properties}]}],
                            "conditions": [{"condition": "minecraft:survives_explosion"}]}]}
        write_json(os.path.join(DATA, "loot_table", "blocks", feast["id"] + ".json"), table)

    item_ids_for_buildings = {row["id"] for row in manifest.get("items", [])}
    item_ids_for_buildings.update(row["id"] for row in manifest.get("saplings", []))
    for building in manifest.get("buildings", []):
        block = "%s:%s" % (NS, building["id"])
        if building["id"].endswith("_leaves"):
            family = building["id"][:-len("_leaves")]
            sapling = family + "_sapling"
            if sapling in item_ids_for_buildings:
                write_json(os.path.join(DATA, "loot_table", "blocks", building["id"] + ".json"),
                           {"type": "minecraft:block",
                            "pools": [
                                {"rolls": 1,
                                 "entries": [{"type": "minecraft:item", "name": "%s:%s" % (NS, sapling),
                                              "conditions": [{"condition": "minecraft:random_chance", "chance": 0.05}]}]},
                                {"rolls": 1,
                                 "conditions": [{"condition": "minecraft:match_tool",
                                                 "predicate": {"items": "minecraft:shears"}}],
                                 "entries": [{"type": "minecraft:item", "name": block}]}]})
                continue
        if building["kind"] == "jam":
            write_json(os.path.join(DATA, "loot_table", "blocks", building["id"] + ".json"),
                       {"type": "minecraft:block",
                        "pools": [{"rolls": 1,
                                   "entries": [{"type": "minecraft:item", "name": block,
                                                "conditions": [{"condition": "minecraft:block_state_property",
                                                                "block": block, "properties": {"servings": "4"}}]}],
                                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
            continue
        if building["kind"] == "fruit_plate":
            write_json(os.path.join(DATA, "loot_table", "blocks", building["id"] + ".json"),
                       {"type": "minecraft:block",
                        "pools": [{"rolls": 1,
                                   "entries": [{"type": "minecraft:item", "name": block,
                                                "conditions": [{"condition": "minecraft:block_state_property",
                                                                "block": block,
                                                                "properties": {"servings": str(building.get("servings_max", 3))}}]}],
                                   "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
            continue
        write_json(os.path.join(DATA, "loot_table", "blocks", building["id"] + ".json"),
                   {"type": "minecraft:block",
                    "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": block}],
                               "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

    for container in manifest.get("containers", []):
        block = "%s:%s" % (NS, container["id"])
        write_json(os.path.join(DATA, "loot_table", "blocks", container["id"] + ".json"),
                   {"type": "minecraft:block",
                    "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": block}],
                               "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

    for dessert in manifest.get("desserts", []):
        block = "%s:%s" % (NS, dessert["id"])
        write_json(os.path.join(DATA, "loot_table", "blocks", dessert["id"] + ".json"),
                   {"type": "minecraft:block",
                    "pools": [{"rolls": 1,
                               "entries": [{"type": "minecraft:item", "name": block,
                                            "conditions": [{"condition": "minecraft:block_state_property",
                                                            "block": block, "properties": {"bites": "0"}}]}],
                               "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def worldgen(manifest):
    for plant in manifest.get("plants", []):
        plant_id = plant["id"]
        write_json(os.path.join(DATA, "worldgen", "configured_feature", plant_id + ".json"),
                   {"type": "minecraft:simple_block",
                    "config": {"to_place": {"type": "minecraft:simple_state_provider",
                                            "state": {"Name": "%s:%s" % (NS, plant_id)}}}})
        write_json(os.path.join(DATA, "worldgen", "placed_feature", plant_id + ".json"),
                   {"feature": "%s:%s" % (NS, plant_id),
                    "placement": [
                        {"type": "minecraft:rarity_filter", "chance": 24},
                        {"type": "minecraft:count", "count": 2},
                        {"type": "minecraft:in_square"},
                        {"type": "minecraft:heightmap", "heightmap": "WORLD_SURFACE_WG"},
                        {"type": "minecraft:biome"}]})
        write_json(os.path.join(DATA, "neoforge", "biome_modifier", "add_" + plant_id + ".json"),
                   {"type": "neoforge:add_features",
                    "biomes": plant.get("biomes", ["minecraft:plains"]),
                    "features": "%s:%s" % (NS, plant_id),
                    "step": "vegetal_decoration"})


def known_ids(manifest):
    ids = {row["id"] for row in manifest["items"]}
    ids.update(crop["seed"] for crop in manifest["crops"])
    ids.update(crop["produce"] for crop in manifest["crops"])
    ids.update(plant["id"] for plant in manifest.get("plants", []))
    ids.update(sapling["id"] for sapling in manifest.get("saplings", []))
    ids.update(knife["id"] for knife in manifest.get("knives", []))
    ids.update(station["id"] for station in manifest.get("stations", []))
    ids.update(feast["id"] for feast in manifest.get("feasts", []))
    ids.update(building["id"] for building in manifest.get("buildings", []))
    ids.update(container["id"] for container in manifest.get("containers", []))
    ids.update(dessert["id"] for dessert in manifest.get("desserts", []))
    return ids


def recipe_refs(recipe):
    refs = set()
    if "key" in recipe:
        refs.update(node["item"] for node in recipe["key"].values())
    if "ingredients" in recipe:
        refs.update(node["item"] for node in recipe["ingredients"])
    if "ingredient" in recipe:
        refs.add(recipe["ingredient"]["item"])
    return refs


def valid_recipes(manifest):
    known = known_ids(manifest)
    result = []
    for recipe in manifest["recipes"]:
        broken = [ref for ref in recipe_refs(recipe)
                  if ref.startswith(NS + ":") and ref.split(":", 1)[1] not in known]
        if broken:
            print("跳过配方", recipe["file"], "缺少前置内容", broken)
            continue
        result.append(recipe)
    return result


def recipes(manifest):
    folder = os.path.join(DATA, "recipe")
    for recipe in valid_recipes(manifest):
        out = {"type": recipe["type"]}
        if "category" in recipe:
            out["category"] = recipe["category"]
        if "pattern" in recipe:
            out["pattern"] = recipe["pattern"]
            out["key"] = {symbol: node["item"] for symbol, node in recipe["key"].items()}
        if "ingredients" in recipe:
            out["ingredients"] = [node["item"] for node in recipe["ingredients"]]
        if "ingredient" in recipe:
            out["ingredient"] = recipe["ingredient"]["item"]
        for field in ("template", "base", "addition"):
            if field in recipe:
                out[field] = recipe[field]
        for field in ("experience", "cookingtime"):
            if field in recipe:
                out[field] = recipe[field]
        out["result"] = recipe["result"]
        write_json(os.path.join(folder, recipe["file"] + ".json"), out)


def tags(manifest):
    """把沃土与有机肥接入原版方块标签，保证作物能种、锄头/铲子能挖。"""
    ids = {building["id"] for building in manifest.get("buildings", [])}
    groups = {
        "supports_crops": ["rich_soil_farmland"],
        "mineable/hoe": ["organic_compost", "rich_soil", "rich_soil_farmland"],
        "mineable/shovel": ["organic_compost", "rich_soil", "rich_soil_farmland"],
    }
    for path, candidates in groups.items():
        values = ["%s:%s" % (NS, item) for item in candidates if item in ids]
        if not values:
            continue
        target = os.path.join(PROJECT, "src", "main", "resources", "data", "minecraft", "tags", "block", path + ".json")
        existing = []
        if os.path.exists(target):
            with open(target, encoding="utf-8") as handle:
                existing = list(json.load(handle).get("values", []))
        for value in values:
            if value not in existing:
                existing.append(value)
        write_json(target, {"replace": False, "values": existing})


def language(manifest):
    names = {}
    for row in manifest["items"]:
        names[row["id"]] = (row["zh"], row["en"])
    for crop in manifest["crops"]:
        names.setdefault(crop["seed"], (crop["zh"] + "种子", crop["en"] + " Seeds"))
        names["block:" + crop["id"]] = (crop["zh"], crop["en"])
    for plant in manifest.get("plants", []):
        names[plant["id"]] = (plant["zh"], plant["en"])
        names["block:" + plant["id"]] = (plant["zh"], plant["en"])
    for sapling in manifest.get("saplings", []):
        names[sapling["id"]] = (sapling["zh"], sapling["en"])
        names["block:" + sapling["id"]] = (sapling["zh"], sapling["en"])
    for knife in manifest.get("knives", []):
        names[knife["id"]] = (knife["zh"], knife["en"])
    for station in manifest.get("stations", []):
        names[station["id"]] = (station["zh"], station["en"])
        names["block:" + station["id"]] = (station["zh"], station["en"])
    for feast in manifest.get("feasts", []):
        names[feast["id"]] = (feast["zh"], feast["en"])
        names["block:" + feast["id"]] = (feast["zh"], feast["en"])
    for building in manifest.get("buildings", []):
        names[building["id"]] = (building["zh"], building["en"])
        names["block:" + building["id"]] = (building["zh"], building["en"])
    for container in manifest.get("containers", []):
        names[container["id"]] = (container["zh"], container["en"])
        names["block:" + container["id"]] = (container["zh"], container["en"])
    names["effect:comfort"] = ("舒适", "Comfort")
    for effect_id, names_pair in {
        "satisfied_roast_chicken": ("心满意足烤鸡", "Satisfied Roast Chicken"),
        "satisfied_stuffed_pumpkin": ("心满意足酿南瓜", "Satisfied Stuffed Pumpkin"),
        "satisfied_honey_glazed_ham": ("心满意足火腿", "Satisfied Honey Glazed Ham"),
        "satisfied_shepherds_pie": ("心满意足牧羊人派", "Satisfied Shepherd's Pie"),
        "satisfied_sushi_platter": ("心满意足寿司拼盘", "Satisfied Sushi Platter"),
        "satisfied_cake": ("心满意足蛋糕", "Satisfied Cake"),
    }.items():
        names["effect:" + effect_id] = names_pair
    for dessert in manifest.get("desserts", []):
        names[dessert["id"]] = (dessert["zh"], dessert["en"])
        names["block:" + dessert["id"]] = (dessert["zh"], dessert["en"])
    for code in ("zh_cn", "en_us"):
        path = os.path.join(ASSETS, "lang", code + ".json")
        data = {}
        if os.path.exists(path):
            with open(path, encoding="utf-8") as handle:
                data = json.load(handle)
        for key, value in names.items():
            text = value[0] if code == "zh_cn" else value[1]
            if key.startswith("block:"):
                prefix, item_id = "block", key.split(":", 1)[1]
            elif key.startswith("effect:"):
                prefix, item_id = "effect", key.split(":", 1)[1]
            else:
                prefix, item_id = "item", key
            data["%s.%s.%s" % (prefix, NS, item_id)] = text
        write_json(path, data)



def fix_render_types(manifest):
    """统一修正渲染类型与缺失贴图引用（必须在全部模型写盘之后执行）。"""
    for building in manifest.get("buildings", []):
        block_id = building["id"]
        if block_id.endswith("_leaves"):
            path = os.path.join(ASSETS, "models", "block", block_id + ".json")
            if os.path.exists(path):
                with open(path, encoding="utf-8") as handle:
                    data = json.load(handle)
                if data.get("render_type") != "minecraft:cutout_mipped":
                    data["render_type"] = "minecraft:cutout_mipped"
                    write_json(path, data)
        elif building["kind"] == "fruit_cluster":
            for stage in range(8):
                path = os.path.join(ASSETS, "models", "block", "%s_stage%d.json" % (block_id, stage))
                if not os.path.exists(path):
                    continue
                with open(path, encoding="utf-8") as handle:
                    data = json.load(handle)
                if data.get("render_type") != "minecraft:cutout":
                    data["render_type"] = "minecraft:cutout"
                    write_json(path, data)

    models_root = os.path.join(ASSETS, "models")
    for folder in ("block", "custom"):
        models_dir = os.path.join(models_root, folder)
        if not os.path.isdir(models_dir):
            continue
        for name in os.listdir(models_dir):
            if not name.endswith(".json"):
                continue
            model_path = os.path.join(models_dir, name)
            with open(model_path, encoding="utf-8") as handle:
                data = json.load(handle)
            textures = data.get("textures", {})
            changed = False
            for key, value in list(textures.items()):
                if not isinstance(value, str) or not value.startswith(NS + ":item/"):
                    continue
                file_name = value.split(":", 1)[1][len("item/"):]
                source_png = os.path.join(ASSETS, "textures", "item", file_name + ".png")
                block_png = os.path.join(ASSETS, "textures", "block", file_name + ".png")
                if os.path.exists(source_png) and not os.path.exists(block_png):
                    shutil.copyfile(source_png, block_png)
                if os.path.exists(block_png):
                    textures[key] = NS + ":block/" + file_name
                    changed = True
            keys = [key for key in textures if key != "particle"]
            fallback = "#" + keys[0] if keys else None
            if fallback is None:
                counts = {}
                for element in data.get("elements", []):
                    for face in element.get("faces", {}).values():
                        texture = face.get("texture")
                        if isinstance(texture, str) and texture.startswith("#") and texture != "#missing":
                            counts[texture] = counts.get(texture, 0) + 1
                if counts:
                    fallback = max(counts, key=counts.get)
            for element in data.get("elements", []):
                for face in element.get("faces", {}).values():
                    if face.get("texture") == "#missing":
                        if fallback is not None:
                            face["texture"] = fallback
                        else:
                            face.pop("texture", None)
                        changed = True
            if changed:
                write_json(model_path, data)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--root", action="append", help="source=工程根目录，可多次指定")
    parser.add_argument("--no-assets", action="store_true")
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()

    manifest = load_manifest()
    roots = source_roots(args)
    missing = assets(manifest, roots, copy_textures=not args.check and not args.no_assets)
    if missing:
        print("缺少贴图:", len(missing), missing[:20])
        if not args.check:
            return 1
    if args.check:
        print("清单物品", len(manifest["items"]), "作物", len(manifest["crops"]),
              "植物", len(manifest.get("plants", [])), "树苗", len(manifest.get("saplings", [])),
              "配方", len(manifest["recipes"]))
        return 0
    if not args.no_assets:
        loot_tables(manifest)
        recipes(manifest)
        worldgen(manifest)
        tags(manifest)
        language(manifest)
        fix_render_types(manifest)
    station_recipes(manifest)
    write(os.path.join(JAVA, "KitchenContent.java"), _fix_block_registration(java_content(manifest)))
    print("已生成 KitchenContent.java；物品", len(manifest["items"]), "作物", len(manifest["crops"]),
          "植物", len(manifest.get("plants", [])), "树苗", len(manifest.get("saplings", [])),
          "配方", len(valid_recipes(manifest)), "菜品", len(dish_ids(manifest)))
    return 0


if __name__ == "__main__":
    sys.exit(main())

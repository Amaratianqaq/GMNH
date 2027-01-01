// GMNH · 魔法金属 T0（主世界）：山铜 Orichalcum / 精金 Adamant / 秘银 Mithril
// 设定见 docs/design/magic-metals.md（主创确认：一族金属、六种 T0/T1；第一版只做矿石/粗矿/锭/粉基础链）
// 这里先注册 T0 的三种材质 + 主世界 GTCEu 矿脉（gtceu:ore_vein）。
GTCEuStartupEvents.registry('gtceu:material', event => {
    const $MaterialFlags = Java.loadClass('com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlags')
    const $MaterialIconSet = Java.loadClass('com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet')

    function make(name, en, color, secColor) {
        event.create('gtceu:' + name)
            .langValue(en)
            .ingot()
            .ore()
            .color(color).secondaryColor(secColor)
            .iconSet($MaterialIconSet.METALLIC)
            .flags(
                $MaterialFlags.GENERATE_PLATE,
                $MaterialFlags.GENERATE_ROD,
                $MaterialFlags.GENERATE_LONG_ROD,
                $MaterialFlags.GENERATE_BOLT_SCREW
            )
    }

    make('orichalcum', 'Orichalcum', 0xD97736, 0x8A3F16)
    make('adamant', 'Adamant', 0x7FA6A6, 0x3E5C63)
    make('mithril', 'Mithril', 0xC7D2E0, 0x6E86A8)
})

GTCEuStartupEvents.registry('gtceu:ore_vein', event => {
    // 视频解析写法（docs/research/kubejs-tutorial-videos-2026-12-31.md）：
    //   event.create(id).weight(...).clusterSize(...).density(...).layer(...).dimensions(...)
    //     .heightRangeUniform(a,b).standardVeinGenerator(g => g.withMaterial(...))
    // GTCEu 8.0.0 的 KJS builder: OreVeinDefinitionBuilderJS
    // 浓度/稀有度先按「逐级下降」：山铜中等、精金较稀有、秘银极稀有（相对参照 GT 铜/锡/铁）
    function vein(name, matName, weight, cluster, density, y1, y2) {
        event.create('gmnh:' + name + '_vein')
            .layer(GTWorldGenLayers.DEEPSLATE.value())
            .dimensions(['minecraft:overworld'])
            .weight(weight)
            .clusterSize(cluster)
            .density(density)
            .heightRangeUniform(y1, y2)
            .standardVeinGenerator(g => {
                g.withMaterial(GTMaterials.get(matName))
            })
    }

    // 2027-01-01 主创：保持 GT 风格「高密度生成」，低产通过「粗矿/产物比例低」间接实现。
    // clusterSize 对照 GT 铜/铁（uniform 40..52）、density 1.0；weight 逐级下降控制稀有度。
    vein('orichalcum', 'orichalcum', 30, 44, 1.0, -24, 48)
    vein('adamant', 'adamant', 18, 42, 1.0, -48, -8)
    vein('mithril', 'mithril', 10, 40, 1.0, -16, 64)
})

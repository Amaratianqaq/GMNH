// GMNH · 魔法金属 T0 主世界矿脉（GTCEu 8.0）
// 2027-01-02 修正：
//   1) GTCEu 8.0 把 ore_vein 做成 data pack registry（GTRegistries.Keys.ORE_VEIN），不走 startup 的
//      RegisterEvent；旧写法 GTCEuStartupEvents.registry('gtceu:ore_vein', …) 的回调从未触发（0 条定义）。
//      正确入口是 server 脚本里的 ServerEvents.registry('gtceu:ore_vein', …)（KubeJS 的 data pack registry
//      事件，GTCEu GregTechKubeJSPlugin.registerServerRegistries 已注册）。
//   2) 生成器改回 GTCEu 8.0 原生铜/铁同款 veinedVeinGenerator（旧 StandardVeinGenerator 的 cluster 40-44
//      实际只在原点附近 ~20 格的一小团，占不到完整 3×3 区块；而且 withMaterial 版在 8.0.0-SNAPSHOT 的编码器
//      里还有 NPE “ext.block is null” 的 bug）。veined 的 radius=clusterSize/2（块），cluster 42-44 →
//      半径 21-22 格，从原点区块中心会触及完整 3×3 区块；density/richness 沿用铜/铁高密度参数，
//      低产不靠稀疏矿脉，而靠后续粗矿/产物比例（待做）。
// 定义：山铜 Orichalcum / 精金 Adamant / 秘银 Mithril；深板岩层；高密度 cluster 40-44 / density 1.0；
// weight 30 / 18 / 10 逐级稀有；Y -24..48 / -48..-8 / -16..64。
ServerEvents.registry('gtceu:ore_vein', event => {
    const $GTRegistries = Java.loadClass('com.gregtechceu.gtceu.api.registry.GTRegistries')
    const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
    const $VeinFactory = Java.loadClass('gmnh.addon.GmnhOreVeinFactory')

    function vein(name, weight, cluster, density, y1, y2) {
        let mat = $GTRegistries.MATERIALS.get($RL.parse('gtceu:' + name))
        if (mat === null) {
            console.log('[GMNH] ERROR magic material not found: gtceu:' + name)
            return
        }
        // Rhino 无法在 oreBlock(Material,int)/(BlockState,int) 之间消歧（VeinBlockDefinition 构造同理），
        // 所以用 addon 的 Java 辅助方法配置 veined 生成器（材质、权重、阈值全部在 Java 侧）。
        event.create('gmnh:' + name + '_vein')
            .layer(GTWorldGenLayers.DEEPSLATE.value())
            .dimensions(['minecraft:overworld'])
            .weight(weight)
            .clusterSize(cluster)
            .density(density)
            .heightRangeUniform(y1, y2)
            .veinedVeinGenerator(g => {
                $VeinFactory.configureVeined(g, name)
            })
        console.log('[GMNH] registered magic ore vein gmnh:' + name + '_vein (veined, material gtceu:' + name + ', cluster ' + cluster + ', Y ' + y1 + '..' + y2 + ')')
    }

    vein('orichalcum', 30, 44, 1.0, -24, 48)
    vein('adamant', 18, 42, 1.0, -48, -8)
    vein('mithril', 10, 40, 1.0, -16, 64)
})

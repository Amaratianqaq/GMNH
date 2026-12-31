// GMNH · 第一台自定义机器：GMNH 石窑（GTCEu Modern 7.0.2 steam 机器，MC 1.21.1）
// KubeJS 的 steam 构建器生成 gtceu:lp_gmnh_stone_kiln 与 gtceu:hp_gmnh_stone_kiln。
// 当前第一版复用 GTCEu 内置 alloy_smelter 配方类型；
// 已实测 3 铜 + 1 锡 → 4 青铜锭等内置蒸汽合金配方可运行。
// 自定义 GMNH 配方/独立配方类型留到下一阶段（7.0.2 的 KubeJS API 与最新文档有差异）。

StartupEvents.registry('gtceu:machine', event => {
    event.create('gtceu:gmnh_stone_kiln', 'steam')
        .hasLowPressure(true)
        .hasHighPressure(true)
        .definition((isHighPressure, builder) => {
            builder
                .recipeType('alloy_smelter')
                .langValue(isHighPressure ? '高压 GMNH 石窑' : 'GMNH 石窑')
        })
})

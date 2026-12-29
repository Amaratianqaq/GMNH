// GMNH · G1 黄铜方块
//  - gmnh:brass_overpressure_casing = 黄铜超压炉壁（3×3×3 熔炉炉体）
//    16×16 黄铜铆接板贴图：kubejs/assets/gmnh/textures/block/brass_overpressure_casing.png
//    结构谓词不用方块实例而是 block tag：gmnh:brass_furnace_casing
//  - gmnh:grace_tower_brick = 炉泪精炼塔砖（可变层多方块的砖塔壳）
//    16×16 黄铜砖贴图：.../block/grace_tower_brick.png（GTCEu bricked_bronze 7 级→黄铜）

const $SoundType = Java.loadClass('net.minecraft.world.level.block.SoundType')

StartupEvents.registry('block', event => {
    event.create('gmnh:brass_overpressure_casing')
        .hardness(3.0)
        .resistance(6.0)
        .soundType($SoundType.METAL)
        .texture('gmnh:block/brass_overpressure_casing')
    event.create('gmnh:grace_tower_brick')
        .hardness(3.0)
        .resistance(6.0)
        .soundType($SoundType.STONE)
        .texture('gmnh:block/grace_tower_brick')
})

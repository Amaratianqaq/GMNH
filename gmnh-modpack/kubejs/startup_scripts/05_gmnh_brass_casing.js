// GMNH · G1 黄铜超压炉壁
// 黄铜超压熔炉的 3×3×3 炉体方块；自绘 16×16 黄铜铆接板贴图
// (kubejs/assets/gmnh/textures/block/brass_overpressure_casing.png)。
// 结构谓词不用方块实例而是 block tag：gmnh:brass_furnace_casing
// (kubejs/data/gmnh/tags/block/brass_furnace_casing.json)，避免注册时序问题。

const $SoundType = Java.loadClass('net.minecraft.world.level.block.SoundType')

StartupEvents.registry('block', event => {
    event.create('gmnh:brass_overpressure_casing')
        .hardness(3.0)
        .resistance(6.0)
        .soundType($SoundType.METAL)
        .texture('gmnh:block/brass_overpressure_casing')
})

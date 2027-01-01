// GMNH · G1 神赐金属物品
// 炉泪粗矿（水滴形，金黄色）是黄铜超压熔炉烧制时的概率副产物；
// 一级神赐金属由 GTCEu 材质 gtceu:grace_sc1 自动生成（锭/板/粒/块/杆/螺栓/齿轮/熔融态，见 08_gmnh_grace_material.js），
// 由炉泪精炼塔提纯。
// 固定物品 ID：gmnh:raw_grace_ore

StartupEvents.registry('item', event => {
    event.create('gmnh:raw_grace_ore')
        .rarity('uncommon')
        .tooltip('§6黄铜超压熔炉烧制时的概率副产物：炉泪粗矿。')
        .tooltip('§7粗矿 · 送到炉泪精炼塔提纯为一级神赐金属')
})

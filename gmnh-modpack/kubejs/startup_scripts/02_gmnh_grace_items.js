// GMNH · G1 神赐金属物品
// 炉泪粗矿（水滴形，金黄色）是黄铜超压熔炉烧制时的概率副产物；
// 神赐金属锭（MC 锭形）由炉泪精炼塔提纯。
// 物品 ID 固定：gmnh:raw_grace_ore、gmnh:grace_ingot_sc1。

StartupEvents.registry('item', event => {
    event.create('gmnh:raw_grace_ore')
        .rarity('uncommon')
        .tooltip('§6黄铜超压熔炉烧制时的概率副产物：炉泪粗矿。')
        .tooltip('§7粗矿 · 水滴形 · 送到炉泪精炼塔提纯为神赐金属锭')

    event.create('gmnh:grace_ingot_sc1')
        .rarity('rare')
        .tooltip('§6神赐金属锭 · SC1')
        .tooltip('§7金黄色 · 纯度越高色泽越浅')
})

// GMNH · 魔法探矿仪（星髓符文扫描器）
// 右键：扫描当前区块，累计所在星髓符文 3×3 区块的进度；集齐 9 格后解锁 → FTB Chunks 地图显示符文图标。
StartupEvents.registry('item', event => {
    event.create('gmnh:arcane_prospector')
        .rarity('epic')
        .tooltip('§7右键：扫描当前区块的星髓符文')
})

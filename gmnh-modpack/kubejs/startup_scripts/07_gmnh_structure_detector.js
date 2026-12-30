// GMNH · 结构检测工具（参考 GTLCore StructureDetection / ultimate_terminal 的结构检测）
// 物品 id：gmnh:structure_detector。右键多方块控制器：结构完全匹配/已成型会提示成功；
// 不完整时由服务器脚本 gn structure_detector.js 读取 GTCEu PatternError 的坐标/候选。
// 与 GTLCore 1.20.1 的原实现不同，这里只使用 GTCEu 7.0.2 1.21.1 的公开 API，
// 不做全量枚举（每次检测指出 GTCEu pattern 第一个不匹配点与可接受方块）。

StartupEvents.registry('item', event => {
    event.create('gmnh:structure_detector')
        .rarity('uncommon')
        .tooltip('§6结构检测工具')
        .tooltip('§7右键多方块控制器：结构未成型时指出错误位置与可接受方块')
        .tooltip('§7只做检测，不会直接强制成型')
})

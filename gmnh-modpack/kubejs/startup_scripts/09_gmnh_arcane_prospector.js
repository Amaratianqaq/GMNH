// GMNH · 魔法探矿仪（星髓符文扫描器）
// 2027-01-01: 改成 GTCEu ComponentItem + ProspectorScannerBehavior → 与 GTCEu「探矿仪」相同的 ModularUI 探矿屏。
// 2027-01-02: 探矿模式换成 Java addon 的 MagicOreMode（gmnh-addon）：
//   - 只匹配 gtceu:orichalcum / adamant / mithril 的矿石方块；
//   - 普通 ORE 模式已由 addon mixin 过滤这三种魔法金属；
//   - 屏幕内符文连线 / 解锁 / FTB 地图图标都由 addon 接管（旧 KubeJS 9-bit 聊天逻辑已删除）。
// 2027-01-02 扫描范围调大：ProspectorScannerBehavior 第一参 2 → 3（内部 radius=参数+1=4，
// 屏幕从 5×5 chunk 扩到 7×7 chunk = 49 个 chunk；GmnhRuneOverlay 按 chunkRadius 动态适配）。
StartupEvents.registry('item', event => {
    const $ComponentItem = Java.loadClass('com.gregtechceu.gtceu.api.item.ComponentItem')
    const $ItemProperties = Java.loadClass('net.minecraft.world.item.Item$Properties')
    const $Rarity = Java.loadClass('net.minecraft.world.item.Rarity')
    const $PSB = Java.loadClass('com.gregtechceu.gtceu.common.item.behavior.ProspectorScannerBehavior')
    const $MagicOreMode = Java.loadClass('gmnh.addon.MagicOreMode')
    const $ElectricStats = Java.loadClass('com.gregtechceu.gtceu.api.item.component.ElectricStats')
    const $GTValues = Java.loadClass('com.gregtechceu.gtceu.api.GTValues')

    event.createCustom('gmnh:arcane_prospector', () => {
        let props = new $ItemProperties().stacksTo(1).rarity($Rarity.EPIC)
        let it = new $ComponentItem(props)
        it.attachComponents(
            $ElectricStats.createElectricItem(100000, $GTValues.LV),
            new $PSB(3, 8, $MagicOreMode.INSTANCE)
        )
        return it
    })
})

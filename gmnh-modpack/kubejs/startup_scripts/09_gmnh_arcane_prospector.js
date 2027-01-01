// GMNH · 魔法探矿仪（星髓符文扫描器）
// 2027-01-01: 改成 GTCEu ComponentItem + ProspectorScannerBehavior → 与 GTCEu「探矿仪」相同的 ModularUI 探矿屏
//（原 KubeJS 普通物品只有右键聊天提示，没有可视化 UI）。
// 右键（潜行切换模式）行为由 ProspectorScannerBehavior 提供；星髓符文的屏幕内连线逻辑下一轮接入。
StartupEvents.registry('item', event => {
    const $ComponentItem = Java.loadClass('com.gregtechceu.gtceu.api.item.ComponentItem')
    const $ItemProperties = Java.loadClass('net.minecraft.world.item.Item$Properties')
    const $Rarity = Java.loadClass('net.minecraft.world.item.Rarity')
    const $PSB = Java.loadClass('com.gregtechceu.gtceu.common.item.behavior.ProspectorScannerBehavior')
    const $PM = Java.loadClass('com.gregtechceu.gtceu.api.item.component.prospector.ProspectorMode')
    const $ElectricStats = Java.loadClass('com.gregtechceu.gtceu.api.item.component.ElectricStats')
    const $GTValues = Java.loadClass('com.gregtechceu.gtceu.api.GTValues')

    event.createCustom('gmnh:arcane_prospector', () => {
        let props = new $ItemProperties().stacksTo(1).rarity($Rarity.EPIC)
        let it = new $ComponentItem(props)
        it.attachComponents(
            $ElectricStats.createElectricItem(100000, $GTValues.LV),
            new $PSB(2, 8, $PM.ORE)
        )
        return it
    })
})

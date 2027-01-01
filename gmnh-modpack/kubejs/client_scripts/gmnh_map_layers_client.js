// GMNH · GTCEu 地图图层按钮状态对齐（客户端）
// 符文图标 / 魔法矿脉图层 / 普通矿脉规整显示 / 魔法探矿屏符文连线都已迁到 Java addon（gmnh-addon）。
// 这里只保留 GTCEu 自带按钮的 enabled 状态与 config 对齐：
// GTCEu 的 ButtonState.Button.enabled 初始恒为 false、不读 config；
// 若 config 里 ore_veins 已是 true，第一次点击反而置 true（无视觉变化）。
// 注意：必须等 Layers 注册完（allKeys 非空）后再调 ButtonState.getAllButtons()，否则会把空的 sortedButtons 缓存住。
let gmnhLayerBtnSyncDone = false
ClientEvents.tick(event => {
    if (gmnhLayerBtnSyncDone) return
    try {
        let $Layers = Java.loadClass('com.gregtechceu.gtceu.integration.map.layer.Layers')
        if ($Layers.allKeys().size() === 0) return
        gmnhLayerBtnSyncDone = true
        let $BtnState = Java.loadClass('com.gregtechceu.gtceu.integration.map.ButtonState')
        let $FtbOpts = Java.loadClass('com.gregtechceu.gtceu.integration.map.ftbchunks.FTBChunksOptions')
        let btns = $BtnState.getAllButtons()
        for (let i = 0; i < btns.size(); i++) {
            let b = btns.get(i)
            try { b.enabled = $FtbOpts.showLayer(b.name) } catch (e2) {}
        }
        console.log('[GMNH] layer buttons synced: ' + btns.size())
    } catch (e) {
        gmnhLayerBtnSyncDone = true
        console.log('[GMNH] layer button sync ERR ' + e)
    }
})

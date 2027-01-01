// GMNH · 星髓符文 —— FTB Chunks 地图图标（客户端）
// server 解锁后通过 'gmnh:rune_sync' 把已解锁符文坐标发来；MapIconEvent 里把符文图标加到大地图/小地图。
// 矿脉图标完全交给 GTCEu 自带的 FTB Chunks 集成（勘探后 GTCEu 自己 addMarker / notifyNewVeins）；
// 这里不再做登录时的全量矿脉同步（那会让没勘探过的矿脉也显示出来）。
const $RuneMapIconEvent = Java.loadClass('dev.ftb.mods.ftbchunks.api.client.event.MapIconEvent')
const $RuneSimpleMapIcon = Java.loadClass('dev.ftb.mods.ftbchunks.api.client.icon.MapIcon$SimpleMapIcon')
const $RuneImageIcon = Java.loadClass('dev.ftb.mods.ftblibrary.icon.ImageIcon')
const $RuneVec3 = Java.loadClass('net.minecraft.world.phys.Vec3')
const $RuneRL = Java.loadClass('net.minecraft.resources.ResourceLocation')

let gmnhRuneMapIcons = []
let gmnhRuneIconCache = {}

NetworkEvents.dataReceived('gmnh:rune_sync', event => {
    try {
        let d = event.data
        let n = d.getInt('count')
        let arr = []
        for (let i = 0; i < n; i++) {
            arr.push({ id: d.getInt('id' + i), x: d.getInt('x' + i), z: d.getInt('z' + i) })
        }
        gmnhRuneMapIcons = arr
    } catch (e) { console.log('[GMNH] rune sync recv ERR ' + e) }
})

function gmnhRuneIconFor(id) {
    if (!gmnhRuneIconCache[id]) {
        gmnhRuneIconCache[id] = new $RuneImageIcon($RuneRL.parse('gmnh:textures/map/rune_' + id + '.png'))
    }
    return gmnhRuneIconCache[id]
}

function gmnhRuneMapIconHandler(event) {
    try {
        let dim = event.getDimension()
        let dimLoc = dim.location()
        let dimExpected = $RuneRL.parse('minecraft:overworld')
        if (!dimLoc.equals(dimExpected)) return
        for (let i = 0; i < gmnhRuneMapIcons.length; i++) {
            let r = gmnhRuneMapIcons[i]
            event.add(new $RuneSimpleMapIcon(new $RuneVec3(r.x, 64, r.z), gmnhRuneIconFor(r.id)))
        }
    } catch (e) { console.log('[GMNH] rune map icon ERR ' + e) }
}

$RuneMapIconEvent.LARGE_MAP.register(gmnhRuneMapIconHandler)
$RuneMapIconEvent.MINIMAP.register(gmnhRuneMapIconHandler)

// GTCEu 的图层按钮（地图左侧：粗铁=矿脉，水桶=基岩流体，望远镜=隐藏枯竭）初始 enabled 恒为 false，不读 config；
// 若 config 里 ore_veins 已是 true，第一次点击反而变成 true（无视觉变化）。这里把按钮状态和 config 对齐。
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

// GMNH · 星髓符文 —— FTB Chunks 地图图标（客户端）
// server 解锁后通过 'gmnh:rune_sync' 把已解锁符文坐标发来；MapIconEvent 里把符文图标加到大地图/小地图。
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
        if (dim === null) return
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

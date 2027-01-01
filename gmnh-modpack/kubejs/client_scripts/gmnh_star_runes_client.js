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

// === 已发现矿脉（GTCEu server cache）登录同步 → FTB Chunks 矿脉图标 ===
// server 用 'gmnh:ore_sync' 发来已探明矿脉的 (definition id, center)。客户端直接换回
// GeneratedVeinMetadata，并用 GTCEu 自己的 OreVeinIcon 放进 FTBChunksRenderer.oreElements
// （GTCEu 的 MapIconEvent handler 会把这些图标画到大地图/小地图）。
const $OreVeinMeta = Java.loadClass('com.gregtechceu.gtceu.api.data.worldgen.ores.GeneratedVeinMetadata')
const $OreGTRegistries = Java.loadClass('com.gregtechceu.gtceu.api.registry.GTRegistries')
const $OreVeinIcon = Java.loadClass('com.gregtechceu.gtceu.integration.map.ftbchunks.veins.ore.OreVeinIcon')
const $OreFTBChunksRenderer = Java.loadClass('com.gregtechceu.gtceu.integration.map.ftbchunks.FTBChunksRenderer')
const $OreRenderLayer = Java.loadClass('com.gregtechceu.gtceu.integration.map.layer.builtin.OreRenderLayer')
const $OreResourceKey = Java.loadClass('net.minecraft.resources.ResourceKey')
const $OreChunkPos = Java.loadClass('net.minecraft.world.level.ChunkPos')
const $OreBlockPos = Java.loadClass('net.minecraft.core.BlockPos')
const $OreMinecraft = Java.loadClass('net.minecraft.client.Minecraft')
const $OreRegistries = Java.loadClass('net.minecraft.core.registries.Registries')

NetworkEvents.dataReceived('gmnh:ore_sync', event => {
    try {
        let d = event.data
        let n = d.getInt('n')
        let mc = $OreMinecraft.getInstance()
        let level = mc.level
        if (level === null) return
        // 注意: KubeJS 的 level.dimension 是 ResourceLocation（不是 ResourceKey），
        // oreElements 的 row key 是 ResourceKey<Level>；必须 create 出正确的 key，否则 row(dim) 查不到。
        let dimKey = $OreResourceKey.create($OreRegistries.DIMENSION, $RuneRL.parse('minecraft:overworld'))
        let reg = level.registryAccess().registryOrThrow($OreGTRegistries.Keys.ORE_VEIN)
        let ok = 0
        for (let i = 0; i < n; i++) {
            let defId = d.getString('d' + i)
            if (defId === null || defId.length === 0) continue
            let holderOpt = reg.getHolder($RuneRL.parse(defId))
            if (!holderOpt.isPresent()) continue
            let px = d.getInt('px' + i)
            let py = d.getInt('py' + i)
            let pz = d.getInt('pz' + i)
            let meta = new $OreVeinMeta(new $OreChunkPos(px >> 4, pz >> 4), new $OreBlockPos(px, py, pz), holderOpt.get())
            $OreFTBChunksRenderer.oreElements.put(dimKey, $OreRenderLayer.getId(meta), new $OreVeinIcon($OreRenderLayer.getName(meta), meta))
            ok++
        }
        console.log('[GMNH] ore sync received: ' + ok + '/' + n)
    } catch (e) { console.log('[GMNH] ore sync recv ERR ' + e) }
})

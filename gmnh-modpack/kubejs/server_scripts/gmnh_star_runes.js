// GMNH · 星髓符文（GTNH 式矿脉地图标记的符文层）
// - 8 个符文模板 = 3×3 区块的位图（9 bit）。
// - 每个世界 8 个固定实例（按世界种子在主世界出生点周围环形布点），记录 cx/cz/mask/unlocked。
// - 魔法探矿仪右键：扫描所在区块；一个符文 9 格全部扫描 → 解锁。
// - 解锁后同步给客户端（FTB Chunks 地图图标由 client 脚本添加）。
// 数据存于 server.persistentData['gmnh_star_runes']（存档持久化）。

const $RuneCompoundTag = Java.loadClass('net.minecraft.nbt.CompoundTag')
const $RuneComponent = Java.loadClass('net.minecraft.network.chat.Component')
const $RuneRandom = Java.loadClass('java.util.Random')
const $RuneRL = Java.loadClass('net.minecraft.resources.ResourceLocation')

const GMNH_RUNE_ROOT = 'gmnh_star_runes'
const GMNH_RUNE_COUNT = 8
const GMNH_RUNE_FULL = 511
// 模板位掩码（bit = (dz+1)*3 + (dx+1)）：十字 / 方环 / X / 王 / 角 / 反角 / 弓 / 二
const GMNH_RUNE_MASKS = [186, 495, 341, 471, 79, 484, 463, 455]
const GMNH_RUNE_NAMES = ['星髓符文·十字', '星髓符文·方环', '星髓符文·交叉', '星髓符文·王',
    '星髓符文·角', '星髓符文·反角', '星髓符文·弓', '星髓符文·二']

function gmnhRuneInit(server) {
    let pd = server.persistentData
    let seed = 0
    try {
        seed = server.overworld().getSeed()
    } catch (e) {
        seed = 0
    }
    let rnd = new $RuneRandom(seed + 20270101)
    let spawn = server.overworld().getSharedSpawnPos()
    let scx = spawn.getX() >> 4
    let scz = spawn.getZ() >> 4
    let used = {}
    let root = new $RuneCompoundTag()
    for (let i = 0; i < GMNH_RUNE_COUNT; i++) {
        let angle = i * Math.PI * 2 / GMNH_RUNE_COUNT + (rnd.nextDouble() - 0.5) * 0.3
        let radius = 12 + rnd.nextInt(12)
        let cx = scx
        let cz = scz
        for (let attempt = 0; attempt < 24; attempt++) {
            cx = scx + Math.round(Math.cos(angle) * radius)
            cz = scz + Math.round(Math.sin(angle) * radius)
            let clash = false
            for (let j = -1; j <= 1; j++) {
                for (let k = -1; k <= 1; k++) {
                    if (used[(cx + j) + ',' + (cz + k)]) clash = true
                }
            }
            if (!clash) break
            radius += 3
        }
        for (let j = -1; j <= 1; j++) {
            for (let k = -1; k <= 1; k++) {
                used[(cx + j) + ',' + (cz + k)] = true
            }
        }
        let c = new $RuneCompoundTag()
        c.putInt('cx', cx)
        c.putInt('cz', cz)
        c.putInt('mask', 0)
        c.putInt('unlocked', 0)
        root.put('i' + i, c)
    }
    root.putInt('n', GMNH_RUNE_COUNT)
    pd.put(GMNH_RUNE_ROOT, root)
    console.log('[GMNH] star runes initialized (seed ' + seed + ', spawn chunk ' + scx + ',' + scz + ')')
}

function gmnhRuneRoot(server) {
    let pd = server.persistentData
    if (!pd.contains(GMNH_RUNE_ROOT)) gmnhRuneInit(server)
    return pd.getCompound(GMNH_RUNE_ROOT)
}

function gmnhRuneSync(player) {
    try {
        let root = gmnhRuneRoot(player.server)
        let out = new $RuneCompoundTag()
        let n = 0
        for (let i = 0; i < GMNH_RUNE_COUNT; i++) {
            let c = root.getCompound('i' + i)
            if (c.getInt('unlocked') !== 0) {
                out.putInt('id' + n, i)
                out.putInt('x' + n, c.getInt('cx') * 16 + 8)
                out.putInt('z' + n, c.getInt('cz') * 16 + 8)
                n++
            }
        }
        out.putInt('count', n)
        player.sendData('gmnh:rune_sync', out)
    } catch (e) {
        console.log('[GMNH] rune sync ERR ' + e)
    }
}

ServerEvents.loaded(event => {
    try {
        gmnhRuneRoot(event.server)
    } catch (e) {
        console.log('[GMNH] rune init ERR ' + e)
    }
})

PlayerEvents.loggedIn(event => {
    gmnhRuneSync(event.player)
})

ItemEvents.rightClicked('gmnh:arcane_prospector', event => {
    try {
        let player = event.player
        let level = player.level
        if (!level.dimension().location().equals($RuneRL.parse('minecraft:overworld'))) {
            player.sendSystemMessage($RuneComponent.literal('§7星髓符文只存在于主世界。'))
            return
        }
        let server = player.server
        let root = gmnhRuneRoot(server)
        let pd = server.persistentData
        let bx = player.blockPosition().getX() >> 4
        let bz = player.blockPosition().getZ() >> 4
        let hit = false
        let msgs = []
        for (let i = 0; i < GMNH_RUNE_COUNT; i++) {
            let c = root.getCompound('i' + i)
            let dx = bx - c.getInt('cx')
            let dz = bz - c.getInt('cz')
            if (dx < -1 || dx > 1 || dz < -1 || dz > 1) continue
            hit = true
            let mask = c.getInt('mask')
            let bitVal = 1 << ((dz + 1) * 3 + (dx + 1))
            if ((mask & bitVal) !== 0) {
                msgs.push('§7这一格已经扫描过了。')
                continue
            }
            mask = mask | bitVal
            c.putInt('mask', mask)
            let cnt = 0
            for (let b = 0; b < 9; b++) {
                if ((mask & (1 << b)) !== 0) cnt++
            }
            msgs.push('§d星髓符文共鸣：§7进度 ' + cnt + '/9')
            let unlockedNow = false
            if (mask === GMNH_RUNE_FULL && c.getInt('unlocked') === 0) {
                c.putInt('unlocked', 1)
                unlockedNow = true
                msgs.push('§6✦ ' + GMNH_RUNE_NAMES[i] + ' 完整苏醒！')
            }
            root.put('i' + i, c)
            pd.put(GMNH_RUNE_ROOT, root)
            if (unlockedNow) {
                server.players.forEach(p => gmnhRuneSync(p))
            }
        }
        if (!hit) msgs.push('§7这里没有星髓符文的痕迹。')
        for (let m = 0; m < msgs.length; m++) {
            player.sendSystemMessage($RuneComponent.literal(msgs[m]))
        }
    } catch (e) {
        console.log('[GMNH] rune scan ERR ' + e)
    }
})

// GMNH · 黄铜多方块部件「成形状态变化 → 客户端重烘焙」监听（2026-12-31）
//
// 要解决的问题：黄铜蒸汽仓/总线在多方块成形时会被控制器 casing 的 replaceable_textures
// 覆写成塔砖纹理（getRenderQuads 实测 sprite：grace_tower_brick/top）；破坏结构方块
// 使其未成形后应回到默认黄铜（brass_overpressure_casing）。但 GTCEu 7.0.2 的
// MultiblockPartMachine.addedToController/removedFromController 只有在 part 的 renderState
// 带 IMultiController.IS_FORMED_PROPERTY 时才会 setRenderState → scheduleRenderUpdate()。
// 我们的部件没有这个 model property（实测 hasProperty=false）→ 未成形时若 part 不在被改动
// 方块的同一 16³ 渲染段里，客户端不重烘焙 → 纹理停在上一次成形状态。
//
// ⚠ 不能直接加 IS_FORMED modelProperty：7.0.2 的 MachineRenderState 是 identity lookup
// （上游 PR #4303 之前的坑）。setRenderState(setValue(...)) 的 state 同步到客户端后查不到
// modelsByState（identity 不等）→ 整个部件变透明（与 12-30 recipe_logic_status 同款；实测
// 29,97,20 的黄铜蒸汽输入仓变透明）。所以不能碰 renderState。
//
// ⚠ 也试过服务端 part.scheduleRenderUpdate()（→ level.blockEvent(…,1) → 客户端
// MetaMachineBlockEntity.triggerEvent(1) → 客户端 scheduleRenderUpdate → requestModelDataUpdate）：
// 日志确认 blockEvent 打到了，但截图像素比对显示画面完全没变（requestModelDataUpdate
// 不足以让 chunk section 重建）。所以改成客户端直接调 LevelRenderer.blockChanged。
//
// 方案：客户端每 10 tick 看玩家附近已加载的 chunk（±2 chunk = 5×5），找 definition id
// 含 `gmnh_brass_steam_` 的部件；getControllers().size()/isFormed() 与上次不同时，
// 调 mc.levelRenderer.blockChanged(level, pos, state, state, 3) → 标脏该 section → 重烘焙
// （此时 getControllers() 已是最新：空 → 默认黄铜纹理；非空 → 控制器 casing 纹理）。
//
// 只覆盖我们的黄铜蒸汽部件（原版 gtceu:steam_* 件在 7.0.2 也没有 IS_FORMED，definition
// 无法从 KubeJS 改，本脚本不处理它们）。
// 性能：每 10 tick × 25 chunk 的 blockEntities 迭代，有界、不扫全图。

const $PTR_MC = Java.loadClass('net.minecraft.client.Minecraft')

var gmnhPtrTicks = 0
var gmnhPtrLast = {}   // "x,y,z" -> "控制器数:isFormed"

ClientEvents.tick(event => {
    gmnhPtrTicks++
    if (gmnhPtrTicks % 10 !== 0) return
    try {
        let mc = $PTR_MC.getInstance()
        let level = mc.level
        if (level == null || mc.player == null) return
        let cx = (mc.player.blockX >> 4)
        let cz = (mc.player.blockZ >> 4)
        let chunkSource = level.getChunkSource()
        let next = {}
        let changed = 0
        for (let dx = -2; dx <= 2; dx++) {
            for (let dz = -2; dz <= 2; dz++) {
                let chunk = chunkSource.getChunkNow(cx + dx, cz + dz)
                if (chunk == null) continue
                let it = chunk.getBlockEntities().values().iterator()
                while (it.hasNext()) {
                    let be = it.next()
                    let m = null
                    try { m = be.getMetaMachine() } catch (e0) { m = null }
                    if (m == null) continue
                    let id = ''
                    try { id = '' + m.getDefinition().getId() } catch (e1) { continue }
                    if (id.indexOf('gmnh_brass_steam_') < 0) continue
                    let p = be.getBlockPos()
                    let key = p.getX() + ',' + p.getY() + ',' + p.getZ()
                    let st = m.getControllers().size() + ':' + m.isFormed()
                    next[key] = st
                    if (gmnhPtrLast[key] !== st) {
                        try {
                            try { m.scheduleRenderUpdate() } catch (e20) {}
                            let blockState = level.getBlockState(p)
                            mc.levelRenderer.blockChanged(level, p, blockState, blockState, 3)
                            changed++
                        } catch (e2) {
                            console.log('[GMNH] part texture refresh blockChanged ERR ' + e2)
                            try {
                                mc.levelRenderer.setSectionDirty(p.getX() >> 4, p.getY() >> 4, p.getZ() >> 4)
                            } catch (e3) { console.log('[GMNH] setSectionDirty ERR ' + e3) }
                        }
                    }
                }
            }
        }
        gmnhPtrLast = next
        if (changed > 0) console.log('[GMNH] part texture refresh (client): ' + changed + ' part(s) state changed')
    } catch (err) {
        console.log('[GMNH] part texture refresh (client) error: ' + err)
    }
})

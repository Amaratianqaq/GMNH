// GMNH · 结构检测工具（服务器端右键逻辑）
// 右键目标：gtceu 多方块控制器。未成型时在服务器线程调用 checkPatternWithLock()，
// 读取 MultiblockState 的 PatternError：错误坐标、该处当前方块、可接受候选方块。
// 说明：GTLCore 1.20.1 的 StructureDetection 会枚举整个 pattern 的全部错误；GTCEu 7.0.2
// 的 PatternError 只保存第一处不匹配。本工具指出这处错误，修正后再右键即可继续排查。
//
// 2026-12-30 深夜主创反馈“右键还是没用”后实机定位到两个坑：
// 1) 之前写 `if (event.block.level.isClientSide) return` → 在 KubeJS Rhino 里这个 Java boolean
//    的取值在 if 里会按 truthy 处理（打印出来却是 "false"），导致 handler 直接 return。
//    实测 BlockEvents.rightClicked 在 [KubeJS Server] Server thread 上触发，去掉该判断即可。
// 2) Rhino 对“块内 const”在函数多次调用时会报 `redeclaration of var ...`（例如 try 里的 const ok）。
//    本文件的回调内统一用 let，不用 const。
// 已在游戏里实机验证：手持 gmnh:structure_detector 右键未成型控制器 → 聊天栏有检测结果。
//
// 2026-12-31 主创要求改为“只检测、不打开机器 UI”+“用高亮边框显示问题方块位置”：
// - 只检测：BlockRightClickedKubeEvent（KubeJS）实现 KubeEvent，有 cancel(Context)。
//   KubeJS 的 KubeJSBlockEventHandler.rightClick 会把结果 EventResult.applyCancel(...) 应用到
//   NeoForge 的 PlayerInteractEvent.RightClickBlock → 右键被取消，机器 UI 不会打开。
//   ⚠ event.cancel() 会抛内部 EventExit 立刻终止当前 handler：所有聊天提示 + 高亮登记必须在
//   cancel 之前完成；cancel 也不能放进 try/catch 里（否则 EventExit 会被 JS 的 catch 吞掉）。
// - 高亮：ServerLevel.sendParticles(DustParticleOptions, x, y, z, 1, 0,0,0, 0) 沿该方块 12 条边
//   每边 SD_EDGE_STEPS 段撒亮红色 dust；ServerEvents.tick 每 2 tick 重画一次，持续 5 秒。
//   视觉/亮度/颜色是否满意按分工留给主创确认。

const $SDComponent = Java.loadClass('net.minecraft.network.chat.Component')
const $SDDust = Java.loadClass('net.minecraft.core.particles.DustParticleOptions')
const $SDVector3f = Java.loadClass('org.joml.Vector3f')

const SD_HIGHLIGHT_TICKS = 100   // 5 秒（20 tick/s）
const SD_HIGHLIGHT_EVERY = 2     // 每 2 tick 撒一次，避免粒子刷屏
const SD_EDGE_STEPS = 8          // 每条边 8 段 → 每帧 12×9 = 108 个点
const SD_DUST = new $SDDust(new $SDVector3f(1.0, 0.18, 0.08), 1.4)

// 当前活跃的高亮：[{ level, x, y, z, ticksLeft, age }]
var sdHighlights = []

function sdTell(player, text) {
    player.sendSystemMessage($SDComponent.literal(text))
}

// 沿方块 12 条边撒 dust 点；bounds 稍微外扩 0.02 避免和方块表面 z-fighting。
function sdDrawBox(level, bx, by, bz) {
    let eps = 0.02
    let x0 = bx - eps, y0 = by - eps, z0 = bz - eps
    let x1 = bx + 1 + eps, y1 = by + 1 + eps, z1 = bz + 1 + eps
    for (let i = 0; i <= SD_EDGE_STEPS; i++) {
        let t = i / SD_EDGE_STEPS
        let x = x0 + (x1 - x0) * t
        let y = y0 + (y1 - y0) * t
        let z = z0 + (z1 - z0) * t
        // 沿 X 的四条边
        level.sendParticles(SD_DUST, x, y0, z0, 1, 0.0, 0.0, 0.0, 0.0)
        level.sendParticles(SD_DUST, x, y0, z1, 1, 0.0, 0.0, 0.0, 0.0)
        level.sendParticles(SD_DUST, x, y1, z0, 1, 0.0, 0.0, 0.0, 0.0)
        level.sendParticles(SD_DUST, x, y1, z1, 1, 0.0, 0.0, 0.0, 0.0)
        // 沿 Y 的四条边
        level.sendParticles(SD_DUST, x0, y, z0, 1, 0.0, 0.0, 0.0, 0.0)
        level.sendParticles(SD_DUST, x1, y, z0, 1, 0.0, 0.0, 0.0, 0.0)
        level.sendParticles(SD_DUST, x0, y, z1, 1, 0.0, 0.0, 0.0, 0.0)
        level.sendParticles(SD_DUST, x1, y, z1, 1, 0.0, 0.0, 0.0, 0.0)
        // 沿 Z 的四条边
        level.sendParticles(SD_DUST, x0, y0, z, 1, 0.0, 0.0, 0.0, 0.0)
        level.sendParticles(SD_DUST, x1, y0, z, 1, 0.0, 0.0, 0.0, 0.0)
        level.sendParticles(SD_DUST, x0, y1, z, 1, 0.0, 0.0, 0.0, 0.0)
        level.sendParticles(SD_DUST, x1, y1, z, 1, 0.0, 0.0, 0.0, 0.0)
    }
}

function sdAddHighlight(level, pos) {
    let px = pos.getX(), py = pos.getY(), pz = pos.getZ()
    // 同一位置再次右键：刷新持续时间，不重复叠加
    for (let i = 0; i < sdHighlights.length; i++) {
        let h = sdHighlights[i]
        if (h.x === px && h.y === py && h.z === pz) {
            h.ticksLeft = SD_HIGHLIGHT_TICKS
            h.age = 0
            return
        }
    }
    sdHighlights.push({ level: level, x: px, y: py, z: pz, ticksLeft: SD_HIGHLIGHT_TICKS, age: 0 })
}

ServerEvents.tick(event => {
    if (sdHighlights.length === 0) return
    let keep = []
    for (let i = 0; i < sdHighlights.length; i++) {
        let h = sdHighlights[i]
        if (h.ticksLeft <= 0) continue
        h.ticksLeft--
        h.age++
        if (h.age % SD_HIGHLIGHT_EVERY === 0) sdDrawBox(h.level, h.x, h.y, h.z)
        keep.push(h)
    }
    sdHighlights = keep
})

// 检测主体。所有路径都在这里把该说的话说完、把高亮登记好；返回后调用方再 cancel。
function sdRunDetection(event, player) {
    try {
        let be = event.block.entity
        if (be == null) {
            sdTell(player, '§c[结构检测] 目标不是多方块控制器。请右键多方块主方块。')
            return
        }
        // 8.0：BlockEntity 与 MetaMachine 合并，event.block.entity 直接就是机器对象（没有 getMetaMachine）。
        let machine = be
        let state = null
        try { state = machine.getDefaultPatternState() } catch (err2) { state = null }
        if (state == null) {
            sdTell(player, '§c[结构检测] 目标不是多方块控制器。请右键多方块主方块。')
            return
        }

        if (machine.isFormed()) {
            sdTell(player, '§a[结构检测] 结构已成型。')
            return
        }

        let checked = machine.checkDefaultStructurePattern()
        // 8.0：isValid() 在 CheckState 枚举上（PatternState.getState().isValid()），PatternState 本身没有。
        if (checked.getState().isValid()) {
            sdTell(player, '§a[结构检测] 方块排列符合结构要求；等待控制器下一次自检就会成型。')
            return
        }

        let errs = checked.getErrors()
        if (errs.isEmpty()) {
            sdTell(player, '§c[结构检测] 结构不完整（未返回具体错误）。')
            return
        }

        let $PatternError = Java.loadClass('com.gregtechceu.gtceu.api.multiblock.error.PatternError')
        let err = errs.get(0)
        let pos = err.pos()
        let level = event.block.level

        // 全局数量约束类错误 -> pos 是 PatternError.CONTROLLER 这个魔数坐标，不是真实方块位置。
        let isGlobal = pos.equals($PatternError.CONTROLLER)
        if (!isGlobal) {
            let curBlock = level.getBlockState(pos).getBlock().getName().getString()
            sdTell(player, '§c[结构检测] 结构不完整：第一处错误在 ' + pos.getX() + ', ' + pos.getY() + ', ' + pos.getZ() + '（当前方块：' + curBlock + '）')
        } else {
            sdTell(player, '§c[结构检测] 结构不完整：问题属于全局数量约束（不对应单个方块位置）。')
        }

        let extra = ''
        try {
            let bs = err.getBlocks()
            let names = []
            for (let i = 0; i < bs.size() && names.length < 8; i++) names.push(bs.get(i).getName().getString())
            if (names.length > 0) extra = '该位置需要：' + names.join('、')
        } catch (eb) { }
        try { extra = '该位置需要带 ' + err.getPartAbilityName() + ' 能力的仓室' } catch (ea) { }
        if (extra !== '') sdTell(player, '§7' + extra)
        sdTell(player, '§7共 ' + errs.size() + ' 处问题。修正后再用本工具右键一次，可检查下一处；结构匹配后控制器会自检成型。')

        if (!isGlobal) {
            sdAddHighlight(level, pos)
            sdTell(player, '§7已用亮红色粒子边框标出该位置（约 5 秒）。')
        }
    } catch (err3) {
        sdTell(player, '§c[结构检测] 检测失败：' + err3)
    }
}

BlockEvents.rightClicked(event => {
    if (event.block == null) return

    let player = event.player
    // 从玩家该手的真实 ItemStack 判断手持物（event.item 在 KubeJS 这个版本的构造里不可靠）。
    let handItem = null
    try { handItem = player.getItemInHand(event.hand) } catch (heldErr) { return }
    if (handItem == null || handItem.isEmpty() || String(handItem.id) !== 'gmnh:structure_detector') return

    // 先检测、发聊天、登记高亮……
    sdRunDetection(event, player)

    // ……最后取消这次右键 → 不打开机器 UI。cancel() 抛内部 EventExit 立刻退出本 handler，
    // 所以它必须是本 handler 的最后一句，并且不能放在任何 try/catch 里面。
    event.cancel()
})

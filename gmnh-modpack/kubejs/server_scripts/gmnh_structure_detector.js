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

const $SDComponent = Java.loadClass('net.minecraft.network.chat.Component')

function sdTell(player, text) {
    player.sendSystemMessage($SDComponent.literal(text))
}

BlockEvents.rightClicked(event => {
    if (event.block == null) return

    let player = event.player
    // 从玩家该手的真实 ItemStack 判断手持物（event.item 在 KubeJS 这个版本的构造里不可靠）。
    let handItem = null
    try { handItem = player.getItemInHand(event.hand) } catch (heldErr) { return }
    if (handItem == null || handItem.isEmpty() || String(handItem.id) !== 'gmnh:structure_detector') return

    let be = event.block.entity
    let machine = null
    if (be != null) {
        try { machine = be.getMetaMachine() } catch (err) { machine = null }
    }

    let state = null
    try {
        state = machine.getMultiblockState()
    } catch (err2) {
        sdTell(player, '§c[结构检测] 目标不是多方块控制器。请右键多方块主方块。')
        return
    }
    if (state == null) {
        sdTell(player, '§c[结构检测] 目标不是多方块控制器。请右键多方块主方块。')
        return
    }

    try {
        if (machine.isFormed()) {
            sdTell(player, '§a[结构检测] 结构已成型。')
            return
        }

        let ok = machine.checkPatternWithLock()
        if (ok) {
            sdTell(player, '§a[结构检测] 方块排列符合结构要求；等待控制器下一次自检就会成型。')
            return
        }

        // 实际 7.0.2 jar 的 MultiblockState 没有 getError()，error 是 public 字段。
        let err = state.error
        if (err == null) {
            sdTell(player, '§c[结构检测] 结构不完整（未返回具体错误）。')
            return
        }

        let pos = err.getPos()
        let level = state.getWorld()
        let curBlock = level.getBlockState(pos).getBlock().getName().getString()
        sdTell(player, '§c[结构检测] 结构不完整：第一处错误在 ' + pos.getX() + ', ' + pos.getY() + ', ' + pos.getZ() + '（当前方块：' + curBlock + '）')

        let cands = err.getCandidates()
        let names = []
        if (cands != null) {
            for (let i = 0; i < cands.size() && names.length < 12; i++) {
                let list = cands.get(i)
                for (let j = 0; j < list.size() && names.length < 12; j++) {
                    let stack = list.get(j)
                    if (stack == null || stack.isEmpty()) continue
                    let nm = String(stack.getHoverName().getString())
                    if (names.indexOf(nm) < 0) names.push(nm)
                }
            }
        }
        if (names.length > 0) {
            sdTell(player, '§7该位置可接受：' + names.join('、') + (names.length >= 12 ? ' …（仅列前 12 个）' : ''))
        }
        sdTell(player, '§7修正后再用本工具右键一次，可检查下一处。结构匹配后控制器会自检成型。')
    } catch (err3) {
        sdTell(player, '§c[结构检测] 检测失败：' + err3)
    }
})

// GMNH · 结构检测工具（服务器端右键逻辑）
// 右键目标：gtceu 多方块控制器。未成型时在服务器线程调用 checkPatternWithLock()，
// 读取 MultiblockState 的 PatternError：错误坐标、该处当前方块、可接受候选方块。
// 说明：GTLCore 1.20.1 的 StructureDetection 会枚举整个 pattern 的全部错误；GTCEu 7.0.2
// 的 PatternError 只保存第一处不匹配。本工具指出这处错误，修正后再右键即可继续排查。

const $SDComponent = Java.loadClass('net.minecraft.network.chat.Component')

function sdTell(player, text) {
    player.sendSystemMessage($SDComponent.literal(text))
}

BlockEvents.rightClicked(event => {
    if (event.block == null) return
    if (event.block.level.isClientSide) return

    // KubeJS 2101.7.1 的 BlockRightClickedKubeEvent 构造时把 ItemStack 传成 null（字节码 aconst_null）→
    // event.item 永远是 null，不能用来判断手持物；要从玩家该手（event.hand）的真实 ItemStack 判断。
    let handItem = null
    try { handItem = event.player.getItemInHand(event.hand) } catch (heldErr) { return }
    if (handItem == null || handItem.isEmpty() || String(handItem.id) !== 'gmnh:structure_detector') return

    const player = event.player
    console.log('[GMNH-SD] right-click at ' + event.block.pos.getX() + ',' + event.block.pos.getY() + ',' + event.block.pos.getZ())
    const be = event.block.entity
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

        const ok = machine.checkPatternWithLock()
        if (ok) {
            sdTell(player, '§a[结构检测] 方块排列符合结构要求；等待控制器下一次自检就会成型。')
            return
        }

        const err = state.getError()
        if (err == null) {
            sdTell(player, '§c[结构检测] 结构不完整（未返回具体错误）。')
            return
        }

        const pos = err.getPos()
        const level = state.getWorld()
        const curBlock = level.getBlockState(pos).getBlock().getName().getString()
        sdTell(player, '§c[结构检测] 结构不完整：第一处错误在 ' + pos.getX() + ', ' + pos.getY() + ', ' + pos.getZ() + '（当前方块：' + curBlock + '）')

        const cands = err.getCandidates()
        const names = []
        if (cands != null) {
            for (let i = 0; i < cands.size() && names.length < 12; i++) {
                const list = cands.get(i)
                for (let j = 0; j < list.size() && names.length < 12; j++) {
                    const stack = list.get(j)
                    if (stack == null || stack.isEmpty()) continue
                    const nm = String(stack.getHoverName().getString())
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

// GMNH · 空储罐拆除保护（客户端）
//
// 上游 bug（GTCEu 7.0.2，issue #3710）：QuantumTankMachine.saveCustomPersistedData(tag, forDrop)
// 无条件 `tag.put("stored", stored.save(registries))`；空的量子储罐 / 创造模式储罐
// （CreativeTankMachine extends QuantumTankMachine）的 stored 为空 FluidStack，NeoForge
// FluidStack.save 会抛 "Cannot encode empty FluidStack"。
// 玩家手动拆方块时客户端 MultiPlayerGameMode.destroyBlock → ClientLevel.setBlock →
// BlockSnapshot.create → saveWithoutMetadata → 上述方法 → 崩溃/退出世界。
//
// 规避（本次实机验证）：客户端左键时判断这是不是“空储罐”；是就 cancel 这次
// PlayerInteractEvent.LeftClickBlock。加了 cancel 后左键该空罐不再崩溃（此前不处理时同一点击
// 2~3 秒后必定 crash）。并先发提示：先装入任意流体再拆，或用 /setblock x y z air 移除。
//
// 实测坑：
// - 客户端上这个空罐的 machine.getStored() 返回的是 **null**（不是 FluidStack.EMPTY）→ 必须把
//   null 也当空处理，否则会直接 return 不 cancel。
// - KubeJS 的 event.cancel() 会抛内部 EventExit 立即退出 handler → 提示必须在 cancel 之前发。
// - 非 QuantumTankMachine 没有 getStored()（调用会抛），catch 后 return 不影响普通机器。
// - Rhino 里 Java boolean 的 if 判断有 truthy 包装坑（检测工具已经踩过）；这里用显式比较。

const $TankGuardComponent = Java.loadClass('net.minecraft.network.chat.Component')

let gmnhTankGuardLastMsgAt = 0

BlockEvents.leftClicked(event => {
    if (event.block == null) return

    let machine = null
    try {
        let be = event.block.entity
        if (be == null) return
        // 8.0：BlockEntity 与 MetaMachine 合并，block.entity 直接就是机器（没有 getMetaMachine）
        machine = be
    } catch (e1) {
        return
    }
    if (machine == null) return

    let stored = null
    try {
        // 只有 QuantumTankMachine 及其子类（CreativeTankMachine）才有 getStored()。
        // 其它机器调用会抛异常 → 直接 return，不当成储罐处理。
        stored = machine.getStored()
    } catch (e2) {
        return
    }

    // 注意：客户端上这个空储罐的 getStored() 实际返回 null（不是 FluidStack.EMPTY）→ null 也按空处理。
    let empty = true
    if (stored != null) {
        try { empty = stored.isEmpty() } catch (e3) { return }
    }
    if (empty !== true) return

    // 提示必须在 event.cancel() 之前：cancel 会抛 EventExit 立刻结束 handler。
    let now = Date.now()
    if (now - gmnhTankGuardLastMsgAt > 1500) {
        gmnhTankGuardLastMsgAt = now
        let msg = '§c[保护] 空的量子/创造储罐直接拆会触发 GTCEu 7.0.2 空洞崩溃：' +
            '请先装入任意流体再拆；或用 /setblock <x> <y> <z> air 移除。'
        try { event.player.displayClientMessage($TankGuardComponent.literal(msg), false) } catch (e4) {}
    }

    event.cancel()
})

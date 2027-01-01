// GMNH · GTCEu 8.0 bloom 残留 workaround — server 侧信号
// GTCEu 8.0 SafeMode 的 bloom 顶点缓冲只在 chunk 卸载时 invalidate；
// 一个 section 里最后一个 emissive 方块被破坏后，这个 section 重建时不再产生 bloom quad，
// 旧 buffer 就永远留着（上游 #5421）。玩家破坏方块时通知同维度客户端刷新该 section 的 bloom。
BlockEvents.broken(event => {
    try {
        let block = event.block
        if (block == null) return
        let player = event.entity
        if (player == null) return
        let $CompoundTag = Java.loadClass('net.minecraft.nbt.CompoundTag')
        let tag = new $CompoundTag()
        tag.putInt('x', block.getX())
        tag.putInt('y', block.getY())
        tag.putInt('z', block.getZ())
        player.sendData('gmnh:bloom_refresh', tag)
    } catch (e) { console.log('[GMNH] bloom signal ERR ' + e) }
})

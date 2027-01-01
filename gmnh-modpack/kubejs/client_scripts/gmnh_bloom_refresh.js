// GMNH · GTCEu 8.0 bloom 残留 workaround — client 侧
// 收到 server 的方块破坏坐标后：清掉该 section 的 SafeMode bloom 缓存，再 setSectionDirty 重建。
// 重建时若 section 里还有 emissive 方块会重新生成 bloom；没有的话旧 buffer 也不再残留。见 gtceu #5421。
function gmnhBloomRefresh(x, y, z) {
    try {
        let mc = Java.loadClass('net.minecraft.client.Minecraft').getInstance()
        if (mc.level == null) return
        let $SectionPos = Java.loadClass('net.minecraft.core.SectionPos')
        let $SafeMode = Java.loadClass('com.gregtechceu.gtceu.client.bloom.BloomRenderer$SafeMode')
        let sx = x >> 4
        let sy = y >> 4
        let sz = z >> 4
        let sec = $SectionPos.of(sx, sy, sz)
        let vb = $SafeMode.BLOOM_BUFFERS.remove(sec)
        if (vb != null) vb.close()
        $SafeMode.BLOOM_BUFFER_BUILDERS.remove(sec)
        $SafeMode.BLOOM_BYTE_BUFFERS.remove(sec)
        $SafeMode.BLOOM_BUFFER_SORT_STATES.remove(sec)
        mc.levelRenderer.setSectionDirty(sx, sy, sz)
    } catch (e) { console.log('[GMNH] bloom refresh ERR ' + e) }
}

NetworkEvents.dataReceived('gmnh:bloom_refresh', event => {
    try {
        let d = event.data
        gmnhBloomRefresh(d.getInt('x'), d.getInt('y'), d.getInt('z'))
    } catch (e) { console.log('[GMNH] bloom refresh recv ERR ' + e) }
})

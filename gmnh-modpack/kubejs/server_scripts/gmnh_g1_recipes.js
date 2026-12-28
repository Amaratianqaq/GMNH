// GMNH · G1 钢阶段
// GTCEu 7.0.2 自带 18 条 primitive_blast_furnace 炼钢配方（1 铁 + 1 焦炭/煤/木炭，75 秒起），
// 比主创确认的 GTNH 节奏（1 铁 + 2 焦炭 = 240 秒，煤/木炭 = 360 秒）快很多。
// 这里只移除 gtceu: 命名空间下这些内置钢配方；gmnh: 的三条替代配方（JSON）保留。
// 真实 ID 形如 gtceu:primitive_blast_furnace/steel_from_coke_gem（带类型路径前缀）。
ServerEvents.recipes(event => {
    event.remove({ id: /^gtceu:primitive_blast_furnace\/steel_from_/ })
})

// GMNH · 让 KubeJS 的 gmnh: overlay 纹理被 WorkableOverlays 的 ExistingFileHelper 看到
//
// 问题：GTMachineModels.createWorkableCasingMachineModel → WorkableOverlays.get(base, efh)
// 会用 GTBlockstateProvider.TEXTURE 对 overlay_front/_active/_emissive 等逐个调用
// ExistingFileHelper.exists(...)。KubeJS 的 RuntimeBlockStateProvider 用的是 datagen
// 的 ExistingFileHelper（只认识原版/模组 jar），看不到 kubejs/assets/gmnh 的新 overlay，
// 所以 workableCasingModel 会把正面 overlay 当空 —— casing 正常但炉口/总线图案不见。
//
// 解法：在 gtceu:machine 注册回调里（模型生成之前）调用
//   GTKubeJSPlugin.RUNTIME_BLOCKSTATE_PROVIDER.getExistingFileHelper()
//       .trackGenerated(RL, GTBlockstateProvider.TEXTURE)
// 把 gmnh:block/machines/<machine>/overlay_front{,_active,_emissive,_active_emissive}
// 登记为 generated texture；之后 WorkableOverlays.get 的 exists() 才能通过。
// 只登记 gmnh 自己的 overlay，不触碰任何 gtceu: 原版资源。

StartupEvents.registry('gtceu:machine', event => {
    const $GTKubeJSPlugin = Java.loadClass('com.gregtechceu.gtceu.integration.kjs.GTKubeJSPlugin')
    const $RL = Java.loadClass('net.minecraft.resources.ResourceLocation')
    const $PackType = Java.loadClass('net.minecraft.server.packs.PackType')

    const helper = $GTKubeJSPlugin.RUNTIME_BLOCKSTATE_PROVIDER.getExistingFileHelper()
    // 不用 (RL, IResourceType) 重载：Rhino 会在 (RL, PackType) / (RL, IResourceType)
    // 之间报 ambiguous；改为 4 参数重载（与 GTBlockstateProvider.TEXTURE 等价的参数）。
    const SUFFIX = '.png'
    const PREFIX = 'textures'
    const bases = [
        'gmnh:block/machines/brass_overpressure_furnace',
        'gmnh:block/machines/grace_refining_tower',
        'gmnh:block/machines/brass_steam_input_bus',
        'gmnh:block/machines/brass_steam_output_bus',
        'gmnh:block/machines/brass_steam_input_hatch',
    ]
    const suffixes = ['', '_active', '_emissive', '_active_emissive']

    const probe = $RL.parse(bases[0] + '/overlay_front')
    const before = helper.exists(probe, $PackType.CLIENT_RESOURCES, SUFFIX, PREFIX)
    let n = 0
    for (const base of bases) {
        for (const suffix of suffixes) {
            helper.trackGenerated($RL.parse(base + '/overlay_front' + suffix), $PackType.CLIENT_RESOURCES, SUFFIX, PREFIX)
            n++
        }
    }
    const after = helper.exists(probe, $PackType.CLIENT_RESOURCES, SUFFIX, PREFIX)
    console.log('[GMNH] tracked ' + n + ' gmnh overlay textures; exists before=' + before + ' after=' + after)
})

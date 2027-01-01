// GMNH · 魔法金属 T0（主世界）：山铜 Orichalcum / 精金 Adamant / 秘银 Mithril
// 设定见 docs/design/magic-metals.md（主创确认：一族金属、六种 T0/T1；第一版只做矿石/粗矿/锭/粉基础链）
// 2027-01-02 修正：GTCEu 8.0 的 ore_vein 是 datapack registry，不在 startup 的 RegisterEvent 里。
// 矿脉定义已移到 server_scripts/gmnh_magic_veins.js 的 ServerEvents.registry('gtceu:ore_vein', …)。
GTCEuStartupEvents.registry('gtceu:material', event => {
    const $MaterialFlags = Java.loadClass('com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialFlags')
    const $MaterialIconSet = Java.loadClass('com.gregtechceu.gtceu.api.data.chemical.material.info.MaterialIconSet')

    function make(name, en, color, secColor) {
        event.create('gtceu:' + name)
            .langValue(en)
            .ingot()
            .ore()
            .color(color).secondaryColor(secColor)
            .iconSet($MaterialIconSet.METALLIC)
            .flags(
                $MaterialFlags.GENERATE_PLATE,
                $MaterialFlags.GENERATE_ROD,
                $MaterialFlags.GENERATE_LONG_ROD,
                $MaterialFlags.GENERATE_BOLT_SCREW
            )
    }

    make('orichalcum', 'Orichalcum', 0xD97736, 0x8A3F16)
    make('adamant', 'Adamant', 0x7FA6A6, 0x3E5C63)
    make('mithril', 'Mithril', 0xC7D2E0, 0x6E86A8)
})

// 主世界三条魔法矿脉定义在 server_scripts/gmnh_magic_veins.js（见文件头说明）。

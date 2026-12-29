# GMNH · 黄铜贴图候选 v1

**状态：主创已确认“可以有”（2026-12-28），已替换 `gmnh-modpack/kubejs/assets/gmnh/` 的旧占位稿并同步测试实例。2026-12-29 加入三组黄铜蒸汽部件 overlay（`build_part_overlays.py`）；2026-12-29 晚加入炉泪精炼塔砖 `grace_tower_brick.png`（bricked_bronze/bottom → BRASS 前 7 阶）。**

先看 [preview.png](preview.png)（1320×930，放大 15× 的对比预览）。

## 这版怎么画的

以 GTCEu 7.0.2 原版贴图为**构图参考**，只重映射 bronze 的 8 级明度到新的黄铜色阶（不修改、不覆盖任何 `gtceu:` 文件）：

| GMNH 候选 | 参考的原版构图 | 处理 |
|---|---|---|
| `brass_overpressure_casing.png`（炉壁，cube_all） | `casings/steam/bronze/top.png` | bronze 8 阶 → 黄铜 8 阶 |
| `grace_tower_brick.png`（炉泪精炼塔砖，cube_all） | `casings/steam/bricked_bronze/bottom.png` | 砖面 7 级明度 → BRASS 前 7 阶 |
| 黄铜超压熔炉正面四态 | `multiblock/steam_oven/overlay_front*.png` | 炉口边框 bronze → 黄铜；内部灰/火色保留 |
| 炉泪精炼塔正面四态 | `multiblock/steam_grinder/overlay_front*.png` | 机械窗边框 bronze → 黄铜；active 取原 16×64 动画的第 0 帧（静态候选） |

塔的 `overlay_front_active.png` 原本是 4 帧动画（16×64 + mcmeta），候选先用静态首帧；若定稿可再恢复完整动画。

## 黄铜 8 阶色板

`#5D421B → #6F511F → #866226 → #9B732C → #B18535 → #C6983F → #DCAE4A → #F4C75A`

它沿用原 bronze 8 阶的明度顺序（85→157 附近），把色相推到更黄、略提饱和；参考了 GTCEu 自己的 brass 材质色 `#FFE36E / #935828`。
试过三组：A 太橄榄、C 接近过曝，选 B（见 `.tmp_ref/brass_palette_options.png`，临时文件、未入库）。

## 目录

```
assets/gmnh/textures/block/...        已应用的贴图（路径与最终资产一致）
preview.png                            预览：候选 + 原版对照 + 色板（主创确认时的候选版）
build_brass_v1.py                      生成脚本（读 .tools/gtceu-7.0.2-assets 的参考图）
build_part_overlays.py                 三组黄铜蒸汽部件（输入/输出总线、输入仓）overlay
```

`build_brass_v1.py` / `build_part_overlays.py` 依赖 `.tools/gtceu-7.0.2-assets/` 里的已解压 GTCEu 参考（外部缓存，不在 git 里）。

## 应用状态（2026-12-29）

已把 `assets/gmnh/textures/...` 复制到 `gmnh-modpack/kubejs/assets/gmnh/textures/...` 并同步测试实例。另在 2026-12-29 新增三组蒸汽部件 overlay；部件机器与 `trackGenerated` 见 gmnh-modpack README 的“纹理拼接”小节。原版 GTCEu 仍保持不动。

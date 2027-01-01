package gmnh.addon;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config: independent magic-vein layer toggle (separate from GTCEu's ore_veins). */
public final class GmnhConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    public static final ModConfigSpec.BooleanValue SHOW_MAGIC_VEINS = BUILDER
            .comment("Show magic metal veins + unlocked star runes on the FTB Chunks map (independent from GT ore_veins).")
            .define("show_magic_veins", true);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private GmnhConfig() {}

    public static boolean showMagicVeins() {
        try {
            return SHOW_MAGIC_VEINS.get();
        } catch (Throwable t) {
            return true;
        }
    }

    public static void toggleMagicVeins() {
        boolean next = !showMagicVeins();
        SHOW_MAGIC_VEINS.set(next);
        SHOW_MAGIC_VEINS.save();
    }
}

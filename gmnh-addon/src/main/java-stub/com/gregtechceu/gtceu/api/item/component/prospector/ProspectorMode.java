package com.gregtechceu.gtceu.api.item.component.prospector;

import brachy.modularui.api.drawable.IDrawable;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.List;

/**
 * COMPILE-TIME STUB ONLY. Never packaged into the addon jar.
 *
 * <p>The real GTCEu class has a package-private constructor. The addon declares an access
 * transformer (META-INF/accesstransformer.cfg) to widen it to public at runtime, but javac
 * cannot see access transformers, so compilation uses this copy (with a public constructor)
 * placed before the GTCEu jar on the compile classpath. The method signatures mirror GTCEu
 * 1.21.1-8.0.0-SNAPSHOT so {@code MagicOreMode} overrides the real methods at runtime.</p>
 */
public abstract class ProspectorMode<T> {
    public static ProspectorMode<com.mojang.datafixers.util.Either<
            com.gregtechceu.gtceu.api.data.chemical.material.Material,
            net.minecraft.world.level.block.state.BlockState>> ORE;
    public final String unlocalizedName;
    public final int cellSize;

    public ProspectorMode(String unlocalizedName, int cellSize) {
        this.unlocalizedName = unlocalizedName;
        this.cellSize = cellSize;
    }

    public abstract void scan(T[][][] storage, LevelChunk chunk);

    public abstract int getItemColor(T item);

    public abstract IDrawable getItemIcon(T item);

    public abstract Component getDescription(T item);

    public abstract String getUniqueId(T item);

    public abstract void serialize(T item, FriendlyByteBuf buf);

    public abstract T deserialize(FriendlyByteBuf buf);

    public abstract Class<T> getItemClass();

    public abstract void appendTooltips(List<T[]> items, List<Component> tooltips, String selected);
}

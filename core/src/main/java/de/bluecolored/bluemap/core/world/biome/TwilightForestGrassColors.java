/*
 * This file is part of BlueMap, licensed under the MIT License (MIT).
 *
 * Copyright (c) Blue (Lukas Rieger) <https://bluecolored.de>
 * Copyright (c) contributors
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package de.bluecolored.bluemap.core.world.biome;

import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.util.math.Color;
import de.bluecolored.bluemap.core.world.block.BlockAccess;

/**
 * The grass-color-modifiers The Twilight Forest registers in code (twilightforest.world.components.BiomeGrassColors),
 * so its biomes get the same grass-colors on the map as in the game.
 */
public final class TwilightForestGrassColors {

    private static final String NAMESPACE = "twilightforest";

    // ((GrassColor.get(0.8, 0.9) & 0xfefefe) + 0x4e0e4e) / 2, with the vanilla grass-colormap
    public static final GrassColorModifier SWAMP = new GrassColorModifier.Impl(new Key(NAMESPACE, "swamp"),
            (BlockAccess unused, Color color) -> color.set(0xff5c694e, true));

    // ((GrassColor.get(0.7, 0.8) & 0xfefefe) + 0x1e0e4e) / 2, with the vanilla grass-colormap
    public static final GrassColorModifier DARK_FOREST = new GrassColorModifier.Impl(new Key(NAMESPACE, "dark_forest"),
            (BlockAccess unused, Color color) -> color.set(0xff4b6754, true));

    public static final GrassColorModifier DARK_FOREST_CENTER = new GrassColorModifier.Impl(new Key(NAMESPACE, "dark_forest_center"),
            (BlockAccess block, Color color) -> {
                double noise = GrassColorModifier.SWAMP_GRASS_NOISE.getValue(block.getX() * 0.0225, block.getZ() * 0.0225);
                color.set(noise < -0.2 ? 0xff667540 : 0xff554114, true);
            });

    public static final GrassColorModifier SPOOKY_FOREST = new GrassColorModifier.Impl(new Key(NAMESPACE, "spooky_forest"),
            (BlockAccess block, Color color) -> {
                double noise = (GrassColorModifier.SWAMP_GRASS_NOISE.getValue(block.getX() * 0.0225, block.getZ() * 0.0225) + 1.0) / 2.0;
                color.set(blend(0xc45123, 0xb1c423, noise > 0.6 ? noise * 0.1 : noise) | 0xff000000, true);
            });

    public static final GrassColorModifier ENCHANTED_FOREST = new GrassColorModifier.Impl(new Key(NAMESPACE, "enchanted_forest"),
            (BlockAccess block, Color color) ->
                    color.set(((color.getInt() & 0xffff00) + enchantedColor(block.getX(), block.getZ())) | 0xff000000, true));

    private static int enchantedColor(int x, int z) {
        int cx = 256 * Math.round((x - 8) / 256f) + 8;
        int cz = 256 * Math.round((z - 8) / 256f) - 8;
        int dist = (int) (float) Math.sqrt((float) ((cx - x) * (cx - x) + (cz - z) * (cz - z)));
        int color = dist * 64;
        color %= 512;
        if (color > 255) color = 511 - color;
        return 255 - color;
    }

    private static int blend(int a, int b, double ratio) {
        int mask1 = 0x00ff00ff;
        int mask2 = 0xff00ff00;
        int f2 = (int) (256 * ratio);
        int f1 = 256 - f2;
        return (((a & mask1) * f1 + (b & mask1) * f2) >> 8) & mask1 | (((a & mask2) * f1 + (b & mask2) * f2) >> 8) & mask2;
    }

    private TwilightForestGrassColors() {}

}

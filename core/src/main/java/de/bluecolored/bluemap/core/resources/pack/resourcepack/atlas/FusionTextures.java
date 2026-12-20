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
package de.bluecolored.bluemap.core.resources.pack.resourcepack.atlas;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import org.jetbrains.annotations.Nullable;

import java.awt.image.BufferedImage;
import java.util.Locale;

/**
 * Connected textures of the mod Fusion (used e.g. by Rechiseled): the png is a sheet with a tile for every way a
 * block can connect to its neighbours, described in the texture's mcmeta:
 * <pre>{"fusion": {"type": "connecting", "layout": "full"}}</pre>
 * BlueMap doesn't connect textures, so it uses the tile of a block without connections, which is the top-left
 * tile in every layout. Without this the whole sheet was squeezed onto each face.
 */
final class FusionTextures {

    private FusionTextures() {}

    static BufferedImage unconnectedTile(BufferedImage image, @Nullable JsonObject meta) {
        if (meta == null) return image;
        JsonElement fusionElement = meta.get("fusion");
        if (fusionElement == null || !fusionElement.isJsonObject()) return image;
        JsonObject fusion = fusionElement.getAsJsonObject();

        String type = string(fusion, "type", "");
        if (!type.equals("connecting") && !type.equals("fusion:connecting")) return image;

        // tiles per row and column of the layouts, see Fusion's ConnectingTextureLayout
        int columns, rows;
        switch (string(fusion, "layout", "full").toLowerCase(Locale.ROOT)) {
            case "horizontal" -> { columns = 4; rows = 1; }
            case "simple" -> { columns = 4; rows = 4; }
            case "vertical" -> { columns = 1; rows = 4; }
            case "compact" -> { columns = 5; rows = 1; }
            default -> { columns = 8; rows = 8; }
        }

        int width = image.getWidth() / columns, height = image.getHeight() / rows;
        if (width <= 0 || height <= 0) return image;
        return image.getSubimage(0, 0, width, height);
    }

    private static String string(JsonObject object, String key, String fallback) {
        JsonElement element = object.get(key);
        return element != null && element.isJsonPrimitive() ? element.getAsString() : fallback;
    }

}

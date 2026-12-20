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
package de.bluecolored.bluemap.forge;

import com.github.benmanes.caffeine.cache.LoadingCache;
import de.bluecolored.bluecommands.brigadier.BrigadierBridge;
import de.bluecolored.bluemap.common.commands.BrigadierExecutionHandler;
import de.bluecolored.bluemap.common.commands.Commands;
import de.bluecolored.bluemap.common.plugin.Plugin;
import de.bluecolored.bluemap.common.serverinterface.Player;
import de.bluecolored.bluemap.common.serverinterface.Server;
import de.bluecolored.bluemap.common.serverinterface.ServerEventListener;
import de.bluecolored.bluemap.common.serverinterface.ServerWorld;
import de.bluecolored.bluemap.core.logger.Logger;
import de.bluecolored.bluemap.core.util.Caches;
import de.bluecolored.bluemap.core.util.Key;
import de.bluecolored.bluemap.core.world.BlockState;
import de.bluecolored.bluemap.core.world.biome.GrassColorModifier;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import com.mojang.serialization.JsonOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import com.google.gson.JsonObject;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.network.NetworkConstants;
import org.apache.logging.log4j.LogManager;

import java.io.IOException;
import java.nio.file.Path;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Mod(Plugin.PLUGIN_ID)
public class ForgeMod implements Server {

    private final Plugin pluginInstance;
    private MinecraftServer serverInstance = null;

    private final ForgeEventForwarder eventForwarder;
    private final LoadingCache<ServerLevel, ServerWorld> worlds;

    private int playerUpdateIndex = 0;
    private final Map<UUID, Player> onlinePlayerMap;
    private final List<ForgePlayer> onlinePlayerList;

    public ForgeMod() {
        Logger.global.clear();
        Logger.global.put(new Log4jLogger(LogManager.getLogger(Plugin.PLUGIN_NAME)));

        this.onlinePlayerMap = new ConcurrentHashMap<>();
        this.onlinePlayerList = Collections.synchronizedList(new ArrayList<>());

        this.pluginInstance = new Plugin("forge", this);

        this.eventForwarder = new ForgeEventForwarder();
        this.worlds = Caches.with()
                .weakKeys()
                .maximumSize(1000)
                .build(ForgeWorld::new);

        MinecraftForge.EVENT_BUS.register(this);
        MinecraftForge.EVENT_BUS.register(this.eventForwarder);

        //Make sure the mod being absent on the other network side does not cause the client to display the server as incompatible
        ModLoadingContext.get().registerExtensionPoint(
                IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(
                        () -> NetworkConstants.IGNORESERVERONLY,
                        (a, b) -> true
                )
        );
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        this.serverInstance = event.getServer();
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        //register commands
        BrigadierBridge.createCommandNodes(
                Commands.create(pluginInstance),
                new BrigadierExecutionHandler(pluginInstance),
                (CommandSourceStack forgeSource) -> new ForgeCommandSource(this, forgeSource)
        ).forEach(event.getDispatcher().getRoot()::addChild);
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        //save worlds to generate level.dat files
        serverInstance.saveAllChunks(false, true, true);

        new Thread(() -> {
            Logger.global.logInfo("Loading...");

            try {
                pluginInstance.load();
                if (pluginInstance.isLoaded()) Logger.global.logInfo("Loaded!");
            } catch (IOException e) {
                Logger.global.logError("Failed to load bluemap!", e);
                pluginInstance.unload();
            }
        }, "BlueMap-Plugin-Loading").start();
    }

    @SubscribeEvent
    public void onServerStopping(ServerStoppingEvent event) {
        pluginInstance.unload();
        Logger.global.logInfo("BlueMap unloaded!");
    }

    @SubscribeEvent
    public void onTick(ServerTickEvent evt) {
        if (evt.phase != TickEvent.Phase.END) return;
        try {
            updateSomePlayers();
        } catch (RuntimeException e) {
            Logger.global.logError("Exception trying to update players", e);
        }
    }

    @Override
    public String getMinecraftVersion() {
        return SharedConstants.getCurrentVersion().getName();
    }

    @Override
    public void registerListener(ServerEventListener listener) {
        eventForwarder.addEventListener(listener);
    }

    @Override
    public void unregisterAllListeners() {
        eventForwarder.removeAllListeners();
    }

    @Override
    public Collection<ServerWorld> getLoadedServerWorlds() {
        Collection<ServerWorld> loadedWorlds = new ArrayList<>(3);
        for (ServerLevel serverWorld : serverInstance.getAllLevels()) {
            loadedWorlds.add(worlds.get(serverWorld));
        }
        return loadedWorlds;
    }

    @SuppressWarnings("unchecked")
    @Override
    public Optional<ServerWorld> getServerWorld(Object world) {

        if (world instanceof String) {
            ResourceLocation identifier = ResourceLocation.tryParse((String) world);
            if (identifier != null) world = serverInstance.getLevel(ResourceKey.create(Registry.DIMENSION_REGISTRY, identifier));
        }

        if (world instanceof ResourceKey) {
            try {
                world = serverInstance.getLevel((ResourceKey<Level>) world);
            } catch (ClassCastException ignored) {}
        }

        if (world instanceof ServerLevel)
            return Optional.of(getServerWorld((ServerLevel) world));

        return Optional.empty();
    }

    public ServerWorld getServerWorld(ServerLevel world) {
        return worlds.get(Objects.requireNonNull(world));
    }

    @Override
    public Path getConfigFolder() {
        return Path.of("config", "bluemap");
    }

    @Override
    public Optional<Path> getModsFolder() {
        return Optional.of(Path.of("mods"));
    }

    @SubscribeEvent
    public void onPlayerJoin(PlayerLoggedInEvent evt) {
        if (!(evt.getEntity() instanceof ServerPlayer serverPlayer)) return;

        ForgePlayer player = new ForgePlayer(serverPlayer, this);
        onlinePlayerMap.put(player.getUuid(), player);
        onlinePlayerList.add(player);
    }

    @SubscribeEvent
    public void onPlayerLeave(PlayerLoggedOutEvent evt) {
        var player = evt.getEntity();
        if (!(player instanceof ServerPlayer)) return;

        UUID playerUUID = player.getUUID();
        onlinePlayerMap.remove(playerUUID);
        synchronized (onlinePlayerList) {
            onlinePlayerList.removeIf(p -> p.getUuid().equals(playerUUID));
        }
    }

    public MinecraftServer getServer() {
        return this.serverInstance;
    }

    public Plugin getPlugin() {
        return this.pluginInstance;
    }

    @Override
    public Map<UUID, Player> getOnlinePlayers() {
        return onlinePlayerMap;
    }

    @Override
    public Map<Key, BlockState> getDefaultBlockstates() {
        Map<Key, BlockState> blockstates = new HashMap<>();
        for (Block block : Registry.BLOCK) {
            ResourceLocation id = Registry.BLOCK.getKey(block);
            Key key = new Key(id.getNamespace(), id.getPath());

            Map<String, String> properties = new HashMap<>();
            block.defaultBlockState().getValues().forEach((property, value) ->
                    properties.put(property.getName(), getValueName(property, value)));

            blockstates.put(key, new BlockState(key, properties));
        }
        return blockstates;
    }

    @Override
    public @Nullable Map<String, String> getServerData() {
        MinecraftServer server = this.serverInstance;
        if (server == null) return null;

        Map<String, String> files = new HashMap<>();

        // dimension-types: mods like Blue Skies register them in code, so no datapack has them
        Registry<DimensionType> dimensionTypes = server.registryAccess().registryOrThrow(Registry.DIMENSION_TYPE_REGISTRY);
        for (Map.Entry<ResourceKey<DimensionType>, DimensionType> entry : dimensionTypes.entrySet()) {
            ResourceLocation id = entry.getKey().location();
            DimensionType.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, entry.getValue())
                    .resultOrPartial(error -> Logger.global.logDebug("Failed to encode dimension-type '" + id + "': " + error))
                    .ifPresent(json -> files.put(dataPath(id, "dimension_type"), json.toString()));
        }

        // biomes: mods like Twilight Forest register them in code, BlueMap needs their climate and colors
        Registry<Biome> biomes = server.registryAccess().registryOrThrow(Registry.BIOME_REGISTRY);
        for (Map.Entry<ResourceKey<Biome>, Biome> entry : biomes.entrySet()) {
            ResourceLocation id = entry.getKey().location();
            try {
                files.put(dataPath(id, "worldgen/biome"), encodeBiome(entry.getValue()).toString());
            } catch (RuntimeException ex) {
                Logger.global.logDebug("Failed to encode biome '" + id + "': " + ex);
            }
        }

        // dimensions: some (like ae2:spatial_storage) are created at runtime and are missing in the world-data
        for (ServerLevel level : server.getAllLevels()) {
            ResourceLocation id = level.dimension().location();
            JsonObject json = new JsonObject();
            json.addProperty("type", level.dimensionTypeId().location().toString());
            files.put(dataPath(id, "dimension"), json.toString());
        }

        return files;
    }

    private static String dataPath(ResourceLocation id, String folder) {
        return "data/" + id.getNamespace() + "/" + folder + "/" + id.getPath() + ".json";
    }

    /**
     * Only what BlueMap reads from a biome: its climate and colors
     */
    private static JsonObject encodeBiome(Biome biome) {
        JsonObject json = new JsonObject();
        json.addProperty("temperature", biome.getBaseTemperature());
        json.addProperty("downfall", biome.getDownfall());

        BiomeSpecialEffects specialEffects = biome.getSpecialEffects();
        JsonObject effects = new JsonObject();
        effects.addProperty("water_color", specialEffects.getWaterColor());
        specialEffects.getFoliageColorOverride().ifPresent(color -> effects.addProperty("foliage_color", color));
        specialEffects.getGrassColorOverride().ifPresent(color -> effects.addProperty("grass_color", color));
        // mods can add their own modifiers, BlueMap only knows (and draws) the vanilla ones
        String grassColorModifier = specialEffects.getGrassColorModifier().getSerializedName();
        if (GrassColorModifier.REGISTRY.get(Key.parse(grassColorModifier, Key.MINECRAFT_NAMESPACE)) != null)
            effects.addProperty("grass_color_modifier", grassColorModifier);
        json.add("effects", effects);

        return json;
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> String getValueName(Property<T> property, Comparable<?> value) {
        return property.getName((T) value);
    }

    /**
     * Only update some of the online players each tick to minimize performance impact on the server-thread.
     * Only call this method on the server-thread.
     */
    private void updateSomePlayers() {
        synchronized (onlinePlayerList) {
            int onlinePlayerCount = onlinePlayerList.size();
            if (onlinePlayerCount == 0) return;

            int playersToBeUpdated = onlinePlayerCount / 20; //with 20 tps, each player is updated once a second
            if (playersToBeUpdated == 0) playersToBeUpdated = 1;

            for (int i = 0; i < playersToBeUpdated; i++) {
                playerUpdateIndex++;
                if (playerUpdateIndex >= 20 && playerUpdateIndex >= onlinePlayerCount) playerUpdateIndex = 0;

                if (playerUpdateIndex < onlinePlayerCount) {
                    onlinePlayerList.get(playerUpdateIndex).update();
                }
            }
        }
    }

}

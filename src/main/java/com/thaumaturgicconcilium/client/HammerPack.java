package com.thaumaturgicconcilium.client;

import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The built-in resource pack that shows the Pontifex's Hammer as a 3D model in the hand. A client pack that is not
 * required starts turned off, so the pack is put in the selected list once, on the first start that has it. A marker file
 * in the config folder remembers that, and from then on the player's own choice in the resource pack screen stands.
 */
final class HammerPack {
    private static final Logger LOGGER = LoggerFactory.getLogger(HammerPack.class);
    private static final String PATH = "resourcepacks/hammer_3d";
    private static final String MOD_RESOURCES = "mod_resources";
    private static boolean turnedOn;

    private HammerPack() {
    }

    static void init(IEventBus modBus) {
        modBus.addListener(HammerPack::addPack);
        NeoForge.EVENT_BUS.addListener(HammerPack::remember);
    }

    private static void addPack(AddPackFindersEvent event) {
        if (event.getPackType() != PackType.CLIENT_RESOURCES) {
            return;
        }
        event.addPackFinders(ThaumaturgicConcilium.id(PATH), PackType.CLIENT_RESOURCES,
                Component.literal("Pontifex's Hammer 3D"), PackSource.BUILT_IN, false, Pack.Position.TOP);
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.options == null || Files.exists(marker())) {
            return;
        }
        // The game reads this list right after the event. The mods' own resources have to sit below the pack, or they hide it.
        List<String> selected = minecraft.options.resourcePacks;
        String id = "mod/" + ThaumaturgicConcilium.id(PATH);
        if (!selected.contains(id)) {
            if (!selected.contains(MOD_RESOURCES)) {
                selected.add(MOD_RESOURCES);
            }
            selected.add(selected.indexOf(MOD_RESOURCES) + 1, id);
        }
        turnedOn = true;
    }

    /**
     * Saved after the first screen of the finished game opens, not at the end of mod loading. The options file also holds key
     * bindings, and the player's keys for mods are only read back by a task queued after mod loading. A save before that
     * task resets them. The screen can open in the same frame, so the save is queued too and always runs behind it.
     */
    private static void remember(ScreenEvent.Opening event) {
        if (!turnedOn) {
            return;
        }
        turnedOn = false;
        Minecraft.getInstance().tell(() -> {
            Minecraft.getInstance().options.save();
            try {
                Files.writeString(marker(), "The 3D Pontifex's Hammer resource pack was turned on once. "
                        + "Turn it on or off in the resource pack screen. Delete this file to turn it on again at the next start.\n");
            } catch (IOException e) {
                LOGGER.warn("Could not write {}", marker(), e);
            }
        });
    }

    private static Path marker() {
        return FMLPaths.CONFIGDIR.get().resolve("thaumaturgicconcilium-hammer-pack.txt");
    }
}

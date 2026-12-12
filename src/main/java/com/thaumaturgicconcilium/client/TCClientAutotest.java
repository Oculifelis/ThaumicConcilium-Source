package com.thaumaturgicconcilium.client;

import com.mojang.logging.LogUtils;
import java.io.File;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import com.thaumaturgicconcilium.ThaumaturgicConcilium;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.slf4j.Logger;

/**
 * Development-only automated client check, inert unless the JVM runs with -Dthaumaturgicconcilium.autotest (only the Gradle dev run
 * passes it with -Pautotest, see build.gradle and tools/run_client_test.sh). It makes a fresh creative superflat world
 * "tctest", sets out tinted Destabilized Crystals and summons every new entity (checks the client renderers), takes
 * one screenshot, logs "TCTEST" lines and stops the client.
 */
@EventBusSubscriber(modid = ThaumaturgicConcilium.MODID, value = Dist.CLIENT)
public final class TCClientAutotest {
    private static final String MODE = System.getProperty("thaumaturgicconcilium.autotest");
    private static final Logger LOG = LogUtils.getLogger();
    private static final String WORLD = "tctest";
    /** Gallery mode: -Pautotest=gallery, or gallery:<id part>,<id part> for only the matching subjects. */
    private static final boolean GALLERY = MODE != null && MODE.startsWith("gallery");
    private static final java.util.List<String> GALLERY_ONLY = MODE != null && MODE.startsWith("gallery:")
        ? java.util.List.of(MODE.substring(8).split(",")) : java.util.List.of();
    /** Ticks after the scene is built before the first subject, so the spectator camera has settled. */
    private static final int WARMUP = 40;
    /** Held mode: -Pautotest=held or held:<item id> (default the Drainage Syringe). */
    private static final boolean SYRINGE = MODE != null && (MODE.startsWith("held") || MODE.startsWith("worn:"));
    /** Worn mode: -Pautotest=worn:<item id>, the held shots with the item also worn in the head slot (third person shows it on the head). */
    private static final boolean WORN = MODE != null && MODE.startsWith("worn:");
    private static final boolean MILL = "mill".equals(MODE);
    private static final String HELD = MODE != null && (MODE.startsWith("held:") || MODE.startsWith("worn:")) ? MODE.substring(5) : "thaumaturgicconcilium:drainage_syringe";
    /** Priest mode: -Pautotest=priest, the Crimson High Priest's flames and taint fumes at rest and chanting. */
    private static final boolean PRIEST = "priest".equals(MODE);
    /** Merge mode: -Pautotest=merge, review shots of the research tab, the creative tab and the Crimson Bulwark. */
    /** Soaps mode: -Pautotest=soaps, the merge shots and then each washing soap used once (tcsoap_*.png). */
    private static final boolean SOAPS = "soaps".equals(MODE);
    private static final boolean MERGE = "merge".equals(MODE) || SOAPS;
    /** Bulwark mode: -Pautotest=bulwark, the Crimson Bulwark standing, casting its red flame, and a cultist it empowered beside one it did not. */
    private static final boolean BULWARK = "bulwark".equals(MODE);
    /**
     * Gunners mode: -Pautotest=gunners (needs Thaumic Bases, -Pbases=1), the Crimson Duelist, Seer and Bloodletter with
     * their guns, then the Crimson Raid started at night and its first wave (tcgunners_*.png).
     */
    private static final boolean GUNNERS = "gunners".equals(MODE);
    private static final long TIMEOUT_NANOS = (GALLERY || MERGE ? 9L : PRIEST ? 7L : BULWARK ? 5L : 4L) * 60L * 1_000_000_000L;
    /** Gallery mode: ticks per subject, and the tick within that slot the shot is taken. */
    private static final int SLOT = 20;
    private static final int SHOT_AT = 15;
    private static java.util.List<String[]> gallery;

    private static boolean titleSeen;
    private static boolean creating;
    private static long titleAt;
    private static int idleTicks;
    private static int worldTicks;
    private static boolean finished;

    private TCClientAutotest() {
    }

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        if (MODE == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || finished) {
            return;
        }
        if (titleSeen && System.nanoTime() - titleAt > TIMEOUT_NANOS) {
            LOG.info("TCTEST timeout");
            finish(mc);
            return;
        }
        hideWindow(mc);
        try {
            step(mc);
        } catch (Throwable t) {
            LOG.error("TCTEST step failed", t);
        }
    }

    private static void step(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            if (!creating && mc.screen != null && !(mc.screen instanceof TitleScreen) && mc.getOverlay() == null && ++idleTicks > 200) {
                LOG.info("TCTEST dismissing {}", mc.screen.getClass().getName());
                mc.setScreen(new TitleScreen());
                idleTicks = 0;
            }
            if (!creating && mc.screen instanceof TitleScreen title && mc.getOverlay() == null) {
                creating = true;
                titleSeen = true;
                titleAt = System.nanoTime();
                LOG.info("TCTEST title");
                mc.options.pauseOnLostFocus = false;
                mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
                mc.options.framerateLimit().set(30);
                mc.options.renderDistance().set(4);
                mc.options.simulationDistance().set(4);
                deleteOldWorld(mc);
                LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, net.minecraft.world.Difficulty.NORMAL, true, new net.minecraft.world.level.GameRules(), WorldDataConfiguration.DEFAULT);
                LOG.info("TCTEST creating world {}", WORLD);
                mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261101L, false, false), ra -> ra.registryOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), title);
            }
            return;
        }
        if (mc.screen instanceof PauseScreen) {
            mc.setScreen(null);
        }
        worldTicks++;
        if (worldTicks == 1) {
            LOG.info("TCTEST joined");
        } else if (GALLERY) {
            gallery(mc);
        } else if (SYRINGE) {
            syringe(mc);
        } else if (MILL) {
            mill(mc);
        } else if (PRIEST) {
            priest(mc);
        } else if (BULWARK) {
            bulwark(mc);
        } else if (GUNNERS) {
            gunners(mc);
        } else if (MERGE) {
            merge(mc);
        } else if (worldTicks == 60) {
            build(mc);
        } else if (worldTicks == 160) {
            shot(mc);
        } else if (worldTicks == 180) {
            mobs(mc);
        } else if (worldTicks == 280) {
            shot(mc);
        } else if (worldTicks == 300) {
            scene(mc, RIFT_SCENE);
        } else if (worldTicks == 420) {
            shot(mc);
        } else if (worldTicks == 440) {
            scene(mc, BOSS_SCENE);
        } else if (worldTicks == 540) {
            shot(mc);
        } else if (worldTicks == 560 && net.neoforged.fml.ModList.get().isLoaded("witchery")) {
            scene(mc, WITCHERY_SCENE, "tp @a 7.5 -57 -12 0 15");
        } else if (worldTicks == 660 && net.neoforged.fml.ModList.get().isLoaded("witchery")) {
            shot(mc);
        } else if (worldTicks == 680 && net.neoforged.fml.ModList.get().isLoaded("thaumichorizons")) {
            scene(mc, THAUMIC_COMPAT_SCENE, "tp @a 7.5 -57 10.5 180 15");
        } else if (worldTicks == 780 && net.neoforged.fml.ModList.get().isLoaded("thaumichorizons")) {
            shot(mc);
        } else if (worldTicks == 800 && net.neoforged.fml.ModList.get().isLoaded("witchery")) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
                server.execute(() -> com.thaumaturgicconcilium.compat.witchery.ImpPactSelfTest.run(server));
            }
        } else if (worldTicks == 820) {
            scene(mc, LIMB_SCENE, "tp @a 0.5 -59 7.5 180 15");
        } else if (worldTicks == 824) {
            command(mc, "kill @e[type=thaumaturgicconcilium:overanimated]");
        } else if (worldTicks == 836) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
                server.execute(() -> LOG.info("TCTEST limbs {} (6 frozen + 12 from deaths expected)",
                        server.overworld().getEntities(com.thaumaturgicconcilium.mob.TCMobs.ALIVE_LIMB.get(), e -> true).size()));
            }
            shot(mc);
        } else if (worldTicks == 860) {
            LOG.info("TCTEST done");
            finish(mc);
        }
    }

    /**
     * Gallery mode (-Pautotest=gallery): one screenshot per block (placed), item (as its inventory icon) and entity
     * of this mod, named tcgal_<kind>_<id>.png, for the art review page.
     */
    private static void gallery(Minecraft mc) {
        if (worldTicks < 60) {
            return;
        }
        if (gallery == null) {
            build(mc);
            gallery = new java.util.ArrayList<>();
            String ns = ThaumaturgicConcilium.MODID;
            for (var id : net.minecraft.core.registries.BuiltInRegistries.BLOCK.keySet()) {
                if (id.getNamespace().equals(ns)) {
                    gallery.add(new String[] {"block", id.getPath(), "setblock 0 -60 0 " + id,
                        camera(1.75, -58.75, 1.75, 0.5, -59.5, 0.5)});
                }
            }
            for (var id : net.minecraft.core.registries.BuiltInRegistries.ITEM.keySet()) {
                if (id.getNamespace().equals(ns) && !(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id)
                        instanceof net.minecraft.world.item.BlockItem)) {
                    gallery.add(new String[] {"item", id.getPath(),
                        "summon minecraft:item_display 0.5 -59 0.5 {item:{id:\"" + id + "\"},item_display:\"gui\",billboard:\"center\"}",
                        camera(0.5, -59.0, 1.6, 0.5, -59.0, 0.5)});
                }
            }
            for (var id : net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.keySet()) {
                if (id.getNamespace().equals(ns)) {
                    var dims = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.get(id).getDimensions();
                    double size = Math.max(dims.height(), dims.width());
                    double d = 1.0 + size * 1.4;
                    double y = -60 + Math.max(dims.height(), 0.2) / 2.0;
                    gallery.add(new String[] {"entity", id.getPath(),
                        "summon " + id + " 0.5 -60 0.5 {NoAI:1b,NoGravity:1b,Silent:1b,Rotation:[0f,0f]}",
                        camera(0.5, y + size * 0.15, 0.5 + d, 0.5, y, 0.5)});
                }
            }
            if (!GALLERY_ONLY.isEmpty()) {
                gallery.removeIf(g -> GALLERY_ONLY.stream().noneMatch(g[1]::contains));
            }
            LOG.info("TCTEST gallery {} subjects", gallery.size());
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
                server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamemode spectator @a"));
            }
        }
        if (worldTicks < 60 + WARMUP) {
            return;
        }
        int i = (worldTicks - 60 - WARMUP) / SLOT;
        int at = (worldTicks - 60 - WARMUP) % SLOT;
        if (i >= gallery.size()) {
            LOG.info("TCTEST done");
            finish(mc);
            return;
        }
        String[] subject = gallery.get(i);
        if (at == 0) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server != null) {
                server.execute(() -> {
                    for (String c : new String[] {"kill @e[type=!player]", "fill -6 -60 -6 6 -54 6 minecraft:air", subject[2], subject[3]}) {
                        server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
                    }
                    LOG.info("TCTEST gallery {} {}", subject[0], subject[1]);
                });
            }
        } else if (at == SHOT_AT) {
            String name = "tcgal_" + subject[0] + "_" + subject[1] + ".png";
            Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), msg -> { });
        }
    }

    /**
     * Held mode (-Pautotest=held[:item]): one item in every display context, shots tcheld_<item>_<context>.png:
     * first person in the main hand next to a vanilla brush in the off hand for size (with the hotbar), third person from the front, the GUI icon large, on the ground and
     * in an item frame.
     */
    private static void syringe(Minecraft mc) {
        String item = HELD;
        switch (worldTicks) {
            case 60 -> {
                build(mc);
                mc.options.hideGui = false;
                run(mc, "kill @e[type=!player]", "fill -6 -60 -6 6 -54 6 minecraft:air", "clear @a",
                    "item replace entity @a weapon.mainhand with " + item, "item replace entity @a weapon.offhand with minecraft:brush",
                    "tp @a 0.5 -60 0.5 180 10");
                if (WORN) {
                    run(mc, "item replace entity @a armor.head with " + item);
                }
            }
            case 100 -> syringeShot(mc, "firstperson");
            case 110 -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
            case 150 -> syringeShot(mc, "thirdperson");
            case 160 -> {
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                mc.options.hideGui = true;
                run(mc, "clear @a", "gamemode spectator @a",
                    "summon minecraft:item_display 0.5 -59 0.5 {item:{id:\"" + item + "\"},item_display:\"gui\",billboard:\"center\"}",
                    camera(0.5, -59.0, 1.6, 0.5, -59.0, 0.5));
            }
            case 190 -> syringeShot(mc, "gui");
            case 200 -> run(mc, "kill @e[type=!player]", "setblock 0 -60 -1 minecraft:stone", "setblock 0 -59 -1 minecraft:stone",
                "summon minecraft:item_frame 0.5 -59 0.03 {Facing:3b,Item:{id:\"" + item + "\",count:1},Fixed:1b}",
                "summon minecraft:item 1.5 -60 0.5 {Item:{id:\"" + item + "\",count:1},PickupDelay:32767,Age:-32768}",
                camera(1.0, -59.0, 2.0, 1.0, -59.5, 0.0));
            case 240 -> syringeShot(mc, "world");
            case 260 -> {
                LOG.info("TCTEST done");
                finish(mc);
            }
            default -> { }
        }
    }

    private static final String[] MILL_WOODS = {"greatwood", "silverwood"};
    private static final int MILL_START = 80;
    private static final int MILL_STEP = 40;

    /**
     * Mode "mill": each Shard Mill, hopper closed and open, in first and third person; a shot at rest, then two while the
     * crank turns (the use is held client side, so no crystal or charge is spent), then both mills on the ground and in
     * item frames. Shots are tcmill_*.png; the log line gives the crank frame each mid-crank shot should show.
     */
    private static void mill(Minecraft mc) {
        if (worldTicks == 60) {
            build(mc);
            mc.options.hideGui = false;
            run(mc, "kill @e[type=!player]", "fill -6 -60 -6 6 -54 6 minecraft:air", "clear @a", "tp @a 0.5 -60 0.5 180 10");
            return;
        }
        int combos = MILL_WOODS.length * 4;
        int i = (worldTicks - MILL_START) / MILL_STEP;
        int phase = (worldTicks - MILL_START) % MILL_STEP;
        if (worldTicks < MILL_START) {
            return;
        }
        if (i < combos) {
            String wood = MILL_WOODS[i / 4];
            boolean open = (i / 2) % 2 == 1;
            boolean third = i % 2 == 1;
            String name = wood + "_" + (open ? "open" : "closed") + "_" + (third ? "third" : "first");
            switch (phase) {
                case 0 -> {
                    mc.options.setCameraType(third ? net.minecraft.client.CameraType.THIRD_PERSON_FRONT : net.minecraft.client.CameraType.FIRST_PERSON);
                    mc.options.fov().set(third ? 30 : 70);
                    mc.options.hideGui = third;  // no hotbar over the held mill  // narrow view in third person, so the held mill is big enough to read
                    run(mc, "item replace entity @a weapon.mainhand with thaumaturgicconcilium:" + wood
                        + "_shard_mill[thaumaturgicconcilium:mill_charge={aspect:\"thaumaturge:aer\",ticks:500,open:" + open + "}]");
                }
                case 20 -> millShot(mc, name + "_rest");
                case 22 -> {
                    mc.options.keyUse.setDown(true);
                    mc.player.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
                }
                case 26 -> millShot(mc, name + "_crank1");
                case 31 -> millShot(mc, name + "_crank2");
                case 34 -> {
                    mc.options.keyUse.setDown(false);
                    mc.player.stopUsingItem();
                }
                default -> { }
            }
            return;
        }
        int t = worldTicks - MILL_START - combos * MILL_STEP;
        if (t == 0) {
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.options.fov().set(70);
            mc.options.hideGui = true;
            run(mc, "clear @a", "gamemode spectator @a", "kill @e[type=!player]",
                "setblock 0 -60 -1 minecraft:stone", "setblock 0 -59 -1 minecraft:stone",
                "setblock 1 -60 -1 minecraft:stone", "setblock 1 -59 -1 minecraft:stone",
                "summon minecraft:item_frame 0.5 -59 0.03 {Facing:3b,Item:{id:\"thaumaturgicconcilium:greatwood_shard_mill\",count:1},Fixed:1b}",
                "summon minecraft:item_frame 1.5 -59 0.03 {Facing:3b,Item:{id:\"thaumaturgicconcilium:silverwood_shard_mill\",count:1},Fixed:1b}",
                "summon minecraft:item 0.5 -60 1.0 {Item:{id:\"thaumaturgicconcilium:greatwood_shard_mill\",count:1},PickupDelay:32767,Age:-32768,NoGravity:1b}",
                "summon minecraft:item 1.5 -60 1.0 {Item:{id:\"thaumaturgicconcilium:silverwood_shard_mill\",count:1},PickupDelay:32767,Age:-32768,NoGravity:1b}",
                camera(1.0, -58.8, 2.6, 1.0, -59.6, 0.5));
        } else if (t == 40) {
            millShot(mc, "world");
        } else if (t == 50) {  // GUI view, large: greatwood closed and open, then silverwood closed and open
            run(mc, "kill @e[type=!player]", "fill -1 -60 -2 5 -58 -1 minecraft:air",
                "summon minecraft:item_display 0.5 -59 0.5 {item:{id:\"thaumaturgicconcilium:greatwood_shard_mill\",count:1,components:{\"thaumaturgicconcilium:mill_charge\":{aspect:\"thaumaturge:aer\",ticks:500,open:0b}}},item_display:\"gui\",billboard:\"center\"}",
                "summon minecraft:item_display 1.5 -59 0.5 {item:{id:\"thaumaturgicconcilium:greatwood_shard_mill\",count:1,components:{\"thaumaturgicconcilium:mill_charge\":{aspect:\"thaumaturge:aer\",ticks:500,open:1b}}},item_display:\"gui\",billboard:\"center\"}",
                "summon minecraft:item_display 2.5 -59 0.5 {item:{id:\"thaumaturgicconcilium:silverwood_shard_mill\",count:1,components:{\"thaumaturgicconcilium:mill_charge\":{aspect:\"thaumaturge:aer\",ticks:500,open:0b}}},item_display:\"gui\",billboard:\"center\"}",
                "summon minecraft:item_display 3.5 -59 0.5 {item:{id:\"thaumaturgicconcilium:silverwood_shard_mill\",count:1,components:{\"thaumaturgicconcilium:mill_charge\":{aspect:\"thaumaturge:aer\",ticks:500,open:1b}}},item_display:\"gui\",billboard:\"center\"}",
                camera(2.0, -59.0, 3.0, 2.0, -59.0, 0.5));
        } else if (t == 80) {
            millShot(mc, "gui");
        } else if (t == 90) {  // the real hotbar
            mc.options.hideGui = false;
            run(mc, "kill @e[type=!player]", "gamemode creative @a", "tp @a 0.5 -60 0.5 180 30",
                "item replace entity @a hotbar.0 with thaumaturgicconcilium:greatwood_shard_mill",
                "item replace entity @a hotbar.1 with thaumaturgicconcilium:silverwood_shard_mill[thaumaturgicconcilium:mill_charge={aspect:\"thaumaturge:aer\",ticks:500,open:true}]",
                "item replace entity @a hotbar.2 with thaumaturgicconcilium:silverwood_shard_mill",
                "item replace entity @a hotbar.3 with minecraft:brush");
        } else if (t == 110) {
            millShot(mc, "hotbar");
        } else if (t == 120) {
            LOG.info("TCTEST done");
            finish(mc);
        }
    }

    private static final String HIGH_PRIEST = "thaumaturgicconcilium:crimson_high_priest";
    private static java.util.Map<Integer, Runnable> priestPlan;

    /**
     * Mode "priest": the Crimson High Priest close up, at rest and chanting, at dusk and at noon, shots tcpriest_*.png.
     * The resting priest is frozen (NoAI) facing south; the chanting one keeps its behaviour but cannot walk (slowness 255),
     * has a frozen Thaumaturge to target and a Paladin killed 7 blocks in front of it, so it chants for real. One shot
     * puts a Summoner beside it and one a Bulwark. Particles are on All. Several frames per view, a few ticks apart.
     */
    private static void priest(Minecraft mc) {
        if (worldTicks == 60) {
            build(mc);
            mc.options.particles().set(net.minecraft.client.ParticleStatus.ALL);
            run(mc, "gamemode spectator @a", "gamerule mob_griefing false");
            priestPlan = priestPlan(mc);
        }
        if (priestPlan == null) {
            return;
        }
        Runnable r = priestPlan.get(worldTicks);
        if (r != null) {
            r.run();
        }
    }

    private static java.util.Map<Integer, Runnable> priestPlan(Minecraft mc) {
        java.util.Map<Integer, Runnable> p = new java.util.HashMap<>();
        String restFL = camera(2.0, -58.3, 2.3, 0.5, -58.8, 0.5);
        String restHO = camera(0.5, -58.3, 2.9, 0.5, -58.8, 0.5);
        String chantFL = camera(2.4, -58.0, 2.7, 0.5, -58.5, 0.5);
        String chantHO = camera(0.5, -58.0, 3.5, 0.5, -58.5, 0.5);
        String side = camera(7.0, -57.6, 4.0, 0.5, -58.8, 4.0);
        // rest, dusk then noon
        p.put(70, () -> run(mc, concat(new String[] {"kill @e[type=!player]", "time set 13000"}, summonStill(HIGH_PRIEST, 0.5))));
        p.put(80, () -> run(mc, restFL));
        shots(p, mc, 110, "rest_dusk_frontleft", 3);
        p.put(126, () -> run(mc, restHO));
        shots(p, mc, 150, "rest_dusk_headon", 3);
        p.put(166, () -> run(mc, "time set 6000", restFL));
        shots(p, mc, 190, "rest_day_frontleft", 2);
        p.put(199, () -> run(mc, restHO));
        shots(p, mc, 220, "rest_day_headon", 2);
        // a Summoner on the priest's right, then a Bulwark on its left, at dusk
        p.put(229, () -> run(mc, concat(new String[] {"time set 13000"}, summonStill("thaumaturgicconcilium:crimson_summoner", -0.9),
            new String[] {camera(1.0, -58.3, 3.6, -0.2, -58.9, 0.5)})));
        shots(p, mc, 255, "with_summoner_dusk", 2);
        p.put(264, () -> run(mc, concat(new String[] {"kill @e[type=thaumaturgicconcilium:crimson_summoner]"},
            summonStill("thaumaturgicconcilium:crimson_bulwark", 1.9), new String[] {camera(0.0, -58.3, 3.8, 1.2, -58.9, 0.5)})));
        shots(p, mc, 290, "with_bulwark_dusk", 1);
        // chanting, dusk then noon
        for (int k = 0; k < 2; k++) {
            int b = 292 + k * 120;
            String time = k == 0 ? "dusk" : "day";
            p.put(b, () -> run(mc, "kill @e[type=!player]", "time set " + (time.equals("dusk") ? 13000 : 6000),
                "summon " + HIGH_PRIEST + " 0.5 -60 0.5",
                "effect give @e[type=" + HIGH_PRIEST + "] minecraft:slowness infinite 255 true",
                "data merge entity @e[type=" + HIGH_PRIEST + ",limit=1] {Silent:1b,PersistenceRequired:1b}",
                "tp @e[type=" + HIGH_PRIEST + "] 0.5 -60 0.5 0 0",
                "summon thaumaturgicconcilium:thaumaturge -7 -60 -6 {NoAI:1b,Silent:1b,PersistenceRequired:1b}",
                "summon thaumaturgicconcilium:crimson_paladin 0.5 -60 7.5 {NoAI:1b,Silent:1b}"));
            p.put(b + 8, () -> run(mc, "kill @e[type=thaumaturgicconcilium:crimson_paladin]"));
            p.put(b + 13, () -> run(mc, chantFL));
            shots(p, mc, b + 38, "chant_" + time + "_frontleft", 3);
            p.put(b + 54, () -> run(mc, chantHO));
            shots(p, mc, b + 78, "chant_" + time + "_headon", 3);
            p.put(b + 94, () -> run(mc, side));
            shots(p, mc, b + 110, "chant_" + time + "_side", 1);
        }
        // a Summoner casting at a thaumaturge to its south, at noon, filmed head on from close by
        p.put(540, () -> run(mc, "kill @e[type=!player]", "time set 6000",
            "summon thaumaturgicconcilium:crimson_summoner 0.5 -60 0.5",
            "effect give @e[type=thaumaturgicconcilium:crimson_summoner] minecraft:slowness infinite 100 true",
            "data merge entity @e[type=thaumaturgicconcilium:crimson_summoner,limit=1] {Silent:1b,PersistenceRequired:1b}",
            "tp @e[type=thaumaturgicconcilium:crimson_summoner] 0.5 -60 0.5 0 0",
            "summon thaumaturgicconcilium:thaumaturge 0.5 -60 11.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b}",
            camera(0.8, -58.35, 2.3, 0.5, -58.45, 0.5)));
        for (int t = 550; t < 760; t++) {
            p.put(t, () -> summonerCastStep(mc));
        }
        p.put(760, () -> {
            LOG.info("TCTEST summoner cast shots taken {}", summonerShots);
            LOG.info("TCTEST done");
            finish(mc);
        });
        return p;
    }

    private static java.util.Map<Integer, Runnable> bulwarkPlan;

    private static void gunners(Minecraft mc) {
        String[] ids = {"thaumaturgicconcilium:crimson_duelist", "thaumaturgicconcilium:crimson_seer", "thaumaturgicconcilium:crimson_bloodletter"};
        switch (worldTicks) {
            case 60 -> {
                mc.options.hideGui = true;
                run(mc, "gamemode spectator @a", "gamerule mobGriefing false", "difficulty normal");
            }
            case 70 -> run(mc, concat(new String[] {"kill @e[type=!player]", "time set 6000", "fill -8 -60 -8 8 -54 12 minecraft:air"},
                    summonStill(ids[0], -1.5), summonStill(ids[1], 0.5), summonStill(ids[2], 2.5),
                    new String[] {camera(0.5, -58.4, 4.6, 0.5, -59.0, 0.5)}));
            case 110 -> gunnersShot(mc, "lineup");
            case 115 -> run(mc, camera(4.4, -58.6, 3.4, 0.5, -59.0, 0.5));
            case 140 -> gunnersShot(mc, "threequarter");
            case 150 -> {
                mc.options.hideGui = false;
                run(mc, "kill @e[type=!player]", "time set 14000", "gamemode survival @a", "effect give @a minecraft:resistance infinite 4 true",
                        "effect give @a minecraft:regeneration infinite 4 true", "tp @a 0.5 -60 0.5 0 0");
            }
            case 160 -> onIntegrated(mc, level -> {
                for (var p : level.players()) {
                    com.leclowndu93150.thaumaturge.api.warp.WarpHelper.addWarp(p, 40, com.leclowndu93150.thaumaturge.api.warp.WarpType.PERMANENT);
                }
                LOG.info("TCTEST gunners raid start: {}", com.thaumaturgicconcilium.compat.bases.CrimsonRaid.testStart(level, new net.minecraft.core.BlockPos(0, -60, 0)));
            });
            case 185 -> gunnersShot(mc, "raid_title");
            case 420, 440, 460, 480 -> onIntegrated(mc, level -> {
                var members = com.thaumaturgicconcilium.compat.bases.CrimsonRaid.testMembers(level);
                LOG.info("TCTEST gunners raid members {}", members.size());
                if (!members.isEmpty()) {
                    var m = members.get(0);
                    run(mc, String.format(java.util.Locale.ROOT, "tp @a %.1f %.1f %.1f facing entity %s", m.getX() + 4.0, m.getY() + 1.5,
                            m.getZ() + 4.0, m.getStringUUID()));
                }
            });
            case 470 -> gunnersShot(mc, "raid_wave");
            case 500 -> {
                LOG.info("TCTEST done");
                finish(mc);
            }
            default -> {
            }
        }
    }

    private static void onIntegrated(Minecraft mc, java.util.function.Consumer<net.minecraft.server.level.ServerLevel> job) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> job.accept(server.overworld()));
        }
    }

    private static void gunnersShot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "tcgunners_" + name + ".png", mc.getMainRenderTarget(), msg -> { });
        StringBuilder seen = new StringBuilder();
        for (var e : mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, mc.player.getBoundingBox().inflate(32.0))) {
            seen.append(' ').append(net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath()).append('[')
                    .append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(e.getMainHandItem().getItem()).getPath()).append(']');
        }
        LOG.info("TCTEST gunners shot {}:{}", name, seen);
    }

    private static void bulwark(Minecraft mc) {
        if (worldTicks == 60) {
            build(mc);
            mc.options.particles().set(net.minecraft.client.ParticleStatus.ALL);
            mc.options.hideGui = true;
            run(mc, "gamemode spectator @a", "gamerule mob_griefing false");
            bulwarkPlan = bulwarkPlan(mc);
        }
        if (bulwarkPlan == null) {
            return;
        }
        Runnable r = bulwarkPlan.get(worldTicks);
        if (r != null) {
            r.run();
        }
    }

    /** Runs on the integrated server with the Bulwark and the two paladins of the bulwark scene. */
    private static void onServer(Minecraft mc, java.util.function.BiConsumer<net.minecraft.server.level.ServerLevel, com.thaumaturgicconcilium.crimson.CrimsonBulwark> job) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            var level = server.overworld();
            var found = level.getEntitiesOfClass(com.thaumaturgicconcilium.crimson.CrimsonBulwark.class, new net.minecraft.world.phys.AABB(-16, -64, -16, 16, -40, 16));
            if (found.isEmpty()) {
                LOG.info("TCTEST bulwark missing on the server");
                return;
            }
            job.accept(level, found.get(0));
        });
    }

    /** Server side: lands the Bulwark's cast now (runs out its wind-up). */
    private static void landCast(Minecraft mc) {
        onServer(mc, (level, b) -> {
            for (int i = 0; i < 25 && b.isCasting(); i++) {
                b.tickEmpower(level);
            }
            LOG.info("TCTEST bulwark cast landed, cooldown {}", b.empowerCooldown());
        });
    }

    /** Shots of the flame stream after a cast lands at {@code landed}: head mid-flight, arriving, then the tail drawn in. */
    private static void trailShots(Minecraft mc, java.util.Map<Integer, Runnable> p, int landed, String name) {
        p.put(landed + 3, () -> bulwarkShot(mc, "trail_" + name + "_1"));
        p.put(landed + 5, () -> bulwarkShot(mc, "trail_" + name + "_2"));
        p.put(landed + 9, () -> bulwarkShot(mc, "trail_" + name + "_3"));
    }

    /** A whole cast from one camera: the flame rises in its hand, then it lands and pours out to the fighting members. */
    private static void castCycle(Minecraft mc, java.util.Map<Integer, Runnable> p, int start, String cameraCmd, String name) {
        p.put(start, () -> {
            run(mc, cameraCmd);
            onServer(mc, (level, b) -> {
                b.setEmpowerCooldown(0);
                LOG.info("TCTEST bulwark cast {} started {} targets {}", name, b.startEmpower(), b.empowerTargets().size());
            });
        });
        p.put(start + 12, () -> landCast(mc));
        trailShots(mc, p, start + 12, name);
    }

    private static void bulwarkShot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "tcbulwark_" + name + ".png", mc.getMainRenderTarget(), msg -> { });
        StringBuilder seen = new StringBuilder();
        for (var e : mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, mc.player.getBoundingBox().inflate(24.0))) {
            seen.append(' ').append(net.minecraft.world.entity.EntityType.getKey(e.getType()).getPath()).append('@')
                    .append(String.format(java.util.Locale.ROOT, "%.1f,%.1f", e.getX(), e.getZ()));
            if (e instanceof com.thaumaturgicconcilium.crimson.CrimsonBulwark b) {
                seen.append(" casting=").append(b.isCasting()).append(" age=").append(b.castAge());
            }
            seen.append(" glow=").append(com.thaumaturgicconcilium.crimson.client.EmpoweredGlowLayer.strength(e));
        }
        LOG.info("TCTEST bulwark shot {}:{}", name, seen);
    }

    private static java.util.Map<Integer, Runnable> bulwarkPlan(Minecraft mc) {
        java.util.Map<Integer, Runnable> p = new java.util.HashMap<>();
        String bulwark = "thaumaturgicconcilium:crimson_bulwark";
        String paladin = "thaumaturgicconcilium:crimson_paladin";
        var dims = com.thaumaturgicconcilium.crimson.TCCrimson.CRIMSON_BULWARK.get().getDimensions();
        double size = Math.max(dims.height(), dims.width());
        double d = 1.2 + size * 1.3;
        double y = -60 + dims.height() / 2.0;
        // standing, three-quarter, at noon
        p.put(70, () -> run(mc, concat(new String[] {"kill @e[type=!player]", "time set 6000", "fill -8 -60 -8 8 -54 12 minecraft:air"},
                summonStill(bulwark, 0.5), new String[] {camera(0.5 + d * 0.72, y + size * 0.2, 0.5 + d * 0.72, 0.5, y, 0.5)})));
        p.put(100, () -> bulwarkShot(mc, "standing_threequarter"));
        // two paladins in front of it, the right one fighting a thaumaturge to the south, the left one idle
        p.put(110, () -> run(mc, "summon " + paladin + " 2.5 -60 3.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[0f,0f]}",
                "summon " + paladin + " -1.5 -60 3.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b,Rotation:[0f,0f]}",
                "summon thaumaturgicconcilium:thaumaturge 2.5 -60 10.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b}"));
        p.put(120, () -> onServer(mc, (level, b) -> {
            var thaum = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, b.getBoundingBox().inflate(16.0),
                    e -> !com.thaumaturgicconcilium.crimson.TCCrimson.isCultMember(e)).stream().findFirst().orElse(null);
            for (var m : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, b.getBoundingBox().inflate(16.0),
                    e -> e.getType() == com.thaumaturgicconcilium.crimson.TCCrimson.CRIMSON_PALADIN.get() && e.getX() > 1.0)) {
                m.setTarget(thaum);
            }
            b.setEmpowerCooldown(0);
            LOG.info("TCTEST bulwark cast started {} targets {}", b.startEmpower(), b.empowerTargets().size());
        }));
        // the flame in its raised hand, close from the front-left, then head on
        p.put(122, () -> run(mc, camera(2.3, -57.95, 2.6, 0.45, -58.25, 0.5)));
        p.put(130, () -> bulwarkShot(mc, "cast_frontleft_1"));
        p.put(133, () -> bulwarkShot(mc, "cast_frontleft_2"));
        p.put(134, () -> run(mc, camera(0.5, -58.1, 3.0, 0.5, -58.35, 0.5)));
        p.put(137, () -> bulwarkShot(mc, "cast_headon"));
        // the cast lands: the red flame pours from its hand to the fighting paladin, caught mid-flight from three sides at noon
        p.put(138, () -> run(mc, camera(-2.2, -57.7, 6.2, 1.4, -59.0, 1.8)));
        p.put(140, () -> landCast(mc));
        trailShots(mc, p, 140, "side_noon");
        castCycle(mc, p, 160, camera(5.6, -58.1, 3.6, 1.4, -58.7, 1.8), "frontright_noon");
        castCycle(mc, p, 190, camera(-1.3, -57.4, -3.0, 2.0, -58.8, 3.0), "shoulder_noon");
        // the empowered paladin (right) beside the idle one (left), noon then dusk
        p.put(220, () -> run(mc, "kill @e[type=thaumaturgicconcilium:thaumaturge]", camera(0.5, -58.5, 8.2, 0.5, -59.0, 3.5)));
        p.put(245, () -> bulwarkShot(mc, "glow_pair_noon"));
        p.put(248, () -> run(mc, camera(3.6, -58.6, 6.4, 0.5, -59.0, 3.5)));
        p.put(260, () -> bulwarkShot(mc, "glow_pair_noon_angle"));
        p.put(262, () -> run(mc, "time set 13000", camera(0.5, -58.5, 8.2, 0.5, -59.0, 3.5)));
        p.put(285, () -> bulwarkShot(mc, "glow_pair_dusk"));
        p.put(287, () -> run(mc, camera(1.9, -58.6, 5.6, 1.9, -58.9, 3.5)));
        p.put(305, () -> bulwarkShot(mc, "glow_close_dusk"));
        // at dusk both paladins fight a thaumaturge, so the flame splits to the two of them
        p.put(310, () -> run(mc, "summon thaumaturgicconcilium:thaumaturge 0.5 -60 10.5 {NoAI:1b,Silent:1b,PersistenceRequired:1b}"));
        p.put(318, () -> onServer(mc, (level, b) -> {
            var thaum = level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, b.getBoundingBox().inflate(16.0),
                    e -> !com.thaumaturgicconcilium.crimson.TCCrimson.isCultMember(e)).stream().findFirst().orElse(null);
            for (var m : level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, b.getBoundingBox().inflate(16.0),
                    e -> e.getType() == com.thaumaturgicconcilium.crimson.TCCrimson.CRIMSON_PALADIN.get())) {
                m.setTarget(thaum);
            }
        }));
        castCycle(mc, p, 320, camera(-2.2, -57.7, 6.2, 0.8, -59.0, 1.8), "side_dusk");
        castCycle(mc, p, 350, camera(0.5, -57.6, 7.6, 0.5, -58.8, 1.5), "front_dusk");
        castCycle(mc, p, 380, camera(-1.3, -57.4, -3.0, 0.8, -58.8, 3.0), "shoulder_dusk");
        p.put(410, () -> {
            LOG.info("TCTEST done");
            finish(mc);
        });
        return p;
    }

    private static int summonerShots;
    private static int summonerShotAt = -1;

    /** While the Summoner casts: put the camera 1.8 blocks in front of its face, then grab a shot two ticks later. */
    private static void summonerCastStep(Minecraft mc) {
        if (summonerShots >= 3 || mc.level == null || mc.player == null) {
            return;
        }
        if (summonerShotAt == worldTicks) {
            summonerShots++;
            String file = "tcsummoner_cast_" + summonerShots + ".png";
            Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), msg -> { });
            for (var e : mc.level.getEntitiesOfClass(com.thaumaturgicconcilium.crimson.CrimsonSummoner.class,
                    mc.player.getBoundingBox().inflate(24.0))) {
                LOG.info("TCTEST summoner shot {} at {} {} {} yaw {} head {} casting {}", file, e.getX(), e.getY(), e.getZ(),
                    e.getYRot(), e.getYHeadRot(), e.isCasting());
            }
            summonerShotAt = -1;
            return;
        }
        if (summonerShotAt > worldTicks || worldTicks % 8 != 0) {
            return;
        }
        for (var e : mc.level.getEntitiesOfClass(com.thaumaturgicconcilium.crimson.CrimsonSummoner.class,
                mc.player.getBoundingBox().inflate(24.0))) {
            if (!e.isCasting()) {
                continue;
            }
            float yaw = e.getYHeadRot() * net.minecraft.util.Mth.DEG_TO_RAD;
            double fx = -net.minecraft.util.Mth.sin(yaw), fz = net.minecraft.util.Mth.cos(yaw);
            double eye = e.getEyeY();
            run(mc, camera(e.getX() + fx * 1.8 + fz * 0.25, eye + 0.05, e.getZ() + fz * 1.8 - fx * 0.25,
                e.getX(), eye - 0.1, e.getZ()));
            summonerShotAt = worldTicks + 2;
            return;
        }
    }

    /** Summons a mob the normal way (so its equipment table runs), then freezes it facing south at (x, -60, 0.5). */
    private static String[] summonStill(String id, double x) {
        String at = String.format(java.util.Locale.ROOT, "%.2f -60 0.5", x);
        String sel = "@e[type=" + id + ",limit=1,sort=nearest,x=" + String.format(java.util.Locale.ROOT, "%.2f", x) + ",y=-60,z=0.5]";
        return new String[] {"summon " + id + " " + at, "data merge entity " + sel + " {NoAI:1b,Silent:1b,PersistenceRequired:1b}",
            "tp " + sel + " " + at + " 0 0"};
    }

    private static String[] concat(String[]... parts) {
        java.util.List<String> all = new java.util.ArrayList<>();
        for (String[] part : parts) {
            all.addAll(java.util.List.of(part));
        }
        return all.toArray(new String[0]);
    }

    private static void shots(java.util.Map<Integer, Runnable> p, Minecraft mc, int at, String name, int frames) {
        for (int i = 0; i < frames; i++) {
            String file = "tcpriest_" + name + "_" + (i + 1) + ".png";
            p.put(at + i * 7, () -> {
                Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), msg -> { });
                StringBuilder state = new StringBuilder();
                if (mc.level != null && mc.player != null) {
                    for (var e : mc.level.getEntitiesOfClass(com.thaumaturgicconcilium.crimson.CrimsonHighPriest.class,
                            mc.player.getBoundingBox().inflate(24.0))) {
                        state.append(String.format(java.util.Locale.ROOT, " priest at %.2f %.2f %.2f yaw %.0f head %.0f chanting %s;",
                            e.getX(), e.getY(), e.getZ(), e.getYRot(), e.getYHeadRot(), e.isChanting()));
                    }
                }
                LOG.info("TCTEST priest shot {} particles {} gametime {}{}", file, mc.options.particles().get(),
                    mc.level != null ? mc.level.getGameTime() : -1, state);
            });
        }
    }

    private static boolean windowMoved;

    /** Keeps the test window off screen and never lets it hold the mouse (_toolkit/HIDDEN-CLIENT.md). */
    private static void hideWindow(Minecraft mc) {
        long handle = mc.getWindow().getWindow();
        if (!windowMoved && handle != 0L) {
            org.lwjgl.glfw.GLFW.glfwSetWindowPos(handle, -4000, -4000);
            windowMoved = true;
            LOG.info("TCTEST window moved off screen");
        }
        if (mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.releaseMouse();
        }
        if (MERGE) {
            setField(net.minecraft.client.MouseHandler.class, mc.mouseHandler, "xpos", -500.0);
            setField(net.minecraft.client.MouseHandler.class, mc.mouseHandler, "ypos", -500.0);
            mc.getToasts().clear();
        }
    }

    private static final String BROWSER = "com.leclowndu93150.thaumaturge.client.screen.research.ThaumonomiconBrowserScreen";
    private static final int MERGE_START = 60;
    private static java.util.List<Runnable> mergePlan;
    private static int mergeIndex;
    private static int mergeWait;

    /**
     * Merge mode (-Pautotest=merge): every research entry completed, then the Concilium research tab in overlapping
     * readable tiles (tcmerge_research_rYcX.png) and as overviews, the Concilium creative tab from top to bottom
     * (tcmerge_creative_N.png), and the Crimson Bulwark from the front, side and three-quarter view.
     */
    private static void merge(Minecraft mc) {
        if (worldTicks < MERGE_START) {
            return;
        }
        if (mergePlan == null) {
            mergePlan = new java.util.ArrayList<>();
            run(mc, "tt research @a everything", "time set 6000", "weather clear");
            mergePlan.add(() -> resize(mc, 1600, 900, 2));
            mergePlan.add(() -> openResearch(mc));
            mergePlan.add(() -> researchTiles(mc));
            mergeWait = 40;
            return;
        }
        if (mergeWait > 0) {
            mergeWait--;
            return;
        }
        if (mergeIndex >= mergePlan.size()) {
            LOG.info("TCTEST done");
            finish(mc);
            return;
        }
        mergePlan.get(mergeIndex++).run();
        if (mergeWait == 0) {
            mergeWait = 10;
        } else if (mergeWait < 0) {
            mergeWait = 0;
        }
    }

    private static void resize(Minecraft mc, int w, int h, int scale) {
        var window = mc.getWindow();
        org.lwjgl.glfw.GLFW.glfwSetWindowSize(window.getWindow(), w, h);
        mc.options.guiScale().set(scale);
        mergePlan.add(mergeIndex, () -> {
            if (window.getWidth() != w || window.getHeight() != h) {
                invoke(com.mojang.blaze3d.platform.Window.class, window, "onResize", window.getWindow(), w, h);
                invoke(com.mojang.blaze3d.platform.Window.class, window, "onFramebufferResize", window.getWindow(), w, h);
            }
            mc.resizeDisplay();
            LOG.info("TCTEST resize {}x{} -> framebuffer {}x{} guiScale {} scaled {}x{}", w, h, window.getWidth(),
                    window.getHeight(), window.getGuiScale(), window.getGuiScaledWidth(), window.getGuiScaledHeight());
        });
        mergeWait = 8;
    }

    private static void openResearch(Minecraft mc) {
        try {
            Class<?> cls = Class.forName(BROWSER);
            setField(cls, null, "persistedCategoryId", ThaumaturgicConcilium.id("concilium"));
            setField(cls, null, "persistedX", -9999.0);
            setField(cls, null, "persistedY", -9999.0);
            mc.setScreen((net.minecraft.client.gui.screens.Screen) cls.getConstructor().newInstance());
            LOG.info("TCTEST research screen open {}", mc.screen == null ? null : mc.screen.getClass().getSimpleName());
        } catch (ReflectiveOperationException e) {
            LOG.error("TCTEST research screen failed", e);
        }
        mergeWait = 20;
    }

    private static int bound(Object screen, String name) {
        return (int) getField(screen.getClass(), screen, name);
    }

    /** Pans the open research map over every entry in overlapping tiles, then queues the overviews and the rest. */
    private static void researchTiles(Minecraft mc) {
        var screen = mc.screen;
        if (screen == null || !screen.getClass().getName().equals(BROWSER)) {
            LOG.error("TCTEST research screen not open: {}", screen);
            return;
        }
        int left = bound(screen, "guiBoundsLeft");
        int right = bound(screen, "guiBoundsRight");
        int top = bound(screen, "guiBoundsTop");
        int bottom = bound(screen, "guiBoundsBottom");
        LOG.info("TCTEST research bounds x {}..{} y {}..{} view {}x{} zoom {}", left, right, top, bottom, screen.width - 32,
                screen.height - 32, getField(screen.getClass(), screen, "screenZoom"));
        int[] box = entryBox(screen);
        int viewW = screen.width - 32;
        int viewH = screen.height - 32;
        java.util.List<Integer> xs = box == null ? tiles(left, right, viewW)
                : tiles(Math.max(left, box[0] - 16), Math.max(Math.max(left, box[0] - 16), Math.min(right, box[1] + 40 - viewW)), viewW);
        java.util.List<Integer> ys = box == null ? tiles(top, bottom, viewH)
                : tiles(Math.max(top, box[2] - 16), Math.max(Math.max(top, box[2] - 16), Math.min(bottom, box[3] + 40 - viewH)), viewH);
        int at = mergeIndex;
        for (int r = 0; r < ys.size(); r++) {
            for (int c = 0; c < xs.size(); c++) {
                int x = xs.get(c);
                int y = ys.get(r);
                String name = "tcmerge_research_r" + r + "c" + c;
                mergePlan.add(at++, () -> {
                    if (place(mc, x, y, 1.0f)) {
                        mergeWait = 6;
                    }
                });
                mergePlan.add(at++, () -> mergeShot(mc, name));
            }
        }
        mergePlan.add(at++, () -> resize(mc, 1920, 1080, 1));
        for (float zoom : new float[] {1.0f, 2.0f}) {
            String name = "tcmerge_research_overview_zoom" + (int) zoom;
            mergePlan.add(at++, () -> {
                var s = mc.screen;
                if (s != null && s.getClass().getName().equals(BROWSER)) {
                    place(mc, (bound(s, "guiBoundsLeft") + bound(s, "guiBoundsRight")) / 2.0 * zoom,
                            (bound(s, "guiBoundsTop") + bound(s, "guiBoundsBottom")) / 2.0 * zoom, zoom);
                }
                mergeWait = 6;
            });
            mergePlan.add(at++, () -> mergeShot(mc, name));
        }
        mergePlan.add(at++, () -> resize(mc, 1600, 900, 2));
        mergePlan.add(at++, () -> openCreative(mc));
        for (int i = 0; i < 8; i++) {
            int n = i;
            mergePlan.add(at++, () -> creativePage(mc, n));
        }
        mergePlan.add(at++, () -> {
            mc.setScreen(null);
            mc.options.hideGui = true;
            run(mc, "gamemode spectator @a", "kill @e[type=!player]", "fill -6 -60 -6 6 -54 6 minecraft:air",
                    "summon thaumaturgicconcilium:crimson_bulwark 0.5 -60 0.5");
            mergeWait = 10;
        });
        mergePlan.add(at++, () -> {
            run(mc, "data merge entity @e[type=thaumaturgicconcilium:crimson_bulwark,limit=1] {NoAI:1b,Silent:1b}",
                    "tp @e[type=thaumaturgicconcilium:crimson_bulwark] 0.5 -60 0.5 0 0");
            mergeWait = 20;
        });
        var dims = com.thaumaturgicconcilium.crimson.TCCrimson.CRIMSON_BULWARK.get().getDimensions();
        double size = Math.max(dims.height(), dims.width());
        double d = 1.2 + size * 1.3;
        double y = -60 + dims.height() / 2.0;
        String[][] views = {{"front", camera(0.5, y + size * 0.1, 0.5 + d, 0.5, y, 0.5)},
                {"side", camera(0.5 + d, y + size * 0.1, 0.5, 0.5, y, 0.5)},
                {"side_right", camera(0.5 - d, y + size * 0.1, 0.5, 0.5, y, 0.5)},
                {"threequarter", camera(0.5 + d * 0.72, y + size * 0.2, 0.5 + d * 0.72, 0.5, y, 0.5)}};
        for (String[] view : views) {
            mergePlan.add(at++, () -> {
                run(mc, view[1]);
                mergeWait = 15;
            });
            mergePlan.add(at++, () -> {
                var found = mc.level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, mc.player.getBoundingBox().inflate(16),
                        e -> e.getType() == com.thaumaturgicconcilium.crimson.TCCrimson.CRIMSON_BULWARK.get());
                LOG.info("TCTEST bulwark {} main hand {} off hand {}", view[0],
                        found.isEmpty() ? "none" : found.get(0).getMainHandItem(), found.isEmpty() ? "none" : found.get(0).getOffhandItem());
                mergeShot(mc, "tcmerge_bulwark_" + view[0]);
            });
        }
        if (SOAPS) {
            soapSteps(mc, at);
        }
    }

    private static int soapCount = -1;
    private static int soapUseTicks;

    /**
     * Soaps mode: the inventory with both soaps beside Thaumaturge's Sanity Soap, then each soap used once from a stack
     * of 3 in survival. Shots: tcsoap_inventory, tcsoap_[id]_before (hotbar), tcsoap_[id]_scrub (third person, mid
     * scrub, block pose and bubbles) and tcsoap_[id]_after (hotbar, one fewer). The log gives the count drop and the
     * tick the use ended.
     */
    private static int soapSteps(Minecraft mc, int at) {
        mergePlan.add(at++, () -> {
            mc.setScreen(null);
            mc.options.hideGui = false;
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            run(mc, "kill @e[type=!player]", "gamemode survival @a", "clear @a", "effect give @a minecraft:resistance infinite 4 true",
                    "tp @a 0.5 -60 0.5 180 10",
                    "item replace entity @a hotbar.0 with thaumaturgicconcilium:sanitizing_soap_alpha 3",
                    "item replace entity @a hotbar.1 with thaumaturgicconcilium:sanitizing_soap_beta 3",
                    "item replace entity @a hotbar.2 with thaumaturge:sanity_soap 3",
                    "item replace entity @a inventory.0 with thaumaturgicconcilium:sanitizing_soap_alpha 64",
                    "item replace entity @a inventory.1 with thaumaturgicconcilium:sanitizing_soap_beta 64",
                    "item replace entity @a inventory.2 with thaumaturge:sanity_soap 64");
            mergeWait = 20;
        });
        mergePlan.add(at++, () -> {
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
            mergeWait = 10;
        });
        mergePlan.add(at++, () -> mergeShot(mc, "tcsoap_inventory"));
        String[] ids = {"sanitizing_soap_alpha", "sanitizing_soap_beta"};
        for (int slot = 0; slot < ids.length; slot++) {
            int s = slot;
            String id = ids[slot];
            mergePlan.add(at++, () -> {
                mc.setScreen(null);
                mc.player.getInventory().selected = s;
                mergeWait = 10;
            });
            mergePlan.add(at++, () -> mergeShot(mc, "tcsoap_" + id + "_before"));
            mergePlan.add(at++, () -> {
                soapCount = mc.player.getMainHandItem().getCount();
                soapUseTicks = 0;
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                mc.options.hideGui = true;
                mc.options.keyUse.setDown(true);
                mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND);
                LOG.info("TCTEST soap {} use started with {} in hand, using {}", id, soapCount, mc.player.isUsingItem());
                mergeWait = 25;
            });
            mergePlan.add(at++, () -> mergeShot(mc, "tcsoap_" + id + "_scrub"));
            // keep the key down until the use ends by itself (it should, one tick past the scrub time)
            for (int i = 0; i < 130; i++) {
                mergePlan.add(at++, () -> {
                    mergeWait = -1;  // run the next step on the next tick
                    if (mc.player.isUsingItem()) {
                        soapUseTicks = mc.player.getTicksUsingItem();
                    } else if (mc.options.keyUse.isDown()) {
                        mc.options.keyUse.setDown(false);
                        LOG.info("TCTEST soap {} use ended by itself after {} ticks", id, soapUseTicks);
                    }
                });
            }
            mergePlan.add(at++, () -> {
                boolean stillUsing = mc.player.isUsingItem();
                mc.options.keyUse.setDown(false);
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                mc.options.hideGui = false;
                if (stillUsing) {
                    LOG.error("TCTEST soap {} use did not end by itself", id);
                    mc.player.stopUsingItem();
                }
                mergeWait = 10;
            });
            mergePlan.add(at++, () -> {
                int now = mc.player.getMainHandItem().getCount();
                LOG.info("TCTEST soap {} count {} -> {} ({})", id, soapCount, now, now == soapCount - 1 ? "PASS" : "FAIL");
                mergeShot(mc, "tcsoap_" + id + "_after");
            });
        }
        return at;
    }

    /** Pixel box (minX, maxX, minY, maxY) of the Concilium entries on the open research map, or null if unknown. */
    private static int[] entryBox(Object screen) {
        try {
            var byCategory = (java.util.Map<?, ?>) getField(screen.getClass(), screen, "nodesByCategory");
            int[] box = {Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE, Integer.MIN_VALUE};
            java.util.List<Object> nodes = new java.util.ArrayList<>();
            byCategory.forEach((cat, list) -> {
                if (cat instanceof net.minecraft.core.Holder.Reference<?> ref
                        && ref.key().location().equals(ThaumaturgicConcilium.id("concilium"))) {
                    nodes.addAll((java.util.List<?>) list);
                }
            });
            for (Object node : nodes) {
                var entryOf = node.getClass().getDeclaredMethod("entry");
                entryOf.setAccessible(true);
                var entry = (com.leclowndu93150.thaumaturge.api.research.IResearchEntry) entryOf.invoke(node);
                box[0] = Math.min(box[0], entry.column() * 24);
                box[1] = Math.max(box[1], entry.column() * 24);
                box[2] = Math.min(box[2], entry.row() * 24);
                box[3] = Math.max(box[3], entry.row() * 24);
            }
            LOG.info("TCTEST research entry box x {}..{} y {}..{}", box[0], box[1], box[2], box[3]);
            return box[0] == Integer.MAX_VALUE ? null : box;
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.error("TCTEST research entry box failed", e);
            return null;
        }
    }

    /** View positions that cover lo..hi with about a quarter overlap. */
    private static java.util.List<Integer> tiles(int lo, int hi, int view) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        int step = Math.max(1, view * 3 / 4);
        for (int v = lo; ; v += step) {
            out.add(Math.min(v, hi));
            if (v >= hi) {
                break;
            }
        }
        return out;
    }

    private static boolean place(Minecraft mc, double x, double y, float zoom) {
        var screen = mc.screen;
        if (screen == null || !screen.getClass().getName().equals(BROWSER)) {
            return false;
        }
        setField(screen.getClass(), screen, "screenZoom", zoom);
        setField(screen.getClass(), screen, "tempMapX", x);
        setField(screen.getClass(), screen, "guiMapX", x);
        setField(screen.getClass(), screen, "tempMapY", y);
        setField(screen.getClass(), screen, "guiMapY", y);
        return true;
    }

    private static void openCreative(Minecraft mc) {
        run(mc, "gamemode creative @a");
        setField(net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen.class, null, "selectedTab",
                com.thaumaturgicconcilium.TCRegistry.TAB.get());
        mergePlan.add(mergeIndex, () -> {
            mc.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(mc.player,
                    mc.level.enabledFeatures(), mc.options.operatorItemsTab().get()));
            mergeWait = 10;
        });
        mergeWait = 10;
    }

    private static float creativeLast = -1f;

    /** One shot of the creative tab per five rows, stopping once the list has reached its end. */
    private static void creativePage(Minecraft mc, int n) {
        if (!(mc.screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen screen)) {
            LOG.error("TCTEST creative screen not open: {}", mc.screen);
            return;
        }
        float offs = (float) getField(screen.getClass(), screen, "scrollOffs");
        if (n > 0 && offs <= creativeLast) {
            return;
        }
        creativeLast = offs;
        StringBuilder ids = new StringBuilder();
        for (int i = 0; i < 45; i++) {
            var stack = screen.getMenu().getSlot(i).getItem();
            ids.append(stack.isEmpty() ? "-" : net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()).append(i % 9 == 8 ? " | " : " ");
        }
        LOG.info("TCTEST creative page {} scroll {} items {}", n, offs, ids);
        mergeShot(mc, "tcmerge_creative_" + n);
        mergePlan.add(mergeIndex, () -> {
            screen.mouseScrolled(screen.width / 2.0, screen.height / 2.0, 0.0, -5.0);
            mergeWait = 6;
        });
    }

    private static void mergeShot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> { });
        LOG.info("TCTEST merge shot {}", name);
        mergeWait = 4;
    }

    private static Object getField(Class<?> cls, Object target, String name) {
        try {
            var f = cls.getDeclaredField(name);
            f.setAccessible(true);
            return f.get(target);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("TCTEST field " + name, e);
        }
    }

    private static void setField(Class<?> cls, Object target, String name, Object value) {
        try {
            var f = cls.getDeclaredField(name);
            f.setAccessible(true);
            f.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("TCTEST field " + name, e);
        }
    }

    private static void invoke(Class<?> cls, Object target, String name, Object... args) {
        for (var m : cls.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                try {
                    m.setAccessible(true);
                    m.invoke(target, args);
                    return;
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException("TCTEST method " + name, e);
                }
            }
        }
        throw new IllegalStateException("TCTEST no method " + name);
    }

    private static void millShot(Minecraft mc, String name) {
        Screenshot.grab(mc.gameDirectory, "tcmill_" + name + ".png", mc.getMainRenderTarget(), msg -> { });
        int frame = mc.player != null && mc.player.isUsingItem() ? mc.player.getUseItemRemainingTicks() % 16 : 0;
        LOG.info("TCTEST mill shot {} using={} frame={}", name, mc.player != null && mc.player.isUsingItem(), frame);
    }

    private static void syringeShot(Minecraft mc, String context) {
        Screenshot.grab(mc.gameDirectory, "tcheld_" + HELD.substring(HELD.indexOf(':') + 1) + "_" + context + ".png", mc.getMainRenderTarget(), msg -> { });
        LOG.info("TCTEST syringe shot {}", context);
    }

    private static void run(Minecraft mc, String... commands) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> {
                for (String c : commands) {
                    server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
                }
            });
        }
    }

    /** A tp that puts a spectator's eye at (ex, ey, ez) looking at (tx, ty, tz). */
    private static String camera(double ex, double ey, double ez, double tx, double ty, double tz) {
        double dx = tx - ex;
        double dy = ty - ey;
        double dz = tz - ez;
        double yaw = Math.toDegrees(Math.atan2(-dx, dz));
        double pitch = -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        return String.format(java.util.Locale.ROOT, "tp @a %.3f %.3f %.3f %.2f %.2f", ex, ey - 1.62, ez, yaw, pitch);
    }

    private static void deleteOldWorld(Minecraft mc) {
        LevelStorageSource source = mc.getLevelSource();
        if (!source.levelExists(WORLD)) {
            return;
        }
        try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
            access.deleteLevel();
            LOG.info("TCTEST deleted old world {}", WORLD);
        } catch (Exception e) {
            LOG.warn("TCTEST could not delete old world {}", WORLD, e);
        }
    }

    /**
     * Superflat: grass at y=-61, the player stands at y=-60. A row of Destabilized Crystals (empty and filled with
     * several aspects, so the tint shows) at z=0, and the new entities summoned above it in a row at z=1.
     */
    private static void build(Minecraft mc) {
        mc.options.hideGui = true;
        mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
        java.util.List<String> commands = new java.util.ArrayList<>(java.util.List.of(
            "time set noon", "weather clear", "gamerule advance_time false", "gamerule advance_weather false",
            "gamerule spawn_mobs false", "fill -10 -60 -4 10 -52 8 minecraft:air"));
        String[] aspects = {"", "ignis", "aqua", "terra", "aer", "ordo", "perditio", "vitium"};
        for (int i = 0; i < aspects.length; i++) {
            String nbt = aspects[i].isEmpty() ? "" : "{aspect:\"thaumaturge:" + aspects[i] + "\",capacity:5}";
            commands.add("setblock " + (i - 4) + " -60 0 thaumaturgicconcilium:destabilized_crystal" + nbt);
        }
        String[] entities = {"compressed_blast", "positive_burst_orb", "charged_wisp", "wrath_effect", "distortion_effect",
            "concentrated_warp_charge", "shard_powder", "thrown_bottle"};
        for (int i = 0; i < entities.length; i++) {
            commands.add("summon thaumaturgicconcilium:" + entities[i] + " " + (i - 4 + 0.5) + " -58.5 1.5 {NoGravity:1b}");
        }
        commands.add("tp @a 0.5 -60 6.5 180 8");
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            LOG.error("TCTEST no integrated server");
            return;
        }
        server.execute(() -> {
            for (String c : commands) {
                LOG.info("TCTEST /{}", c);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
            LOG.info("TCTEST blocks placed");
        });
    }

    /** Second scene: the phase 2 mobs in two rows, frozen (NoAI) so they hold still for the shot. */
    private static void mobs(Minecraft mc) {
        java.util.List<String> commands = new java.util.ArrayList<>(java.util.List.of(
            "kill @e[type=!player]", "fill -10 -60 -4 10 -52 8 minecraft:air"));
        String[] back = {"thaumaturge", "mad_thaumaturge", "dissolved", "quicksilver_elemental", "vengeful_golem",
            "overanimated", "nether_explorer"};
        String[] front = {"paranoid_warrior", "crimson_paladin", "crimson_archer", "crimson_ranger", "taint_spider_smart",
            "thaum_gib", "upcoming_hole", "crimson_orb"};
        for (int i = 0; i < back.length; i++) {
            commands.add("summon thaumaturgicconcilium:" + back[i] + " " + (i * 1.6 - 4.8) + " -60 -1 {NoAI:1b,Rotation:[0f,0f]}");
        }
        for (int i = 0; i < front.length; i++) {
            commands.add("summon thaumaturgicconcilium:" + front[i] + " " + (i * 1.3 - 4.55) + " -60 2 {NoAI:1b,NoGravity:1b,Rotation:[0f,0f]}");
        }
        commands.add("tp @a 0.5 -59 9.5 180 10");
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            for (String c : commands) {
                LOG.info("TCTEST /{}", c);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
            LOG.info("TCTEST mobs placed");
        });
    }

    private static final String[] PHASE3_CLEAR = {"kill @e[type=!player]", "gamerule mob_griefing false",
        "fill -10 -60 -8 16 -50 8 minecraft:air", "fill -1 -61 -8 16 -61 6 minecraft:grass_block"};
    /** Third scene: the phase 3 rift set (chained rift over its Hex, Lithographer, Vis Condenser, Void Reality, items). */
    private static final String[] RIFT_SCENE = {
        "fill 1 -60 1 3 -60 3 thaumaturgicconcilium:hex_of_predictability[master=false]",
        "setblock 2 -60 2 thaumaturgicconcilium:hex_of_predictability[master=true]",
        "summon thaumaturgicconcilium:flux_rift 2.5 -57 2.5 {RiftSize:40,MaxSize:40,RiftSeed:7,Chained:1b,Hex:[I;2,-60,2]}",
        "setblock 9 -60 2 thaumaturgicconcilium:lithographer[axis=x]",
        "setblock 12 -60 2 thaumaturgicconcilium:vis_condenser",
        "setblock 14 -60 2 thaumaturgicconcilium:void_reality",
        "fill 1 -60 -4 3 -60 -2 thaumaturgicconcilium:hex_of_predictability_thick[master=false]",
        "setblock 2 -60 -3 thaumaturgicconcilium:hex_of_predictability_thick[master=true]",
        "summon item 9.5 -58.5 5.5 {Item:{id:\"thaumaturgicconcilium:rift_gem\",count:1},NoGravity:1b,PickupDelay:32767,Age:-32768}",
        "summon item 10.5 -58.5 5.5 {Item:{id:\"thaumaturgicconcilium:terra_cast_gem\",count:1},NoGravity:1b,PickupDelay:32767,Age:-32768}",
        "summon item 11.5 -58.5 5.5 {Item:{id:\"thaumaturgicconcilium:astral_monitor\",count:1},NoGravity:1b,PickupDelay:32767,Age:-32768}",
        "summon item 12.5 -58.5 5.5 {Item:{id:\"thaumaturgicconcilium:coagulating_eye_drops\",count:1},NoGravity:1b,PickupDelay:32767,Age:-32768}",
        "summon item 13.5 -58.5 5.5 {Item:{id:\"thaumaturgicconcilium:warped_thaumaturge_drum\",count:1},NoGravity:1b,PickupDelay:32767,Age:-32768}"};
    /** Fourth scene: the phase 3 bosses and flesh set. The Peeler needs the Hex under it or it bursts. */
    private static final String[] BOSS_SCENE = {
        "setblock 0 -60 2 thaumaturgicconcilium:flesh_crucible{flesh:48}",
        "setblock 2 -60 2 thaumaturgicconcilium:solid_void",
        "summon thaumaturgicconcilium:brightest_one 5 -59 2 {NoAI:1b,Type:\"thaumaturge:ignis\"}",
        "summon thaumaturgicconcilium:lesser_crimson_portal 9 -60 2 {NoAI:1b}",
        "summon thaumaturgicconcilium:crimson_pontifex 12 -60 2 {NoAI:1b,equipment:{mainhand:{id:\"thaumaturgicconcilium:pontifex_hammer\"},"
            + "head:{id:\"thaumaturgicconcilium:pontifex_robe_head\"},chest:{id:\"thaumaturgicconcilium:pontifex_robe_chest\"},"
            + "legs:{id:\"thaumaturgicconcilium:pontifex_robe_legs\"},feet:{id:\"thaumaturgicconcilium:pontifex_robe_feet\"}}}",
        "setblock 14 -61 2 thaumaturgicconcilium:hex_of_predictability",
        "summon thaumaturgicconcilium:material_peeler 14 -59 2",
        "summon thaumaturgicconcilium:protolimb 1 -59 5 {NoAI:1b,Type:0b}",
        "summon thaumaturgicconcilium:protolimb 3 -59 5 {NoAI:1b,Type:1b}",
        "summon thaumaturgicconcilium:protolimb 5 -59 5 {NoAI:1b,Type:2b}",
        "summon thaumaturgicconcilium:protolimb 7 -59 5 {NoAI:1b,Type:3b}",
        "summon thaumaturgicconcilium:protolimb 9 -59 5 {NoAI:1b,Type:4b}",
        "summon thaumaturgicconcilium:protolimb 11 -59 5 {NoAI:1b,Type:5b}",
        "summon thaumaturgicconcilium:protobody_item 13 -60 5 {Item:{id:\"thaumaturgicconcilium:protobody\",count:1},PickupDelay:32767,Age:-32768}",
        "summon armor_stand 15 -60 5 {equipment:{head:{id:\"thaumaturgicconcilium:pontifex_robe_head\"},"
            + "chest:{id:\"thaumaturgicconcilium:pontifex_robe_chest\"},legs:{id:\"thaumaturgicconcilium:pontifex_robe_legs\"},"
            + "feet:{id:\"thaumaturgicconcilium:pontifex_robe_feet\"}}}"};

    /** Fifth scene (partner mods loaded): the Witchery mobs and the Burning Site. */
    private static final String[] WITCHERY_SCENE = {
        "summon thaumaturgicconcilium:sloppy_alchemist 0 -60 0 {NoAI:1b,Rotation:[180f,0f],Passengers:[{id:\"thaumaturgicconcilium:chort\",NoAI:1b}]}",
        "summon thaumaturgicconcilium:sloppy_alchemist 2 -60 0 {NoAI:1b,Rotation:[180f,0f]}",
        "summon thaumaturgicconcilium:chort 4 -60 0 {NoAI:1b,Rotation:[180f,0f]}",
        "summon thaumaturgicconcilium:burned_witch 6 -59 0 {NoAI:1b,Rotation:[180f,0f]}",
        "place template thaumaturgicconcilium:burning_site 7 -61 -4"};
    /** Sixth scene (partner mods loaded): Horizons creatures, the Red-Powered Mind, syringe, seals and bracelets. */
    private static final String[] THAUMIC_COMPAT_SCENE = {
        "summon thaumaturgicconcilium:golem_bydlo 2 -60 0 {NoAI:1b,Rotation:[180f,0f]}",
        "summon thaumaturgicconcilium:red_powered_mind 5 -60 0 {NoAI:1b}",
        "setblock 7 -60 0 thaumaturgicconcilium:red_powered_mind",
        "setblock 8 -60 0 minecraft:lever[face=floor,facing=east,powered=true]",
        "summon thaumaturgicconcilium:dope_squid 10 -59 0 {NoAI:1b}",
        "summon minecraft:item_display 12 -59.5 0 {item:{id:\"thaumaturgicconcilium:drainage_syringe\"}}",
        "summon minecraft:item_display 13 -59.5 0 {item:{id:\"thaumaturgicconcilium:valet_seal\"}}",
        "summon minecraft:item_display 14 -59.5 0 {item:{id:\"thaumaturgicconcilium:assistant_seal\"}}",
        "summon minecraft:item_display 15 -59.5 0 {item:{id:\"thaumaturgicconcilium:casting_bracelet_infernal\"}}",
        "summon minecraft:item_display 12 -59.5 2 {item:{id:\"thaumaturgicconcilium:casting_bracelet_tainted\"}}",
        "summon minecraft:item_display 13 -59.5 2 {item:{id:\"thaumaturgicconcilium:casting_bracelet_warpwood\"}}",
        "summon minecraft:item_display 14 -59.5 2 {item:{id:\"thaumaturgicconcilium:red_powered_mind\"}}"};

    /** Limb check: a frozen row of Alive Limbs (types 0-5) behind two Overanimated that die on the next step. */
    private static final String[] LIMB_SCENE = {
        "summon thaumaturgicconcilium:thaum_gib -3.5 -60 0.5 {NoAI:1b,Type:0,Rotation:[0f,0f]}",
        "summon thaumaturgicconcilium:thaum_gib -2 -60 0.5 {NoAI:1b,Type:1,Rotation:[0f,0f]}",
        "summon thaumaturgicconcilium:thaum_gib -0.5 -60 0.5 {NoAI:1b,Type:2,Rotation:[0f,0f]}",
        "summon thaumaturgicconcilium:thaum_gib 1 -60 0.5 {NoAI:1b,Type:3,Rotation:[0f,0f]}",
        "summon thaumaturgicconcilium:thaum_gib 2.5 -60 0.5 {NoAI:1b,Type:4,Rotation:[0f,0f]}",
        "summon thaumaturgicconcilium:thaum_gib 4 -60 0.5 {NoAI:1b,Type:5,Rotation:[0f,0f]}",
        "summon thaumaturgicconcilium:overanimated -1.5 -60 3.5 {NoAI:1b,Rotation:[0f,0f]}",
        "summon thaumaturgicconcilium:overanimated 2.5 -60 3.5 {NoAI:1b,Rotation:[0f,0f]}"};

    private static void command(Minecraft mc, String c) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> {
                LOG.info("TCTEST /{}", c);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            });
        }
    }

    private static void scene(Minecraft mc, String[] scene) {
        scene(mc, scene, "tp @a 7.5 -57 15.5 180 15");
    }

    /** Clears the area and builds one later scene, then moves the camera. */
    private static void scene(Minecraft mc, String[] scene, String camera) {
        java.util.List<String> commands = new java.util.ArrayList<>(java.util.List.of(PHASE3_CLEAR));
        commands.addAll(java.util.List.of(scene));
        commands.add(camera);
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            for (String c : commands) {
                LOG.info("TCTEST /{}", c);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
            LOG.info("TCTEST scene placed");
        });
    }

    private static void shot(Minecraft mc) {
        String name = "tctest_" + (System.currentTimeMillis() / 1000) + ".png";
        File file = new File(new File(mc.gameDirectory, "screenshots"), name);
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), msg -> LOG.info("TCTEST screenshot message: {}", msg.getString()));
        LOG.info("TCTEST shot {}", file.getAbsolutePath());
    }

    private static void finish(Minecraft mc) {
        finished = true;
        LOG.info("TCTEST stopping client");
        mc.stop();
    }
}

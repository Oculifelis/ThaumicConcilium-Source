package com.thaumaturgicconcilium.cult.client;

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
import com.thaumaturgicconcilium.cult.CultContent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import org.slf4j.Logger;

/**
 * Development-only automated client check, inert unless the JVM runs with -Dthaumaturgicconcilium.cult_autotest (only the Gradle dev run
 * passes it with -Prevautotest, see build.gradle). It makes a fresh creative superflat world
 * "crtest", sets out the phase 7 blocks (the runed obsidian, the Nethermind, the lures, the stones and the translucent
 * concentrate jar), takes one screenshot, logs "CRTEST" lines and stops the client.
 */
@EventBusSubscriber(modid = CultContent.MODID, value = Dist.CLIENT)
public final class CRClientAutotest {
    private static final String MODE = System.getProperty("thaumaturgicconcilium.cult_autotest");
    private static final Logger LOG = LogUtils.getLogger();
    private static final String WORLD = "crtest";
    private static final long TIMEOUT_NANOS = 4L * 60L * 1_000_000_000L;

    private static boolean titleSeen;
    private static boolean creating;
    private static long titleAt;
    private static int idleTicks;
    private static int worldTicks;
    private static boolean finished;

    private CRClientAutotest() {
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
            LOG.info("CRTEST timeout");
            finish(mc);
            return;
        }
        try {
            step(mc);
        } catch (Throwable t) {
            LOG.error("CRTEST step failed", t);
        }
    }

    private static void step(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            if (!creating && mc.screen != null && !(mc.screen instanceof TitleScreen) && mc.getOverlay() == null && ++idleTicks > 200) {
                LOG.info("CRTEST dismissing {}", mc.screen.getClass().getName());
                mc.setScreen(new TitleScreen());
                idleTicks = 0;
            }
            if (!creating && mc.screen instanceof TitleScreen title && mc.getOverlay() == null) {
                creating = true;
                titleSeen = true;
                titleAt = System.nanoTime();
                LOG.info("CRTEST title");
                mc.options.pauseOnLostFocus = false;
                mc.options.getSoundSourceOptionInstance(net.minecraft.sounds.SoundSource.MASTER).set(0.0);
                mc.options.framerateLimit().set(30);
                mc.options.renderDistance().set(4);
                mc.options.simulationDistance().set(4);
                deleteOldWorld(mc);
                LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, LevelSettings.DifficultySettings.DEFAULT, true, WorldDataConfiguration.DEFAULT);
                LOG.info("CRTEST creating world {}", WORLD);
                mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261101L, false, false), WorldPresets::createFlatWorldDimensions, title);
            }
            return;
        }
        if (mc.screen instanceof PauseScreen) {
            mc.setScreen(null);
        }
        worldTicks++;
        if (worldTicks == 1) {
            LOG.info("CRTEST joined");
        } else if (worldTicks == 60) {
            build(mc);
        } else if (worldTicks == 100) {
            gauntletCheck(mc);
        } else if (worldTicks == 110) {
            crimsonGive(mc);
        } else if (worldTicks == 130) {
            crimsonCheck(mc);
        } else if (worldTicks == 160) {
            shot(mc);
        } else if (worldTicks >= 170 && worldTicks <= 250 && (worldTicks - 170) % 40 == 0) {
            wearOnPlayer(mc, (worldTicks - 170) / 40);
        } else if (worldTicks >= 200 && worldTicks <= 290 && (worldTicks - 200) % 40 == 0) {
            shot(mc);
        } else if (worldTicks == 300) {
            LOG.info("CRTEST done");
            finish(mc);
        }
    }

    private static void deleteOldWorld(Minecraft mc) {
        LevelStorageSource source = mc.getLevelSource();
        if (!source.levelExists(WORLD)) {
            return;
        }
        try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
            access.deleteLevel();
            LOG.info("CRTEST deleted old world {}", WORLD);
        } catch (Exception e) {
            LOG.warn("CRTEST could not delete old world {}", WORLD, e);
        }
    }

    /**
     * Superflat: grass at y=-61, the player stands at y=-60. One row at z=0 facing the camera 7 blocks south: the three
     * cult armour sets on armour stands, a Crimson Archer, the Overgrown Taintacle and a Thaumaturge villager, all
     * without behavior so they hold still for the shot.
     */
    private static void build(Minecraft mc) {
        mc.options.hideGui = true;
        mc.options.chatVisibility().set(net.minecraft.world.entity.player.ChatVisiblity.HIDDEN);
        java.util.List<String> commands = new java.util.ArrayList<>(java.util.List.of(
            "time set noon", "weather clear", "gamerule advance_time false", "gamerule advance_weather false",
            "gamerule spawn_mobs false", "fill -10 -60 -4 10 -52 8 minecraft:air"));
        String[] sets = {"ancient_crimson", "crimson_paladin", "crimson_ranger"};
        for (int i = 0; i < sets.length; i++) {
            String n = "thaumaturgicconcilium:" + sets[i];
            commands.add("summon minecraft:armor_stand " + (i * 2 - 5) + ".5 -60 0.5 {Rotation:[0f,0f],ShowArms:1b,"
                + "equipment:{head:{id:\"" + n + "_helmet\"},chest:{id:\"" + n + "_chestplate\"},legs:{id:\"" + n + "_leggings\"}}}");
        }
        commands.add("summon thaumaturgicconcilium:overgrown_taintacle 3.5 -60 0.5 {NoAI:1b,PersistenceRequired:1b}");
        commands.add("summon minecraft:villager 5.5 -60 0.5 {NoAI:1b,Rotation:[0f,0f],"
            + "VillagerData:{profession:\"thaumaturgicconcilium:thaumaturge\",level:2,type:\"minecraft:plains\"}}");
        commands.add("tp @a 0.5 -59 7.5 180 12");
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            LOG.error("CRTEST no integrated server");
            return;
        }
        server.execute(() -> {
            for (String c : commands) {
                LOG.info("CRTEST /{}", c);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
            LOG.info("CRTEST entities placed");
        });
    }

    /** The player wears one set (0 ancient crimson, 1 paladin, 2 ranger) and is seen from the front in third person. */
    private static void wearOnPlayer(Minecraft mc, int set) {
        String[] sets = {"ancient_crimson", "crimson_paladin", "crimson_ranger"};
        String n = "thaumaturgicconcilium:" + sets[set];
        mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        IntegratedServer server = mc.getSingleplayerServer();
        if (server == null) {
            return;
        }
        server.execute(() -> {
            for (String c : new String[] {"item replace entity @p armor.head with " + n + "_helmet",
                    "item replace entity @p armor.chest with " + n + "_chestplate",
                    "item replace entity @p armor.legs with " + n + "_leggings", "tp @p 0.5 -60 7.5 0 0"}) {
                LOG.info("CRTEST /{}", c);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
            }
        });
    }

    /**
     * With Caster's Gauntlet installed, casts a Hex and a plain Thaumaturge spell from a gauntlet in the player's hand
     * (events only, nothing hits anything) and logs the power each gets: Hex must get the gauntlet_bonus data map's extra
     * power on top of the gauntlet's own, the plain spell only the gauntlet's own.
     */
    private static void gauntletCheck(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (!net.neoforged.fml.ModList.get().isLoaded("casters_gauntlet") || server == null) {
            LOG.info("CRTEST gauntlet skipped");
            return;
        }
        server.execute(() -> {
            net.minecraft.server.level.ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            var item = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("casters_gauntlet", "casters_gauntlet_basic"));
            net.minecraft.world.item.ItemStack gauntlet = new net.minecraft.world.item.ItemStack(item);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, gauntlet);
            var partKey = com.leclowndu93150.thaumaturge.api.spell.part.SpellPart.REGISTRY_KEY;
            float hex = cast(player, gauntlet, net.minecraft.resources.ResourceKey.create(partKey, CultContent.id("hex")));
            float plain = cast(player, gauntlet, com.leclowndu93150.thaumaturge.api.spell.Spell.ORIGIN);
            boolean tagged = gauntlet.is(com.thaumaturgicconcilium.cult.compat.GauntletBonus.CASTERS);
            boolean pass = tagged && plain > 1.0F && Math.abs(hex - plain * 1.2F) < 0.001F;
            LOG.info("CRTEST gauntlet tagged={} hex={} plain={} {}", tagged, hex, plain, pass ? "PASS" : "FAIL");
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, net.minecraft.world.item.ItemStack.EMPTY);
        });
    }

    /** Hands the player a gauntlet with the crimson cap fitted, made through the command parser like a datapack would. */
    private static void crimsonGive(Minecraft mc) {
        IntegratedServer server = mc.getSingleplayerServer();
        if (!net.neoforged.fml.ModList.get().isLoaded("casters_gauntlet") || server == null) {
            return;
        }
        String c = "item replace entity @p weapon.mainhand with casters_gauntlet:casters_gauntlet_basic[thaumaturge:wand_parts="
                + "{cap:\"thaumaturgicconcilium:crimson\",rod:\"casters_gauntlet:greatwood\"}]";
        server.execute(() -> {
            LOG.info("CRTEST /{}", c);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), c);
        });
    }

    /**
     * The crimson cap is registered, its items carry Caster's Gauntlet's part tags, and the gauntlet's trim tint (with
     * GauntletColorMixin applied) comes out crimson for the gauntlet in hand.
     */
    private static void crimsonCheck(Minecraft mc) {
        if (!net.neoforged.fml.ModList.get().isLoaded("casters_gauntlet")) {
            LOG.info("CRTEST crimson skipped");
            return;
        }
        try {
            boolean cap = com.leclowndu93150.thaumaturge.registry.TTWandParts.caps().containsKey(CultContent.id("crimson"));
            var capsTag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("casters_gauntlet", "finger_caps"));
            var settingTag = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                    net.minecraft.resources.Identifier.fromNamespaceAndPath("casters_gauntlet", "focus_setting"));
            boolean tags = new net.minecraft.world.item.ItemStack(com.thaumaturgicconcilium.cult.compat.GauntletCaps.FINGER_CAPS.get()).is(capsTag)
                    && new net.minecraft.world.item.ItemStack(com.thaumaturgicconcilium.cult.compat.GauntletCaps.FOCUS_SETTING.get()).is(settingTag);
            net.minecraft.world.item.ItemStack held = mc.player.getMainHandItem();
            Class<?> color = Class.forName("com.bocha.castersgauntlet.client.ClientItemModelRegistration$GauntletColor");
            Object trim = color.getDeclaredConstructor(int.class).newInstance(1);
            java.lang.reflect.Method calc = color.getMethod("calculate", net.minecraft.world.item.ItemStack.class,
                    net.minecraft.client.multiplayer.ClientLevel.class, net.minecraft.world.entity.LivingEntity.class);
            int tint = (Integer) calc.invoke(trim, held, mc.level, mc.player);
            boolean pass = cap && tags && tint == com.thaumaturgicconcilium.cult.compat.GauntletCaps.CRIMSON;
            LOG.info("CRTEST crimson cap={} tags={} held={} tint={} {}", cap, tags, held.getItem(), Integer.toHexString(tint),
                    pass ? "PASS" : "FAIL");
        } catch (Throwable t) {
            LOG.error("CRTEST crimson FAIL", t);
        }
    }

    private static float cast(net.minecraft.server.level.ServerPlayer player, net.minecraft.world.item.ItemStack held,
            net.minecraft.resources.ResourceKey<com.leclowndu93150.thaumaturge.api.spell.part.SpellPart> part) {
        var spell = com.leclowndu93150.thaumaturge.api.spell.Spell.empty()
                .withRoot(com.leclowndu93150.thaumaturge.api.spell.SpellNode.of(part));
        var event = new com.leclowndu93150.thaumaturge.api.spell.event.SpellCastEvent.Pre(player, held, spell, 1.0F, 1.0F);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);
        return event.power();
    }

    private static void shot(Minecraft mc) {
        String name = "crtest_" + (System.currentTimeMillis() / 1000) + ".png";
        File file = new File(new File(mc.gameDirectory, "screenshots"), name);
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1, msg -> LOG.info("CRTEST screenshot message: {}", msg.getString()));
        LOG.info("CRTEST shot {}", file.getAbsolutePath());
    }

    private static void finish(Minecraft mc) {
        finished = true;
        LOG.info("CRTEST stopping client");
        mc.stop();
    }
}

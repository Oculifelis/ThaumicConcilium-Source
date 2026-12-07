package com.thaumaturgicconcilium.cult.village;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import com.thaumaturgicconcilium.cult.CultContent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import org.jetbrains.annotations.Nullable;

/**
 * The Thaumaturge villager's trades, read from {@code data/<ns>/villager_trade/thaumaturge/<level>/*.json}. Each file
 * holds {@code wants} (item id, optional components, count as a number or {@code {"min","max"}}), {@code gives},
 * {@code max_uses}, {@code xp} and {@code reputation_discount}. Packs add, change or remove trades by adding or
 * overriding these files.
 */
@EventBusSubscriber(modid = CultContent.MODID)
public final class CRTrades extends SimpleJsonResourceReloadListener {
    private static final String DIR = "villager_trade";
    private static final String PROFESSION = "thaumaturge";
    private static volatile Map<Integer, List<JsonObject>> trades = Map.of();

    private CRTrades() {
        super(new Gson(), DIR);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<Integer, List<JsonObject>> out = new java.util.TreeMap<>();
        files.forEach((id, json) -> {
            String[] parts = id.getPath().split("/");
            if (parts.length != 3 || !parts[0].equals(PROFESSION) || !json.isJsonObject()) {
                return;
            }
            try {
                int level = Integer.parseInt(parts[1]);
                if (level >= 1 && level <= 5) {
                    out.computeIfAbsent(level, l -> new ArrayList<>()).add(json.getAsJsonObject());
                }
            } catch (NumberFormatException e) {
                CultContent.LOG.warn("Villager trade {} has no level number in its path", id);
            }
        });
        trades = out;
    }

    @SubscribeEvent
    public static void addListener(AddReloadListenerEvent event) {
        event.addListener(new CRTrades());
    }

    /** Fires after every data load (tags updated), so the trades read just before are in place. */
    @SubscribeEvent
    public static void villagerTrades(VillagerTradesEvent event) {
        if (event.getType() != CRVillagers.THAUMATURGE.get()) {
            return;
        }
        trades.forEach((level, list) -> {
            for (JsonObject json : list) {
                event.getTrades().get(level.intValue()).add(new JsonListing(json));
            }
        });
    }

    private record JsonListing(JsonObject json) implements VillagerTrades.ItemListing {
        @Override
        public @Nullable MerchantOffer getOffer(Entity trader, RandomSource random) {
            RegistryOps<JsonElement> ops = trader.level().registryAccess().createSerializationContext(JsonOps.INSTANCE);
            JsonObject wants = GsonHelper.getAsJsonObject(json, "wants").deepCopy();
            wants.addProperty("count", sampleCount(wants.get("count"), random));
            ItemCost cost = ItemCost.CODEC.parse(ops, wants).resultOrPartial(CultContent.LOG::warn).orElse(null);
            ItemStack gives = ItemStack.CODEC.parse(ops, GsonHelper.getAsJsonObject(json, "gives"))
                    .resultOrPartial(CultContent.LOG::warn).orElse(ItemStack.EMPTY);
            if (cost == null || gives.isEmpty()) {
                return null;
            }
            return new MerchantOffer(cost, gives, GsonHelper.getAsInt(json, "max_uses", 12), GsonHelper.getAsInt(json, "xp", 1),
                    GsonHelper.getAsFloat(json, "reputation_discount", 0.05F));
        }

        private static int sampleCount(@Nullable JsonElement count, RandomSource random) {
            if (count == null) {
                return 1;
            }
            if (count.isJsonObject()) {
                JsonObject o = count.getAsJsonObject();
                int min = GsonHelper.getAsInt(o, "min", 1);
                int max = GsonHelper.getAsInt(o, "max", min);
                return min + random.nextInt(Math.max(1, max - min + 1));
            }
            return count.getAsInt();
        }
    }
}

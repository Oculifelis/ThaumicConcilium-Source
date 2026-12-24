package com.thaumaturgicconcilium.crimson;

import com.leclowndu93150.thaumaturge.content.eldritch.site.ObeliskSitePiece;
import com.leclowndu93150.thaumaturge.content.eldritch.site.ObeliskSiteStructure;
import com.thaumaturgicconcilium.TCDataMaps;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jspecify.annotations.Nullable;

/**
 * Crimson Offering: used on the ground of a cult ritual site (Thaumaturge's eldritch obelisk site
 * {@code thaumaturge:cult_ritual}) it is consumed and calls the {@link CrimsonKing}, who rises through a short ritual.
 * It refuses when a King already walks within {@link #KING_RANGE} blocks.
 */
public class CrimsonOfferingItem extends Item {
    /** The obelisk site the offering must be made at. */
    public static final String SITE = "thaumaturge:cult_ritual";
    /** No second King while one is this close, in blocks. */
    public static final double KING_RANGE = 64.0;

    public CrimsonOfferingItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level)) {
            return InteractionResult.SUCCESS;
        }
        Player player = ctx.getPlayer();
        BlockPos pos = ctx.getClickedPos();
        if (!atRitualSite(level, pos)) {
            tell(player, "message.thaumaturgicconcilium.crimson_offering.no_site");
            return InteractionResult.FAIL;
        }
        if (level.getDifficulty() == Difficulty.PEACEFUL) {
            tell(player, "message.thaumaturgicconcilium.crimson_offering.peaceful");
            return InteractionResult.FAIL;
        }
        if (kingNear(level, pos)) {
            tell(player, "message.thaumaturgicconcilium.crimson_offering.king_near");
            return InteractionResult.FAIL;
        }
        if (call(level, pos.above()) == null) {
            return InteractionResult.FAIL;
        }
        if (player == null || !player.getAbilities().instabuild) {
            ctx.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS_SERVER;
    }

    private static void tell(@Nullable Player player, String key) {
        if (player != null) {
            player.sendOverlayMessage(Component.translatable(key).withStyle(ChatFormatting.DARK_RED));
        }
    }

    /** True when a Crimson King is alive within {@link #KING_RANGE} of that spot. */
    public static boolean kingNear(ServerLevel level, BlockPos pos) {
        double r = TCDataMaps.cultTuning(TCCrimson.CRIMSON_KING.get(), "offering_king_range", KING_RANGE);
        return !level.getEntitiesOfClass(CrimsonKing.class, new net.minecraft.world.phys.AABB(pos).inflate(r), CrimsonKing::isAlive).isEmpty();
    }

    /** True when that block lies within a cult ritual obelisk site. */
    public static boolean atRitualSite(ServerLevel level, BlockPos pos) {
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, h -> h.value() instanceof ObeliskSiteStructure);
        if (!start.isValid()) {
            return false;
        }
        StructurePieceSerializationContext context = StructurePieceSerializationContext.fromLevel(level);
        for (StructurePiece piece : start.getPieces()) {
            if (piece instanceof ObeliskSitePiece && piece.getBoundingBox().isInside(pos)
                    && SITE.equals(piece.createTag(context).getStringOr("Site", ""))) {
                return true;
            }
        }
        return false;
    }

    /** Calls a King at that spot in his ritual; returns him, or null if he could not be made. */
    public static @Nullable CrimsonKing call(ServerLevel level, BlockPos at) {
        CrimsonKing king = TCCrimson.CRIMSON_KING.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        if (king == null) {
            return null;
        }
        king.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, level.getRandom().nextFloat() * 360.0F, 0.0F);
        king.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.MOB_SUMMONED, null);
        king.beginRitual();
        king.setPersistenceRequired();
        level.addFreshEntity(king);
        return king;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.thaumaturgicconcilium.crimson_offering.desc").withStyle(ChatFormatting.DARK_RED));
    }
}

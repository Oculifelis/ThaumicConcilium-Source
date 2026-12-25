package com.thaumaturgicconcilium.mixin.compat;

import com.thaumaturgicconcilium.mixin.MixinReport;
import java.util.List;
import java.util.Set;
import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/** Applies the compat mixins only when the mod they target is installed. */
public final class CompatMixinPlugin implements IMixinConfigPlugin {
    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("GauntletColorMixin")) {
            return loaded("casters_gauntlet");
        }
        if (mixinClassName.endsWith("BasesDuelistPortalMixin") || mixinClassName.endsWith("BasesSeerRitualMixin")) {
            return loaded("thaumaturgicbases");
        }
        return true;
    }

    private static boolean loaded(String modId) {
        LoadingModList list = LoadingModList.get();
        return list != null && list.getModFileById(modId) != null;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        MixinReport.report(targetClassName, targetClass, mixinClassName, mixinInfo);
    }
}

package dev.hypergamy.mixin;

import dev.hypergamy.client.PartBones;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ModelPart.class)
abstract class ModelPartMixin implements PartBones.Named {
    @Shadow @Final private List<ModelPart.Cube> cubes;
    @Shadow @Final private Map<String, ModelPart> children;
    @Unique private String hypergamy$ownName;
    @Unique private ModelPart hypergamy$above;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void hypergamy$nameChildren(CallbackInfo info) {
        children.forEach((name, part) -> ((PartBones.Named) (Object) part).hypergamy$name(name, (ModelPart) (Object) this));
    }

    @Override public String hypergamy$name() { return hypergamy$ownName; }
    @Override public ModelPart hypergamy$parent() { return hypergamy$above; }
    @Override public List<ModelPart.Cube> hypergamy$cubes() { return cubes; }
    @Override public Map<String, ModelPart> hypergamy$children() { return children; }

    @Override
    public void hypergamy$name(String name, ModelPart parent) {
        hypergamy$ownName = name;
        hypergamy$above = parent;
    }
}

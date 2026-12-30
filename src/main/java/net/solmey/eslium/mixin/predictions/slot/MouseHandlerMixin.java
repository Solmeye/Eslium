package net.solmey.eslium.mixin.predictions.slot;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.MouseHandler;
import net.solmey.eslium.Eslium;
import net.solmey.eslium.util.InteractionManager;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {

    @Inject(
        method = "onScroll",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Inventory;setSelectedSlot(I)V"
        )
   )
    private void eslium$onScroll(CallbackInfo ci) {
        if (!Eslium.shouldWork())
            return;

        //System.out.println("Slot predictions cancelled by mouse interaction");
        InteractionManager.cancelSlotPredictions();
	}
}

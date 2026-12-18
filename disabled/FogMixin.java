package quarry.client.mixin;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.BackgroundRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.Fog;
import net.minecraft.client.render.FogShape;
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import quarry.client.Config;

@Environment(EnvType.CLIENT)
@Mixin({BackgroundRenderer.class})
public abstract class FogMixin {
   @Inject(method = {"applyFog"}, at = {@At("RETURN")}, cancellable = true, require = 0)
   private static void quarry$fog(Camera camera, BackgroundRenderer.FogType fogType, Vector4f color,
         float viewDistance, boolean thickenFog, float tickDelta, CallbackInfoReturnable<Fog> cir) {
      if (!Config.get("customfog") || fogType != BackgroundRenderer.FogType.FOG_TERRAIN) {
         return;
      }

      int[] colors = {Config.accent(), 0x8B4DFF, 0xFF6FB5, 0x4D8BFF, 0xE0413F, 0x3FD07A, 0xE8EEF5, 0x101018};
      int c = colors[Config.setting("customfog", "color")];
      float k = Config.setting("customfog", "density") / 100.0F;
      float end = viewDistance * (1.0F - 0.75F * k);
      cir.setReturnValue(new Fog(end * 0.1F, end, FogShape.CYLINDER,
            (c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F, 1.0F));
   }
}

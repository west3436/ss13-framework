package io.github.west3436.ss13.client.vision;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import io.github.west3436.ss13.api.FrameworkApi;
import java.io.IOException;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import org.jetbrains.annotations.Nullable;

/** The shader every vision mode is drawn with: a texture and a colour, faded out by distance. */
@EventBusSubscriber(modid = FrameworkApi.MOD_ID, value = Dist.CLIENT)
public final class VisionShader {
    private static @Nullable ShaderInstance shader;

    private VisionShader() {}

    @SubscribeEvent
    public static void register(RegisterShadersEvent event) throws IOException {
        event.registerShader(
                new ShaderInstance(
                        event.getResourceProvider(),
                        ResourceLocation.fromNamespaceAndPath(FrameworkApi.MOD_ID, "vision"),
                        DefaultVertexFormat.POSITION_TEX_COLOR),
                loaded -> shader = loaded);
    }

    /** The shader, or null until the resources have loaded. */
    static @Nullable ShaderInstance get() {
        return shader;
    }
}

package io.github.west3436.ss13.gametest;

import io.github.west3436.ss13.api.FrameworkApi;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * The test pipe's colour, as a mod registers its own: on the pipe alone, not on the block that hides
 * one, so a pipe the T-ray draws in that block's place has its colour only if the pipe's is asked.
 */
@EventBusSubscriber(modid = FrameworkApi.MOD_ID, value = Dist.CLIENT)
public final class TestVisionClient {
    private TestVisionClient() {}

    @SubscribeEvent
    public static void colors(RegisterColorHandlersEvent.Block event) {
        event.register(
                (state, level, pos, index) -> index == 0
                        ? state.getValue(TestVision.TestPipeBlock.COLOR).getTextureDiffuseColor()
                        : -1,
                TestVision.pipe());
    }
}

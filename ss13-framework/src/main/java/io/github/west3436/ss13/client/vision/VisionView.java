package io.github.west3436.ss13.client.vision;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.west3436.ss13.api.FrameworkApi;
import io.github.west3436.ss13.api.vision.VisionMode;
import io.github.west3436.ss13.api.vision.VisionModes;
import io.github.west3436.ss13.api.vision.VisionStyle;
import io.github.west3436.ss13.tick.TickBudget;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.lwjgl.opengl.GL11;

/**
 * Draws the vision modes the player at the screen has. While it has none, all this does is ask, once
 * a tick, whether it does.
 *
 * <p>It draws once the level is finished and before the hand, which clears the depth buffer anyway, so
 * it may clear it too and draw over everything.
 */
@EventBusSubscriber(modid = FrameworkApi.MOD_ID, value = Dist.CLIENT)
public final class VisionView {
    /** What every mode together may take of a client tick, in nanoseconds: 2 ms of its 50. */
    private static final long TICK_NANOS = 2_000_000;

    /** Half the width of an outline's lines, in blocks, and in pixels at the least. */
    private static final float HALF_LINE = 1 / 64.0F;

    private static final float HALF_LINE_PIXELS = 0.75F;

    /** How solid a model is drawn: enough to be clear, while the floor or wall over it shows too. */
    private static final float MODEL_ALPHA = 0.8F;

    private static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");

    /** The modes the player has, in the order they are drawn. */
    private static final List<ModeView> VIEWS = new ArrayList<>();

    private VisionView() {}

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        LocalPlayer player = game.player;
        if (player == null || game.level == null) {
            clear();
            return;
        }
        List<VisionMode> seen = VisionModes.registered().stream()
                .filter(mode -> VisionModes.sees(player, mode))
                .toList();
        VIEWS.removeIf(view -> {
            boolean gone = view.level != game.level || !seen.contains(view.mode);
            if (gone) {
                view.close();
            }
            return gone;
        });
        for (int i = 0; i < seen.size(); i++) {
            if (i == VIEWS.size() || VIEWS.get(i).mode != seen.get(i)) {
                VIEWS.add(i, new ModeView(seen.get(i), game.level));
            }
        }
        for (ModeView view : VIEWS) {
            view.tick(player.getEyePosition(), new TickBudget(Integer.MAX_VALUE, TICK_NANOS / VIEWS.size(), null));
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_LEVEL || VIEWS.isEmpty()) {
            return;
        }
        Minecraft game = Minecraft.getInstance();
        ShaderInstance shader = VisionShader.get();
        if (shader == null || game.player == null) {
            return;
        }
        game.getProfiler().push("ss13_vision");
        Vec3 camera = event.getCamera().getPosition();
        Vec3 eyes = game.player.getEyePosition(event.getPartialTick().getGameTimeDeltaPartialTick(false));
        for (ModeView view : VIEWS) {
            draw(event, game.getWindow(), shader, view, camera, eyes.subtract(camera));
        }
        game.getProfiler().pop();
    }

    private static void draw(
            RenderLevelStageEvent event, Window window, ShaderInstance shader, ModeView view, Vec3 camera, Vec3 eyes) {
        VisionMode mode = view.mode;
        boolean outline = mode.style() == VisionStyle.OUTLINE;
        if (outline) {
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
        } else {
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.depthMask(true);
            RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        }
        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(
                GlStateManager.SourceFactor.SRC_ALPHA,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE,
                GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA);
        RenderSystem.enableCull();
        ResourceLocation texture = outline ? WHITE : TextureAtlas.LOCATION_BLOCKS;
        Minecraft.getInstance().getTextureManager().getTexture(texture).setFilter(false, false);
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShaderColor(
                (mode.color() >> 16 & 0xFF) / 255.0F,
                (mode.color() >> 8 & 0xFF) / 255.0F,
                (mode.color() & 0xFF) / 255.0F,
                outline ? 1.0F : MODEL_ALPHA);

        shader.setDefaultUniforms(
                VertexFormat.Mode.QUADS, event.getModelViewMatrix(), event.getProjectionMatrix(), window);
        shader.safeGetUniform("Eye").set((float) eyes.x, (float) eyes.y, (float) eyes.z);
        if (outline) {
            // A pixel is 2 / (m11 * height) wide at a distance of one block.
            float pixel = 2 / (event.getProjectionMatrix().m11() * window.getHeight());
            shader.safeGetUniform("Line").set(HALF_LINE, HALF_LINE_PIXELS * pixel);
        } else {
            shader.safeGetUniform("Line").set(0.0F, 0.0F);
        }
        // Lines fade from fairly close by, which tells near from far. A model fades only as it runs out.
        shader.safeGetUniform("FadeStart").set(mode.range() * (outline ? 0.35F : 0.75F));
        shader.safeGetUniform("FadeEnd").set((float) mode.range());
        shader.apply();
        if (!outline) {
            // The depth first, so that only the nearest part shows through the see-through colours.
            RenderSystem.colorMask(false, false, false, false);
            drawSections(event, shader, view, camera);
            RenderSystem.colorMask(true, true, true, true);
        }
        drawSections(event, shader, view, camera);
        VertexBuffer.unbind();
        shader.clear();

        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
    }

    private static void drawSections(RenderLevelStageEvent event, ShaderInstance shader, ModeView view, Vec3 camera) {
        for (SectionView section : view.sections()) {
            VertexBuffer buffer = section.buffer();
            if (buffer == null || !event.getFrustum().isVisible(section.box)) {
                continue;
            }
            if (shader.CHUNK_OFFSET != null) {
                shader.CHUNK_OFFSET.set(
                        (float) (section.origin.getX() - camera.x), (float) (section.origin.getY() - camera.y), (float)
                                (section.origin.getZ() - camera.z));
                shader.CHUNK_OFFSET.upload();
            }
            buffer.bind();
            buffer.draw();
        }
    }

    /** Frees every mesh. What the player still sees is meshed again from the next tick on. */
    private static void clear() {
        VIEWS.forEach(ModeView::close);
        VIEWS.clear();
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            clear();
        }
    }

    /** New resources move every texture and may change every model. */
    @SubscribeEvent
    public static void reload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener((ResourceManagerReloadListener) resources -> clear());
    }
}

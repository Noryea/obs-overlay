package me.zziger.obsoverlay.neoforge;

import com.google.common.reflect.TypeToken;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import me.zziger.obsoverlay.OBSOverlay;
import me.zziger.obsoverlay.OBSOverlayConfig;
import me.zziger.obsoverlay.OverlayEnvironment;
import me.zziger.obsoverlay.WorldTargets;
import net.minecraft.client.renderer.entity.ItemFrameRenderer;
import net.minecraft.client.renderer.entity.state.ItemFrameRenderState;
import net.minecraft.util.context.ContextKey;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModLoadingContext;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.blaze3d.validation.ValidationGpuDevice;
import net.neoforged.neoforge.client.blaze3d.validation.ValidationGpuTexture;
import net.neoforged.neoforge.client.blaze3d.validation.ValidationGpuTextureView;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

@Mod(OBSOverlay.MOD_ID)
public final class OBSOverlayNeoForge {
    private static final ContextKey<Boolean> FRAMED_MAP = new ContextKey<>(OBSOverlay.id("framed_map"));

    private static void registerRenderState(RegisterRenderStateModifiersEvent event) {
        // NeoForge resets extension data after vanilla extraction, just before running these modifiers.
        event.registerEntityModifier(new TypeToken<ItemFrameRenderer<ItemFrame>>() {},
                (ItemFrame frame, ItemFrameRenderState state) ->
                        state.setRenderData(FRAMED_MAP, frame.getFramedMapId(frame.getItem()) != null));
    }

    public static boolean isFramedMap(ItemFrameRenderState state) {
        return state.mapId != null || Boolean.TRUE.equals(state.getRenderData(FRAMED_MAP));
    }

    private static void registerModsPage() {
        ModLoadingContext.get().registerExtensionPoint(IConfigScreenFactory.class, () -> (client, parent) -> {
            return OBSOverlayConfig.getScreenSupplier(parent).get();
        });
    }

    public OBSOverlayNeoForge(IEventBus modBus) {
        // Provide the game directory before running common setup.
        OverlayEnvironment.setGameFolder(FMLLoader.getCurrent().getGameDir());

        // Run our common setup.
        OBSOverlay.init();

        if (FMLEnvironment.getDist().isClient()) {
            modBus.addListener(OBSOverlayNeoForge::registerRenderState);
            WorldTargets.setBackend(new WorldTargets.Backend() {
                @Override
                public GpuDevice device(GpuDevice value) {
                    return value instanceof ValidationGpuDevice wrapped ? wrapped.getRealDevice() : value;
                }

                @Override
                public GpuTexture texture(GpuTexture value) {
                    return value instanceof ValidationGpuTexture wrapped ? wrapped.getRealTexture() : value;
                }

                @Override
                public GpuTextureView view(GpuTextureView value) {
                    return value instanceof ValidationGpuTextureView wrapped ? wrapped.getRealTextureView() : value;
                }
            });
            registerModsPage();
        }
    }
}

package tn.nightbeam.sproutandsoil.neoforge;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import tn.nightbeam.sproutandsoil.client.CookingPotScreen;
import tn.nightbeam.sproutandsoil.client.CuttingBoardRenderer;
import tn.nightbeam.sproutandsoil.client.SyncedRecipes;
import tn.nightbeam.sproutandsoil.registry.ModBlockEntities;
import tn.nightbeam.sproutandsoil.registry.ModMenus;
import tn.nightbeam.sproutandsoil.registry.ModRecipes;

/** Client-only wiring. Render layers are picked from the block textures (and models' {@code render_type}). */
public final class SproutAndSoilNeoForgeClient {
    private SproutAndSoilNeoForgeClient() {
    }

    static void init(IEventBus modBus) {
        modBus.addListener(SproutAndSoilNeoForgeClient::onRegisterScreens);
        modBus.addListener(SproutAndSoilNeoForgeClient::onRegisterRenderers);
        NeoForge.EVENT_BUS.addListener(SproutAndSoilNeoForgeClient::onRecipesReceived);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> SyncedRecipes.clear());
    }

    /** Runs before JEI's own listener, which starts JEI and has the lowest priority. */
    private static void onRecipesReceived(RecipesReceivedEvent event) {
        SyncedRecipes.set(event.getRecipeMap().byType(ModRecipes.COOKING_TYPE.get()),
                event.getRecipeMap().byType(ModRecipes.CUTTING_TYPE.get()));
    }

    private static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenus.COOKING_POT.get(), CookingPotScreen::new);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.CUTTING_BOARD.get(), CuttingBoardRenderer::new);
    }
}

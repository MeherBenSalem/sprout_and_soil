package tn.nightbeam.sproutandsoil.fabric;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.recipe.v1.sync.ClientRecipeSynchronizedEvent;
import net.fabricmc.fabric.api.client.rendering.v1.BlockEntityRendererRegistry;
import net.minecraft.client.gui.screens.MenuScreens;
import tn.nightbeam.sproutandsoil.client.CookingPotScreen;
import tn.nightbeam.sproutandsoil.client.CuttingBoardRenderer;
import tn.nightbeam.sproutandsoil.client.SyncedRecipes;
import tn.nightbeam.sproutandsoil.registry.ModBlockEntities;
import tn.nightbeam.sproutandsoil.registry.ModMenus;
import tn.nightbeam.sproutandsoil.registry.ModRecipes;

/** Render layers (cutout leaves, crops and gardens) are picked from the block textures on Minecraft 26.x. */
public class SproutAndSoilFabricClient implements ClientModInitializer {

    @Override
    public void onInitializeClient() {
        MenuScreens.register(ModMenus.COOKING_POT.get(), CookingPotScreen::new);
        BlockEntityRendererRegistry.register(ModBlockEntities.CUTTING_BOARD.get(), CuttingBoardRenderer::new);
        ClientRecipeSynchronizedEvent.EVENT.register((client, recipes) -> SyncedRecipes.set(
                recipes.getAllOfType(ModRecipes.COOKING_TYPE.get()), recipes.getAllOfType(ModRecipes.CUTTING_TYPE.get())));
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> SyncedRecipes.clear());
    }
}

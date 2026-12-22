package tn.nightbeam.sproutandsoil.neoforge;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import tn.nightbeam.sproutandsoil.SproutAndSoil;
import tn.nightbeam.sproutandsoil.farming.CropHarvesting;
import tn.nightbeam.sproutandsoil.neoforge.gametest.SproutAndSoilNeoForgeGameTests;
import tn.nightbeam.sproutandsoil.neoforge.platform.NeoForgeRegistrar;
import tn.nightbeam.sproutandsoil.registry.ModRecipes;

/**
 * Worldgen (biome modifiers) and the grass seed drop (a loot modifier) are data-driven on NeoForge and live in the
 * generated resources; compost chances are item components (see ModItems); everything else is wired here. Villager and
 * wandering trader trades are not offered on Minecraft 26.x.
 */
@Mod(SproutAndSoil.MOD_ID)
public class SproutAndSoilNeoForge {

    public SproutAndSoilNeoForge(IEventBus modBus) {
        SproutAndSoil.init();
        NeoForgeRegistrar.registerAll(modBus);
        SproutAndSoilNeoForgeGameTests.register(modBus);
        if (FMLEnvironment.getDist().isClient()) {
            SproutAndSoilNeoForgeClient.init(modBus);
        }
        NeoForge.EVENT_BUS.addListener(SproutAndSoilNeoForge::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener(SproutAndSoilNeoForge::onDatapackSync);
    }

    private static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        InteractionResult result = CropHarvesting.onUseBlock(event.getEntity(), event.getLevel(), event.getHand(), event.getHitVec());
        if (result != InteractionResult.PASS) {
            event.setCanceled(true);
            event.setCancellationResult(result);
        }
    }

    /**
     * Sends recipes to clients for JEI. JEI stops showing its built-in vanilla recipes as soon as a server sends it any
     * recipe, so the vanilla types go along; otherwise crafting would vanish from JEI on servers that have Sprout & Soil
     * but not JEI. With JEI on the server these are the types it sends anyway.
     */
    private static void onDatapackSync(OnDatapackSyncEvent event) {
        event.sendRecipes(ModRecipes.COOKING_TYPE.get(), ModRecipes.CUTTING_TYPE.get(),
                RecipeType.CRAFTING, RecipeType.STONECUTTING, RecipeType.SMELTING, RecipeType.SMOKING, RecipeType.BLASTING,
                RecipeType.CAMPFIRE_COOKING, RecipeType.SMITHING,
                RecipeType.BREWING);
    }
}

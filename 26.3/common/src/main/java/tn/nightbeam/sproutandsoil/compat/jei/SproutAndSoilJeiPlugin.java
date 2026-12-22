package tn.nightbeam.sproutandsoil.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.Identifier;
import tn.nightbeam.sproutandsoil.SproutAndSoil;
import tn.nightbeam.sproutandsoil.client.CookingPotScreen;
import tn.nightbeam.sproutandsoil.client.SyncedRecipes;
import tn.nightbeam.sproutandsoil.recipe.CookingPotRecipe;
import tn.nightbeam.sproutandsoil.recipe.CuttingBoardRecipe;
import tn.nightbeam.sproutandsoil.registry.ModItems;

@JeiPlugin
public class SproutAndSoilJeiPlugin implements IModPlugin {
    public static final IRecipeHolderType<CookingPotRecipe> COOKING =
            IRecipeHolderType.create(SproutAndSoil.id("cooking"));
    public static final IRecipeHolderType<CuttingBoardRecipe> CUTTING =
            IRecipeHolderType.create(SproutAndSoil.id("cutting"));

    @Override
    public Identifier getPluginUid() {
        return SproutAndSoil.id("jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new CookingPotCategory(gui), new CuttingBoardCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(COOKING, SyncedRecipes.cooking());
        registration.addRecipes(CUTTING, SyncedRecipes.cutting());
        SproutAndSoil.LOGGER.info("Showing {} cooking pot and {} cutting board recipes in JEI",
                SyncedRecipes.cooking().size(), SyncedRecipes.cutting().size());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addCraftingStation(COOKING, ModItems.COOKING_POT.get());
        registration.addCraftingStation(CUTTING, ModItems.CUTTING_BOARD.get());
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(CookingPotScreen.class, CookingPotScreen.ARROW_X, CookingPotScreen.ARROW_Y, 24, 17, COOKING);
    }
}

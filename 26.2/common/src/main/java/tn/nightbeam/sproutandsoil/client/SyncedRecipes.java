package tn.nightbeam.sproutandsoil.client;

import net.minecraft.world.item.crafting.RecipeHolder;
import tn.nightbeam.sproutandsoil.recipe.CookingPotRecipe;
import tn.nightbeam.sproutandsoil.recipe.CuttingBoardRecipe;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * The cooking pot and cutting board recipes of the world the player is in. Minecraft no longer sends recipes to the
 * client by itself, so each loader asks for them (Fabric: {@code RecipeSynchronization}, NeoForge:
 * {@code OnDatapackSyncEvent}) and hands them over here for recipe viewers. Client thread only.
 */
public final class SyncedRecipes {
    private static List<RecipeHolder<CookingPotRecipe>> cooking = List.of();
    private static List<RecipeHolder<CuttingBoardRecipe>> cutting = List.of();

    private SyncedRecipes() {
    }

    public static void set(Collection<RecipeHolder<CookingPotRecipe>> cookingRecipes, Collection<RecipeHolder<CuttingBoardRecipe>> cuttingRecipes) {
        cooking = cookingRecipes.stream().sorted(Comparator.comparing(holder -> holder.id().identifier())).toList();
        cutting = cuttingRecipes.stream().sorted(Comparator.comparing(holder -> holder.id().identifier())).toList();
    }

    public static void clear() {
        cooking = List.of();
        cutting = List.of();
    }

    public static List<RecipeHolder<CookingPotRecipe>> cooking() {
        return cooking;
    }

    public static List<RecipeHolder<CuttingBoardRecipe>> cutting() {
        return cutting;
    }
}

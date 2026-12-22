package tn.nightbeam.sproutandsoil.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import tn.nightbeam.sproutandsoil.client.CookingPotScreen;
import tn.nightbeam.sproutandsoil.recipe.CookingPotRecipe;
import tn.nightbeam.sproutandsoil.registry.ModItems;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CookingPotCategory implements IRecipeCategory<RecipeHolder<CookingPotRecipe>> {
    private static final int WIDTH = 120;
    private static final int HEIGHT = 60;

    private final IDrawable icon;
    private final IDrawable flame;
    private final IGuiHelper gui;
    /** One filling arrow per cooking time, shared by every recipe that takes that long. */
    private final Map<Integer, IDrawable> arrows = new HashMap<>();

    public CookingPotCategory(IGuiHelper gui) {
        this.gui = gui;
        this.icon = gui.createDrawableItemLike(ModItems.COOKING_POT.get());
        this.flame = gui.createDrawable(CookingPotScreen.TEXTURE, 176, 0, 14, 14);
    }

    @Override
    public IRecipeType<RecipeHolder<CookingPotRecipe>> getRecipeType() {
        return SproutAndSoilJeiPlugin.COOKING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.sprout_and_soil.cooking_pot");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CookingPotRecipe> holder, IFocusGroup focuses) {
        CookingPotRecipe recipe = holder.value();
        List<Ingredient> ingredients = recipe.ingredients();
        for (int i = 0; i < CookingPotRecipe.MAX_INGREDIENTS; i++) {
            var slot = builder.addInputSlot(1 + (i % 3) * 18, 1 + (i / 3) * 18).setStandardSlotBackground();
            if (i < ingredients.size()) {
                slot.add(ingredients.get(i));
            }
        }
        var container = builder.addInputSlot(64, 38).setStandardSlotBackground();
        recipe.container().ifPresent(container::add);
        builder.addOutputSlot(98, 10).setOutputSlotBackground().add(recipe.result().create());
    }

    @Override
    public void draw(RecipeHolder<CookingPotRecipe> holder, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        CookingPotRecipe recipe = holder.value();
        flame.draw(graphics, 21, 41);
        arrows.computeIfAbsent(Math.max(1, recipe.cookingTime()), gui::createAnimatedRecipeArrow).draw(graphics, 62, 10);
        Component time = Component.translatable("gui.sprout_and_soil.jei.cooking_time", recipe.cookingTime() / 20);
        graphics.text(Minecraft.getInstance().font, time, WIDTH - Minecraft.getInstance().font.width(time),
                HEIGHT - 9, 0xFF808080, false);
    }
}

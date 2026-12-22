package tn.nightbeam.sproutandsoil.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;
import tn.nightbeam.sproutandsoil.recipe.CuttingBoardRecipe;
import tn.nightbeam.sproutandsoil.registry.ModItems;

import java.util.List;

public class CuttingBoardCategory implements IRecipeCategory<RecipeHolder<CuttingBoardRecipe>> {
    private static final int WIDTH = 104;
    private static final int HEIGHT = 40;

    private final IDrawable icon;
    private final IDrawable board;
    private final IDrawable arrow;

    public CuttingBoardCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableItemLike(ModItems.CUTTING_BOARD.get());
        this.board = gui.createDrawableItemLike(ModItems.CUTTING_BOARD.get());
        this.arrow = gui.getRecipeArrow();
    }

    @Override
    public IRecipeType<RecipeHolder<CuttingBoardRecipe>> getRecipeType() {
        return SproutAndSoilJeiPlugin.CUTTING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.sprout_and_soil.cutting_board");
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
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<CuttingBoardRecipe> holder, IFocusGroup focuses) {
        CuttingBoardRecipe recipe = holder.value();
        builder.addInputSlot(1, 1).setStandardSlotBackground().add(recipe.tool());
        builder.addInputSlot(21, 1).setStandardSlotBackground().add(recipe.input());
        List<CuttingBoardRecipe.ChanceResult> results = recipe.results();
        for (int i = 0; i < results.size(); i++) {
            CuttingBoardRecipe.ChanceResult result = results.get(i);
            builder.addOutputSlot(68 + (i % 2) * 18, 1 + (i / 2) * 18)
                    .setOutputSlotBackground()
                    .add(result.item().create())
                    .addRichTooltipCallback((view, tooltip) -> {
                        if (result.chance() < 1.0F) {
                            tooltip.add(Component.translatable("gui.sprout_and_soil.jei.chance",
                                    Math.round(result.chance() * 100)).withStyle(ChatFormatting.GOLD));
                        }
                    });
        }
    }

    @Override
    public void draw(RecipeHolder<CuttingBoardRecipe> holder, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        board.draw(graphics, 21, 21);
        arrow.draw(graphics, 42, 1);
    }
}

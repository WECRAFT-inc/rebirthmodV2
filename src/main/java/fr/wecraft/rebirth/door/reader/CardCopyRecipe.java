package fr.wecraft.rebirth.door.reader;

import fr.wecraft.rebirth.RebirthMod;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Copie de carte d'accès : une carte liée + une carte vierge (établi ou artisanat de l'inventaire) → 2 cartes liées. */
public class CardCopyRecipe extends CustomRecipe {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, RebirthMod.MODID);
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CardCopyRecipe>> SERIALIZER =
            SERIALIZERS.register("access_card_copy", () -> new SimpleCraftingRecipeSerializer<>(CardCopyRecipe::new));

    public CardCopyRecipe(CraftingBookCategory cat) { super(cat); }

    static boolean linked(ItemStack st) {
        return st.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().contains("cardId");
    }

    /** La carte liée à copier, ou vide si la grille ne contient pas exactement une liée et une vierge. */
    private static ItemStack source(CraftingInput in) {
        ItemStack src = ItemStack.EMPTY;
        int blank = 0;
        for (int i = 0; i < in.size(); i++) {
            ItemStack st = in.getItem(i);
            if (st.isEmpty()) continue;
            if (!(st.getItem() instanceof AccessCardItem)) return ItemStack.EMPTY;
            if (linked(st)) { if (!src.isEmpty()) return ItemStack.EMPTY; src = st; }
            else blank++;
        }
        return blank == 1 ? src : ItemStack.EMPTY;
    }

    @Override public boolean matches(CraftingInput in, Level level) { return !source(in).isEmpty(); }

    @Override
    public ItemStack assemble(CraftingInput in, HolderLookup.Provider reg) {
        ItemStack src = source(in);
        return src.isEmpty() ? ItemStack.EMPTY : src.copyWithCount(2);
    }

    @Override public boolean canCraftInDimensions(int w, int h) { return w * h >= 2; }
    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}

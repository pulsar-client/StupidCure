package com.stupidcure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.BiFunction;

public class ModRegistry {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(StupidCure.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(StupidCure.MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, StupidCure.MODID);
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, StupidCure.MODID);

    public static final DeferredBlock<MistifierBlock> MISTIFIER = BLOCKS.registerBlock("mistifier",
            MistifierBlock::new, BlockBehaviour.Properties.of().strength(5.0F, 1200.0F).sound(SoundType.METAL));

    public static final DeferredItem<Item> SLUDGE = lore("fresh_zombie_sludge");
    public static final DeferredItem<Item> SPORES = lore("ancient_spores");
    public static final DeferredItem<Item> ASH = lore("cursed_ash");
    public static final DeferredItem<Item> HERB = lore("suspiciously_fresh_herb");
    public static final DeferredItem<Item> FRAGMENT = lore("nether_star_fragment");
    public static final DeferredItem<Item> GOOP = lore("zombie_goop");
    public static final DeferredItem<Item> JUICE = lore("brain_juice");
    public static final DeferredItem<Item> ENERGY = lore("microwave_energy");
    public static final DeferredItem<Item> SOUP = lore("grandmas_soup");
    public static final DeferredItem<Item> CURE = ITEMS.registerItem("ultimate_cure",
            UltimateCureItem::new, new Item.Properties().stacksTo(1).fireResistant());
    public static final DeferredItem<BlockItem> MISTIFIER_ITEM = ITEMS.registerSimpleBlockItem(MISTIFIER);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.stupidcure"))
                    .icon(() -> new ItemStack(CURE.get()))
                    .displayItems((params, out) -> ITEMS.getEntries().forEach(e -> out.accept(e.get())))
                    .build());

    // Vanilla 1.21.1 cooking recipes ignore "count", so these read the full result stack.
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SmeltingRecipe>> FRAGMENT_SMELTING =
            SERIALIZERS.register("fragment_smelting", () -> cooking(
                    (in, out) -> new SmeltingRecipe("", CookingBookCategory.MISC, in, out, 1.0F, 200),
                    RecipeSerializer.SMELTING_RECIPE.streamCodec()));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<BlastingRecipe>> FRAGMENT_BLASTING =
            SERIALIZERS.register("fragment_blasting", () -> cooking(
                    (in, out) -> new BlastingRecipe("", CookingBookCategory.MISC, in, out, 1.0F, 100),
                    RecipeSerializer.BLASTING_RECIPE.streamCodec()));

    private static DeferredItem<Item> lore(String name) {
        return ITEMS.registerItem(name, LoreItem::new, new Item.Properties());
    }

    private static <T extends AbstractCookingRecipe> RecipeSerializer<T> cooking(
            BiFunction<Ingredient, ItemStack, T> factory,
            StreamCodec<RegistryFriendlyByteBuf, T> streamCodec) {
        MapCodec<T> codec = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter((T r) -> r.getIngredients().get(0)),
                ItemStack.CODEC.fieldOf("result").forGetter((T r) -> r.getResultItem(null))
        ).apply(i, factory));
        return new RecipeSerializer<T>() {
            @Override
            public MapCodec<T> codec() {
                return codec;
            }

            @Override
            public StreamCodec<RegistryFriendlyByteBuf, T> streamCodec() {
                return streamCodec;
            }
        };
    }
}

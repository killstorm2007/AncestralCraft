package com.ancestralcraft.datagen;

import com.ancestralcraft.AncestralCraft;
import com.ancestralcraft.item.ModBlocks;
import com.ancestralcraft.item.ModItems;
import net.fabricmc.fabric.api.datagen.v1.FabricPackOutput;
import net.fabricmc.fabric.api.datagen.v1.provider.FabricRecipeProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;

import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends FabricRecipeProvider {

    public ModRecipeProvider(
            FabricPackOutput output,
            CompletableFuture<HolderLookup.Provider> registriesFuture
    ) {
        super(output, registriesFuture);
    }

    @Override
    protected RecipeProvider createRecipeProvider(
            HolderLookup.Provider registries,
            BootstrapContext<Recipe<?>> recipes,
            BootstrapContext<Advancement> advancements
    ) {
        return new RecipeProvider(recipes, advancements) {

            @Override
            public void buildRecipes() {

                // PLANTILLA DE MEJORA DEL LIMBO
                shaped(
                        RecipeCategory.MISC,
                        ModItems.PLANTILLA_MEJORA_LIMBO
                )
                        .pattern("CRC")
                        .pattern("BPN")
                        .pattern("CYC")
                        .define('C', ModItems.CENIZA_LIMBO)
                        .define('R', ModItems.ESENCIA_ROJA)
                        .define('B', ModItems.ESENCIA_BLANCA)
                        .define('N', ModItems.ESENCIA_NEGRA)
                        .define('Y', ModItems.ESENCIA_AMARILLA)
                        .define('P', Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)
                        .unlockedBy(
                                "has_ceniza_limbo",
                                has(ModItems.CENIZA_LIMBO)
                        )
                        .unlockedBy(
                                "has_esencia_roja",
                                has(ModItems.ESENCIA_ROJA)
                        )
                        .unlockedBy(
                                "has_esencia_amarilla",
                                has(ModItems.ESENCIA_AMARILLA)
                        )
                        .unlockedBy(
                                "has_esencia_blanca",
                                has(ModItems.ESENCIA_BLANCA)
                        )
                        .unlockedBy(
                                "has_esencia_negra",
                                has(ModItems.ESENCIA_NEGRA)
                        )
                        .unlockedBy(
                                "has_netherite_upgrade_smithing_template",
                                has(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)
                        )
                        .save(output);


                // BLOQUE ANCESTRAL
                shaped(
                        RecipeCategory.BUILDING_BLOCKS,
                        ModBlocks.BLOQUE_ANCESTRAL
                )
                        .pattern("LLL")
                        .pattern("LLL")
                        .pattern("LLL")
                        .define('L', ModItems.LINGOTE_ANCESTRAL)
                        .unlockedBy(
                                "has_lingote_ancestral",
                                has(ModItems.LINGOTE_ANCESTRAL)
                        )
                        .save(output);

                // BOLSA ANCESTRAL
                shaped(
                        RecipeCategory.TOOLS,
                        ModItems.BOLSA
                )
                        .pattern("NDN")
                        .pattern("DBD")
                        .pattern("NDN")
                        .define('B', Items.BUNDLE)
                        .define('N', Items.NETHERITE_SCRAP)
                        .define('D', Items.DIAMOND)
                        .unlockedBy("has_bundle", has(Items.BUNDLE))
                        .unlockedBy("has_diamond", has(Items.DIAMOND))
                        .unlockedBy(
                                "has_netherite_scrap",
                                has(Items.NETHERITE_SCRAP)
                        )
                        .save(output);

                // LINGOTE ANCESTRAL
                shaped(
                        RecipeCategory.MISC,
                        ModItems.LINGOTE_ANCESTRAL
                )
                        .pattern("PDP")
                        .pattern("DND")
                        .pattern("PDP")
                        .define('P', ModItems.PIEDRA_ANCESTRAL)
                        .define('D', Items.DIAMOND)
                        .define('N', Items.NETHERITE_INGOT)
                        .unlockedBy("has_diamond", has(Items.DIAMOND))
                        .unlockedBy(
                                "has_netherite_ingot",
                                has(Items.NETHERITE_INGOT)
                        )
                        .unlockedBy(
                                "has_piedra_ancestral",
                                has(ModItems.PIEDRA_ANCESTRAL)
                        )
                        .save(output);

                shaped(
                        RecipeCategory.MISC,
                        ModItems.CENIZA_ALMA
                )
                        .pattern("ACR")
                        .pattern("CEC")
                        .pattern("BCN")
                        .define('R', ModItems.ESENCIA_ROJA)
                        .define('B', ModItems.ESENCIA_BLANCA)
                        .define('A', ModItems.ESENCIA_AMARILLA)
                        .define('N', ModItems.ESENCIA_NEGRA)
                        .define('C', ModItems.CENIZA_LIMBO)
                        .define('E', ModItems.ESENCIA_ALMA)
                        .unlockedBy("has_ceniza", has(ModItems.CENIZA_LIMBO))
                        .unlockedBy(
                                "has_esencia_negra",
                                has(ModItems.ESENCIA_NEGRA)
                        )
                        .unlockedBy(
                                "has_esencia_blanca",
                                has(ModItems.ESENCIA_BLANCA)
                        )
                        .unlockedBy(
                                "has_esencia_amarilla",
                                has(ModItems.ESENCIA_AMARILLA)
                        )
                        .unlockedBy(
                                "has_esencia_roja ",
                                has(ModItems.ESENCIA_ROJA)
                        )
                        .unlockedBy(
                                "has_esencia_alma",
                                has(ModItems.ESENCIA_ALMA)
                        )
                        .save(output);

                shaped(
                        RecipeCategory.COMBAT,
                        ModItems.TOTEM_ALMA
                )
                        .pattern("RTA")
                        .pattern(" C ")
                        .pattern("NTB")
                        .define('R', ModItems.ESENCIA_ROJA)
                        .define('B', ModItems.ESENCIA_BLANCA)
                        .define('A', ModItems.ESENCIA_AMARILLA)
                        .define('N', ModItems.ESENCIA_NEGRA)
                        .define('T', Items.TOTEM_OF_UNDYING)
                        .define('C', ModItems.CENIZA_LIMBO)
                        .unlockedBy("has_diamond", has(Items.DIAMOND))
                        .unlockedBy(
                                "has_esencia_negra",
                                has(ModItems.ESENCIA_NEGRA)
                        )
                        .unlockedBy(
                                "has_esencia_blanca",
                                has(ModItems.ESENCIA_BLANCA)
                        )
                        .unlockedBy(
                                "has_esencia_amarilla",
                                has(ModItems.ESENCIA_AMARILLA)
                        )
                        .unlockedBy(
                                "has_esencia_roja ",
                                has(ModItems.ESENCIA_ROJA)
                        )
                        .unlockedBy(
                                "has_totem",
                                has(Items.TOTEM_OF_UNDYING)
                        )
                        .save(output);

                // ARMADURA ANCESTRAL Y PICO ANCESTRAL
                // Recetas de herrería (smithing_transform)

                shaped(
                        RecipeCategory.COMBAT,
                        ModItems.CORAZON_AMARILLO
                )
                        .pattern("GGG")
                        .pattern("GCG")
                        .pattern("GGG")
                        .define('G', Items.GOLD_BLOCK)
                        .define('C', ModItems.CORAZON_DEL_LIMBO)
                        .unlockedBy("has_gold_block", has(Items.GOLD_BLOCK))
                        .unlockedBy(
                                "has_corazon_limbo",
                                has(ModItems.CORAZON_DEL_LIMBO)
                        )
                        .save(output);

                shaped(
                        RecipeCategory.MISC,
                        ModItems.SELLO_NEGRO
                )
                        .pattern("ECE")
                        .pattern("CAC")
                        .pattern("ECE")
                        .define('E', ModItems.ESENCIA_NEGRA)
                        .define('C', ModItems.CENIZA_LIMBO)
                        .define('A', ModItems.CENIZA_ALMA)
                        .unlockedBy("has_esencia_negra", has(ModItems.ESENCIA_NEGRA))
                        .save(output);

                shaped(
                        RecipeCategory.MISC,
                        ModItems.SELLO_BLANCO
                )
                        .pattern("ECE")
                        .pattern("CAC")
                        .pattern("ECE")
                        .define('E', ModItems.ESENCIA_BLANCA)
                        .define('C', ModItems.CENIZA_LIMBO)
                        .define('A', ModItems.CENIZA_ALMA)
                        .unlockedBy("has_esencia_blanca", has(ModItems.ESENCIA_BLANCA))
                        .save(output);

                shaped(
                        RecipeCategory.MISC,
                        ModItems.SELLO_ROJO
                )
                        .pattern("ECE")
                        .pattern("CAC")
                        .pattern("ECE")
                        .define('E', ModItems.ESENCIA_ROJA)
                        .define('C', ModItems.CENIZA_LIMBO)
                        .define('A', ModItems.CENIZA_ALMA)
                        .unlockedBy("has_esencia_roja", has(ModItems.ESENCIA_ROJA))
                        .save(output);

                shaped(
                        RecipeCategory.MISC,
                        ModItems.SELLO_AMARILLO
                )
                        .pattern("ECE")
                        .pattern("CAC")
                        .pattern("ECE")
                        .define('E', ModItems.ESENCIA_AMARILLA)
                        .define('C', ModItems.CENIZA_LIMBO)
                        .define('A', ModItems.CENIZA_ALMA)
                        .unlockedBy("has_esencia_amarilla", has(ModItems.ESENCIA_AMARILLA))
                        .save(output);

                // Casco ancestral
                smithing(
                        RecipeCategory.COMBAT,
                        ModItems.CASCO_ANCESTRAL,
                        Items.NETHERITE_HELMET,
                        "casco_ancestral"
                );

                // Pechera ancestral
                smithing(
                        RecipeCategory.COMBAT,
                        ModItems.PECHERA_ANCESTRAL,
                        Items.NETHERITE_CHESTPLATE,
                        "pechera_ancestral"
                );

                // Pantalones ancestrales
                smithing(
                        RecipeCategory.COMBAT,
                        ModItems.PANTALONES_ANCESTRALES,
                        Items.NETHERITE_LEGGINGS,
                        "pantalones_ancestrales"
                );

                // Botas ancestrales
                smithing(
                        RecipeCategory.COMBAT,
                        ModItems.BOTAS_ANCESTRALES,
                        Items.NETHERITE_BOOTS,
                        "botas_ancestrales"
                );

                // Pico ancestral
                smithing(
                        RecipeCategory.TOOLS,
                        ModItems.PICO_ANCESTRAL,
                        Items.NETHERITE_PICKAXE,
                        "pico_ancestral"
                );

                smithing(RecipeCategory.COMBAT, ModItems.ESPADA_ANCESTRAL, Items.NETHERITE_SWORD, "espada_ancestral");
                smithingLimbo(RecipeCategory.COMBAT, ModItems.ESPADA_LIMBO, ModItems.ESPADA_ANCESTRAL, "espada_limbo");

                smithingLimbo(
                        RecipeCategory.COMBAT,
                        ModItems.CASCO_LIMBO,
                        ModItems.CASCO_ANCESTRAL,
                        "casco_limbo"
                );

                smithingLimbo(
                        RecipeCategory.COMBAT,
                        ModItems.PECHERA_LIMBO,
                        ModItems.PECHERA_ANCESTRAL,
                        "pechera_limbo"
                );

                smithingLimbo(
                        RecipeCategory.COMBAT,
                        ModItems.PANTALONES_LIMBO,
                        ModItems.PANTALONES_ANCESTRALES,
                        "pantalones_limbo"
                );

                smithingLimbo(
                        RecipeCategory.COMBAT,
                        ModItems.BOTAS_LIMBO,
                        ModItems.BOTAS_ANCESTRALES,
                        "botas_limbo"
                );
            }

            private void smithing(
                    RecipeCategory category,
                    net.minecraft.world.item.Item result,
                    net.minecraft.world.item.Item base,
                    String recipeName
            ) {
                SmithingTransformRecipeBuilder.smithing(
                                net.minecraft.world.item.crafting.Ingredient.of(
                                        Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE
                                ),
                                net.minecraft.world.item.crafting.Ingredient.of(base),
                                net.minecraft.world.item.crafting.Ingredient.of(
                                        ModItems.LINGOTE_ANCESTRAL
                                ),
                                category,
                                result
                        )
                        .unlocks(
                                "has_plantilla",
                                has(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE)
                        )
                        .save(output, String.valueOf(Identifier.fromNamespaceAndPath(
                                AncestralCraft.MOD_ID,
                                recipeName
                        )));
            }

            private void smithingLimbo(
                    RecipeCategory category,
                    net.minecraft.world.item.Item result,
                    net.minecraft.world.item.Item base,
                    String recipeName
            ) {
                SmithingTransformRecipeBuilder.smithing(
                                net.minecraft.world.item.crafting.Ingredient.of(
                                        ModItems.PLANTILLA_MEJORA_LIMBO
                                ),
                                net.minecraft.world.item.crafting.Ingredient.of(base),
                                net.minecraft.world.item.crafting.Ingredient.of(
                                        ModItems.ESCAMA_HIDRA
                                ),
                                category,
                                result
                        )
                        .unlocks(
                                "has_plantilla_mejora_limbo",
                                has(ModItems.PLANTILLA_MEJORA_LIMBO)
                        )
                        .save(output, String.valueOf(Identifier.fromNamespaceAndPath(
                                AncestralCraft.MOD_ID,
                                recipeName
                        )));
            }
        };
    }

    @Override
    public String getName() {
        return "AncestralCraft Recipe Provider";
    }
}
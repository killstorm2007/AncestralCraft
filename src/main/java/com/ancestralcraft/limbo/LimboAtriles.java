package com.ancestralcraft.limbo;

import com.ancestralcraft.AncestralCraft;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LecternBlock;
import net.minecraft.world.level.block.entity.LecternBlockEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Atriles con las pistas de la fortaleza. Si alguien se lleva el libro, el atril lo repone la próxima
 * vez que se use: así nadie deja sin pista a los demás.
 */
public final class LimboAtriles {

    private static final ResourceKey<Level> LIMBO = ResourceKey.create(Registries.DIMENSION, AncestralCraft.id("limbo"));

    /** {@code id}: los textos están en el idioma, en {@code libro.ancestralcraft.<id>}; {@code titulo} es el del objeto. */
    record Atril(BlockPos pos, Direction frente, String id, String titulo, int paginas) {
    }

    private static Atril atril(int x, int dz, Direction frente, String id, String titulo, int paginas) {
        return new Atril(new BlockPos(LimboSantuarioGenerator.FORTALEZA_X + x, LimboSantuarioGenerator.SUELO_Y + 1,
                LimboSantuarioGenerator.FORTALEZA_Z + dz), frente, id, titulo, paginas);
    }

    static final List<Atril> ATRILES = List.of(
            atril(0, -26, Direction.NORTH, "leyenda", "La leyenda de los sellos", 3),
            atril(-18, -6, Direction.EAST, "negro", "El sello negro", 2),
            atril(-18, 20, Direction.EAST, "blanco", "El sello blanco", 2),
            atril(18, -6, Direction.WEST, "rojo", "El sello rojo", 2),
            atril(18, 20, Direction.WEST, "amarillo", "El sello amarillo", 2),
            atril(2, 33, Direction.EAST, "tesoro", "Lo que hay debajo", 3));

    /** Vestíbulo de la atalaya, al pie del relieve de la hidra. */
    static final Atril ATALAYA = new Atril(new BlockPos(LimboAtalayaGenerator.ISLA_X + 4, LimboAtalayaGenerator.BASE_ATALAYA_Y,
            LimboAtalayaGenerator.ISLA_Z - 10), Direction.NORTH, "atalaya", "La guardiana de la cima", 3);

    private LimboAtriles() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world instanceof ServerLevel level && world.dimension().equals(LIMBO)
                    && world.getBlockEntity(hit.getBlockPos()) instanceof LecternBlockEntity atril) {
                for (Atril a : ATRILES) reponer(level, atril, a);
                reponer(level, atril, ATALAYA);
            }
            return InteractionResult.PASS;
        });
    }

    /** Repone el libro si falta, y cambia los de versiones anteriores, que solo estaban en español. */
    private static void reponer(ServerLevel level, LecternBlockEntity atril, Atril a) {
        if (a.pos.equals(atril.getBlockPos())
                && !contenido(a).equals(atril.getBook().get(DataComponents.WRITTEN_BOOK_CONTENT))) {
            colocar(level, a);
        }
    }

    private static WrittenBookContent contenido(Atril a) {
        List<Filterable<Component>> paginas = new ArrayList<>();
        for (int n = 1; n <= a.paginas; n++) {
            paginas.add(Filterable.passThrough(Component.translatable("libro.ancestralcraft." + a.id + "." + n)));
        }
        return new WrittenBookContent(Filterable.passThrough(a.titulo), "Los Antiguos", 0, paginas, true);
    }

    static void colocar(ServerLevel level, Atril a) {
        level.setBlock(a.pos, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, a.frente)
                .setValue(LecternBlock.HAS_BOOK, true), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(a.pos) instanceof LecternBlockEntity atril) {
            ItemStack libro = new ItemStack(Items.WRITTEN_BOOK);
            libro.set(DataComponents.WRITTEN_BOOK_CONTENT, contenido(a));
            libro.set(DataComponents.CUSTOM_NAME, Component.translatable("libro.ancestralcraft." + a.id + ".titulo")
                    .withStyle(st -> st.withItalic(false)));
            atril.setBook(libro);
            atril.setChanged();
        }
    }
}

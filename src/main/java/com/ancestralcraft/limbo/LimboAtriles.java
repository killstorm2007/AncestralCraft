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

import java.util.List;
import java.util.stream.Stream;

/**
 * Atriles con las pistas de la fortaleza. Si alguien se lleva el libro, el atril lo repone la próxima
 * vez que se use: así nadie deja sin pista a los demás.
 */
public final class LimboAtriles {

    private static final ResourceKey<Level> LIMBO = ResourceKey.create(Registries.DIMENSION, AncestralCraft.id("limbo"));

    record Atril(BlockPos pos, Direction frente, String titulo, List<String> paginas) {
    }

    private static Atril atril(int x, int dz, Direction frente, String titulo, String... paginas) {
        return new Atril(new BlockPos(LimboSantuarioGenerator.FORTALEZA_X + x, LimboSantuarioGenerator.SUELO_Y + 1,
                LimboSantuarioGenerator.FORTALEZA_Z + dz), frente, titulo, List.of(paginas));
    }

    static final List<Atril> ATRILES = List.of(
            atril(0, -26, Direction.NORTH, "La leyenda de los sellos",
                    "Cuatro colores guardan esta casa: el negro y el blanco a poniente, el rojo y el amarillo a levante.\n\n"
                            + "Cada uno tiene su santuario, y cada santuario, un altar con hambre.",
                    "Dale a cada altar el sello de su color.\n\n"
                            + "Sigue las líneas del suelo: las cuatro terminan en el mismo muro, tras el trono.",
                    "Cuando arda la última vela, lo que parece piedra dejará de serlo.\n\n"
                            + "Detrás te esperan las riquezas de los reyes... y un camino hacia abajo."),
            atril(-18, -6, Direction.EAST, "El sello negro",
                    "Aquí reposan los que murieron sin nombre.\n\n"
                            + "Sus sombras vagan por las cavernas. Al caer, un fantasma negro deja su esencia.",
                    "Cuatro esencias en las esquinas, cuatro cenizas del Limbo entre ellas y una ceniza de alma en el centro.\n\n"
                            + "Así se forja un sello."),
            atril(-18, 20, Direction.EAST, "El sello blanco",
                    "El frío no mata: conserva.\n\n"
                            + "Los fantasmas blancos guardan en su hielo la esencia que pide este altar.",
                    "Cuatro esencias en las esquinas, cuatro cenizas del Limbo entre ellas y una ceniza de alma en el centro.\n\n"
                            + "Ten cuidado con sus cadenas."),
            atril(18, -6, Direction.WEST, "El sello rojo",
                    "La ira fue su pecado y es su fuego.\n\n"
                            + "Busca a los fantasmas rojos: su esencia aún quema.",
                    "Cuatro esencias en las esquinas, cuatro cenizas del Limbo entre ellas y una ceniza de alma en el centro.\n\n"
                            + "El altar hará el resto."),
            atril(18, 20, Direction.WEST, "El sello amarillo",
                    "Quisieron llevarse el oro a la tumba y el oro se los quedó.\n\n"
                            + "Los fantasmas amarillos brillan con esa esencia.",
                    "Cuatro esencias en las esquinas, cuatro cenizas del Limbo entre ellas y una ceniza de alma en el centro.\n\n"
                            + "La codicia abre puertas."),
            atril(2, 33, Direction.EAST, "Lo que hay debajo",
                    "Toma lo que quieras, viajero. A nosotros ya no nos sirve.",
                    "La escalera baja hasta un túnel, y el túnel, a la orilla del gran lago.\n\n"
                            + "Desde allí se ve la atalaya. Algo con ocho cabezas duerme en su cima.",
                    "Lleva fuego: lo que se corta, vuelve a crecer."));

    /** Vestíbulo de la atalaya, al pie del relieve de la hidra. */
    static final Atril ATALAYA = new Atril(new BlockPos(LimboAtalayaGenerator.ISLA_X + 4, LimboAtalayaGenerator.BASE_ATALAYA_Y,
            LimboAtalayaGenerator.ISLA_Z - 10), Direction.NORTH, "La guardiana de la cima", List.of(
            "Seis vueltas separan este suelo del cielo. En cada piso hay quien vigila, y entre las columnas, piedras que no son piedras.",
            "Arriba, un sello en el centro. Al pisarlo se cerrará la escalera, y ella bajará.\n\nOcho cabezas. Las que cortes volverán a crecer.",
            "Los que subieron con fuego bajaron con escamas.\n\nLos demás siguen en la plaza."));

    private LimboAtriles() {
    }

    public static void register() {
        UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
            if (world instanceof ServerLevel level && world.dimension().equals(LIMBO)
                    && world.getBlockState(hit.getBlockPos()).is(Blocks.LECTERN)
                    && world.getBlockEntity(hit.getBlockPos()) instanceof LecternBlockEntity atril && !atril.hasBook()) {
                for (Atril a : ATRILES) {
                    if (a.pos.equals(hit.getBlockPos())) colocar(level, a);
                }
                if (ATALAYA.pos.equals(hit.getBlockPos())) colocar(level, ATALAYA);
            }
            return InteractionResult.PASS;
        });
    }

    static void colocar(ServerLevel level, Atril a) {
        level.setBlock(a.pos, Blocks.LECTERN.defaultBlockState().setValue(LecternBlock.FACING, a.frente)
                .setValue(LecternBlock.HAS_BOOK, true), Block.UPDATE_CLIENTS);
        if (level.getBlockEntity(a.pos) instanceof LecternBlockEntity atril) {
            ItemStack libro = new ItemStack(Items.WRITTEN_BOOK);
            Stream<Component> paginas = a.paginas.stream().map(Component::literal);
            libro.set(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(Filterable.passThrough(a.titulo),
                    "Los Antiguos", 0, paginas.map(Filterable::passThrough).toList(), true));
            atril.setBook(libro);
            atril.setChanged();
        }
    }
}

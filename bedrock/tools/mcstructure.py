"""Escritura de ficheros .mcstructure (NBT little endian). Índices en orden x, y, z (z el más rápido)."""
import nbt

VERSION_BLOQUE = 18153475


def _estado(v):
    if isinstance(v, bool):
        return nbt.Byte(v)
    return nbt.Int(v) if isinstance(v, int) else v


def bloque(nombre, estados):
    return {"name": nombre, "states": {k: _estado(v) for k, v in estados.items()},
            "version": nbt.Int(VERSION_BLOQUE)}


def _enteros(v):
    return nbt.Lista(nbt.Int, v)


def escribir(tam, paleta, indices, entidades_bloque, agua=()):
    n = tam[0] * tam[1] * tam[2]
    if len(indices) != n or (indices and not 0 <= min(indices) <= max(indices) < len(paleta)):
        raise ValueError("índices que no cuadran con el tamaño o la paleta")
    bloques = [bloque(*p) for p in paleta]
    segunda = [-1] * n
    if agua:
        for i in agua:
            segunda[i] = len(bloques)
        bloques.append(bloque("minecraft:water", {"liquid_depth": 0}))
    return nbt.escribir({
        "format_version": nbt.Int(1),
        "size": _enteros([nbt.Int(v) for v in tam]),
        "structure_world_origin": _enteros([nbt.Int(0)] * 3),
        "structure": {
            "block_indices": nbt.Lista(nbt.Lista, [_enteros(indices), _enteros(segunda)]),
            "entities": nbt.Lista(dict),
            "palette": {"default": {
                "block_palette": nbt.Lista(dict, bloques),
                "block_position_data": {str(i): {"block_entity_data": e} for i, e in entidades_bloque.items()},
            }},
        },
    }, little=True)

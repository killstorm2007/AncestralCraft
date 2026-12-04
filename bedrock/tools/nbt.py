"""NBT mínimo, big endian (Java) y little endian (.mcstructure)."""
import struct


class Byte(int):
    pass


class Short(int):
    pass


class Int(int):
    pass


class Long(int):
    pass


class IntArray(list):
    pass


class LongArray(list):
    pass


class Lista(list):
    def __init__(self, tipo, valores=()):
        super().__init__(valores)
        self.tipo = tipo


NUMEROS = {1: (Byte, "b"), 2: (Short, "h"), 3: (Int, "i"), 4: (Long, "q")}
IDS = {Byte: 1, Short: 2, Int: 3, Long: 4, float: 6, bytes: 7, str: 8, Lista: 9, dict: 10, IntArray: 11, LongArray: 12}


def leer(b, little=False):
    e = "<" if little else ">"
    pos = 0

    def num(f):
        nonlocal pos
        v = struct.unpack_from(e + f, b, pos)[0]
        pos += struct.calcsize(f)
        return v

    def trozo(n):
        nonlocal pos
        v = b[pos:pos + n]
        pos += n
        return v

    def vector(f):
        nonlocal pos
        n = num("i")
        v = struct.unpack_from(f"{e}{n}{f}", b, pos)
        pos += n * struct.calcsize(f)
        return v

    def valor(t):
        if t in NUMEROS:
            tipo, f = NUMEROS[t]
            return tipo(num(f))
        if t == 5:
            return num("f")
        if t == 6:
            return num("d")
        if t == 7:
            return bytes(trozo(num("i")))
        if t == 8:
            return trozo(num("H")).decode("utf-8", "replace")
        if t == 9:
            sub, n = num("b"), num("i")
            return Lista({v: k for k, v in IDS.items()}.get(sub, float), [valor(sub) for _ in range(n)])
        if t == 10:
            d = {}
            while True:
                sub = num("b")
                if sub == 0:
                    return d
                nombre = valor(8)
                d[nombre] = valor(sub)
        if t == 11:
            return IntArray(vector("i"))
        if t == 12:
            return LongArray(vector("q"))
        raise ValueError(f"etiqueta NBT {t}")

    t = num("b")
    valor(8)
    return valor(t)


def escribir(raiz, little=False):
    e = "<" if little else ">"
    s = []

    def num(f, v):
        s.append(struct.pack(e + f, v))

    def texto(t):
        d = t.encode("utf-8")
        num("H", len(d))
        s.append(d)

    def valor(v):
        t = type(v)
        if t in (Byte, Short, Int, Long):
            num(NUMEROS[IDS[t]][1], v)
        elif t is float:
            num("d", v)
        elif t is bytes:
            num("i", len(v))
            s.append(v)
        elif t is str:
            texto(v)
        elif t is Lista:
            num("b", IDS[v.tipo] if v else 0 if v.tipo is None else IDS[v.tipo])
            num("i", len(v))
            if v.tipo is Int:
                s.append(struct.pack(f"{e}{len(v)}i", *v))
            else:
                for x in v:
                    valor(x)
        elif t is dict:
            for nombre, x in v.items():
                num("b", IDS[type(x)])
                texto(nombre)
                valor(x)
            num("b", 0)
        elif t in (IntArray, LongArray):
            num("i", len(v))
            s.append(struct.pack(f"{e}{len(v)}{'i' if t is IntArray else 'q'}", *v))
        else:
            raise TypeError(f"sin tipo NBT: {t}")

    num("b", 10)
    texto("")
    valor(raiz)
    return b"".join(s)

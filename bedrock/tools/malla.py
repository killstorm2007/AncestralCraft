"""Por dónde se puede ir a pie: subir 1, bajar hasta 3, escaleras de mano, sin pisar agua."""
import re

LIBRE, SOLIDO, AGUA, ESCALERA = 0, 1, 2, 3
HUECO = (LIBRE, ESCALERA)


class Rejilla:
    """datos[(x*prof + z)*alto + y]. El borde en x/z debe ser macizo."""

    def __init__(self, ancho, prof, alto):
        self.ancho, self.prof, self.alto = ancho, prof, alto
        self.datos = bytearray(ancho * prof * alto)
        self.lados = (prof * alto, -prof * alto, alto, -alto)

    def indice(self, x, y, z):
        return (x * self.prof + z) * self.alto + y

    def xyz(self, i):
        columna, y = divmod(i, self.alto)
        x, z = divmod(columna, self.prof)
        return x, y, z

    def poner(self, x, y, z, v):
        self.datos[self.indice(x, y, z)] = v

    def puntos_de_pie(self):
        patron = re.compile(rb"(?=[\x01\x03][\x00\x03]{2}|\x00\x03[\x00\x03])")
        alto = self.alto
        return {m.start() + 1 for m in patron.finditer(self.datos) if m.start() % alto <= alto - 3}


def salen(r, nodos, destinos):
    """Nodos desde los que se llega a pie a algún destino (búsqueda hacia atrás)."""
    d = r.datos
    buenos = {i for i in destinos if i in nodos}
    cola = list(buenos)

    def anotar(s):
        if s not in buenos:
            buenos.add(s)
            cola.append(s)

    while cola:
        t = cola.pop()
        for lado in r.lados:
            base = t - lado
            for k in (-1, 0, 1, 2, 3):  # s está k bloques por encima de t
                s = base + k
                if s not in nodos or s in buenos:
                    continue
                if k == -1 and d[s + 2] not in HUECO:
                    continue  # sin sitio para la cabeza al saltar
                if k > 0 and any(d[t + j] not in HUECO for j in range(2, k + 2)):
                    continue  # la caída está tapada
                anotar(s)
        for s in (t - 1, t + 1):
            if s in nodos and (d[s] == ESCALERA or d[t] == ESCALERA):
                anotar(s)
    return buenos

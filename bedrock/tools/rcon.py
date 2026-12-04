"""Cliente RCON mínimo para el servidor de conversión."""
import socket
import struct


def paquete(id, tipo, cuerpo):
    datos = struct.pack("<ii", id, tipo) + cuerpo.encode("utf-8") + b"\0\0"
    return struct.pack("<i", len(datos)) + datos


class Rcon:
    def __init__(self, host, puerto, clave):
        self.s = socket.create_connection((host, puerto), timeout=600)
        if self._enviar(3, clave)[0] == -1:
            raise PermissionError("clave RCON incorrecta")

    def _leer(self, n):
        b = b""
        while len(b) < n:
            parte = self.s.recv(n - len(b))
            if not parte:
                raise ConnectionError("el servidor cerró RCON")
            b += parte
        return b

    def _enviar(self, tipo, cuerpo):
        self.s.sendall(paquete(1, tipo, cuerpo))
        datos = self._leer(struct.unpack("<i", self._leer(4))[0])
        return struct.unpack("<i", datos[:4])[0], datos[8:-2].decode("utf-8", "replace")

    def comando(self, texto):
        return self._enviar(2, texto)[1]

    def cerrar(self):
        self.s.close()

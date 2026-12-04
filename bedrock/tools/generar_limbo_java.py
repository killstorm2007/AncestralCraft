"""Genera con el mod Java el Limbo completo en run/limbo_bedrock (mundo de conversión).

No borra el mundo: level.dat conserva la semilla. Para regenerar, borrar a mano solo
run/limbo_bedrock/dimensions/ancestralcraft/limbo.
"""
import os
import subprocess
import time

import rcon

RAIZ = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
CAJA = (-160, -64, 159, 831)  # x0, z0, x1, z1 (coordenadas Java)
LADO_TANDA = 16  # chunks: 16×16 = 256, el máximo de un forceload add


def tandas(caja):
    x0, z0, x1, z1 = caja
    paso = LADO_TANDA * 16
    return [(x, z, min(x + paso - 1, x1), min(z + paso - 1, z1))
            for x in range(x0, x1 + 1, paso) for z in range(z0, z1 + 1, paso)]


def esperar(registro, texto, proceso, segundos):
    fin = time.time() + segundos
    while time.time() < fin:
        with open(registro, encoding="utf-8", errors="replace") as f:
            if texto in f.read():
                return
        if proceso.poll() is not None:
            raise RuntimeError(f"el servidor se cerró antes de «{texto}» (ver {registro})")
        time.sleep(3)
    raise TimeoutError(f"no apareció «{texto}» (ver {registro})")


def main():
    registro = os.path.join(RAIZ, "run", "limbo_bedrock.log")
    with open(registro, "w") as salida:
        p = subprocess.Popen([os.path.join(RAIZ, "gradlew.bat"), "runServer", "--args=--world limbo_bedrock nogui"],
                             cwd=RAIZ, stdout=salida, stderr=subprocess.STDOUT, stdin=subprocess.DEVNULL)
        r = None
        try:
            esperar(registro, "RCON running", p, 900)
            esperar(registro, "Done (", p, 600)
            r = rcon.Rcon("127.0.0.1", 25576, "limbotest")
            en_limbo = "execute in ancestralcraft:limbo run "
            for x0, z0, x1, z1 in tandas(CAJA):
                print(r.comando(f"{en_limbo}forceload add {x0} {z0} {x1} {z1}"), flush=True)
            esperar(registro, "Gran lago y atalaya terminados", p, 1800)
            time.sleep(15)
            print(r.comando("save-all flush"))
            print(r.comando(en_limbo + "forceload remove all"))
        finally:
            if r:
                r.comando("stop")
                p.wait(timeout=600)
            elif p.poll() is None:
                subprocess.run(["taskkill", "/T", "/F", "/PID", str(p.pid)])
    print("Mundo listo en run/limbo_bedrock")


if __name__ == "__main__":
    main()

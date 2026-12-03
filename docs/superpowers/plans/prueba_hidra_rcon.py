"""Batería de pruebas de la hidra por RCON (servidor de prueba en marcha). Cada línea dice OK o FALLO."""
import re
import socket
import struct
import time

s = socket.create_connection(("127.0.0.1", 25576))


def pkt(i, t, b):
    b = b.encode() + b"\x00\x00"
    return struct.pack("<iii", len(b) + 8, i, t) + b


def recv():
    n = struct.unpack("<i", s.recv(4))[0]
    d = b""
    while len(d) < n:
        d += s.recv(n - len(d))
    return d[8:-2].decode(errors="replace")


s.send(pkt(1, 3, "limbotest")); recv()


def c(cmd):
    s.send(pkt(2, 2, cmd)); return recv()


L = "execute in ancestralcraft:limbo run "
H = "@e[type=ancestralcraft:hidra,limit=1,x=0,y=233,z=690,distance=..90]"
fallos = 0


def ok(nombre, cond, extra=""):
    global fallos
    fallos += 0 if cond else 1
    print(("OK    " if cond else "FALLO ") + nombre + (" (" + extra + ")" if extra else ""))


def num(r):
    m = re.search(r"data: \[?(-?[\d.]+)", r)
    return float(m.group(1)) if m else None


def cuenta(sel):
    m = re.search(r"Count: (\d+)", c(L + "execute if entity " + sel))
    return int(m.group(1)) if m else 0


def limpiar():
    c("ancestralcraft hidra reiniciar")
    c(L + "kill @e[type=ancestralcraft:hidra]")
    c(L + "kill @e[type=item]")
    c(L + "kill @e[type=experience_orb]")
    c(L + "kill @e[tag=objetivo_prueba]")


c(L + "forceload add -100 590 100 790")
time.sleep(3)
limpiar()
time.sleep(1)
limpiar()

# Arena: inicio, barrotes, doble inicio, aire libre.
ok("iniciar", "invocada" in c("ancestralcraft hidra iniciar"))
ok("doble iniciar bloqueado", "activa" in c("ancestralcraft hidra iniciar") and cuenta("@e[type=ancestralcraft:hidra,x=0,y=233,z=690,distance=..90]") == 1)
ok("barrotes puestos", "passed" in c(L + "execute if block -13 232 677 minecraft:iron_bars"))
ok("cielo abierto sobre la arena", "passed" in c(L + "execute if block 0 380 690 minecraft:air"))
ok("isla aérea norte", "failed" in c(L + "execute if block 0 226 614 minecraft:air"))
time.sleep(4)
ok("8 cabezas", cuenta("@e[type=ancestralcraft:hidra_cabeza,x=0,y=233,z=690,distance=..90]") == 8)
ok("vida 500", num(c(L + "data get entity " + H + " Health")) == 500.0)

# Cabezas: corte, renacer con curación, quema.
c(L + "data merge entity " + H + " {Health:400f}")
c(L + "damage @e[type=ancestralcraft:hidra_cabeza,limit=1,sort=nearest] 60 minecraft:player_attack")
ok("muñón tras 60 de daño", ", 1" in c(L + "data get entity " + H + " Cabezas"))
time.sleep(11)
v = num(c(L + "data get entity " + H + " Health"))
ok("renace y cura 40", v is not None and 439 <= v <= 441, str(v))
c(L + "tag @e[type=ancestralcraft:hidra_cabeza,limit=1,sort=nearest,x=0,y=233,z=690,distance=..90] add quemar")
c(L + "damage @e[tag=quemar,limit=1] 60 minecraft:player_attack")
c(L + "damage @e[tag=quemar,limit=1] 1 minecraft:on_fire")
time.sleep(12)
ok("muñón quemado no renace", ", 2" in c(L + "data get entity " + H + " Cabezas"))

# Fases (pelea nueva: sin jugadores la hidra se retira a los 30 s).
c("ancestralcraft hidra reiniciar")
c("ancestralcraft hidra iniciar")
time.sleep(4)
c(L + "data merge entity " + H + " {Health:290f}")
time.sleep(5)
ok("fase 2 vuela", num(c(L + "data get entity " + H + " Volando")) == 1)
c(L + "data merge entity " + H + " {Health:120f}")
time.sleep(3)
ok("fase 3 furia", "0.3" in c(L + "attribute " + H + " minecraft:movement_speed modifier value get ancestralcraft:furia_hidra"))

# Muerte: botín, enfriamiento, barrotes.
c(L + "kill " + H)
time.sleep(3)
ok("escamas en el centro", cuenta('@e[type=item,x=0,y=233,z=690,distance=..90,nbt={Item:{id:"ancestralcraft:escama_hidra"}}]') == 1)
ok("cabeza trofeo", cuenta('@e[type=item,x=0,y=233,z=690,distance=..90,nbt={Item:{id:"ancestralcraft:cabeza_hidra"}}]') == 1)
ok("sin cabezas huérfanas", cuenta("@e[type=ancestralcraft:hidra_cabeza,x=0,y=233,z=690,distance=..90]") == 0)
ok("barrotes quitados", "failed" in c(L + "execute if block -13 232 677 minecraft:iron_bars"))
ok("enfriamiento", "enfriamiento" in c("ancestralcraft hidra iniciar respetar_enfriamiento"))

# Ataques con hidra quieta (NoAI) y objetivo de prueba.
limpiar()
K = ('{NoAI:1b,Tags:["objetivo_prueba"],PersistenceRequired:1b,attributes:[{id:"minecraft:max_health",base:1000},'
     '{id:"minecraft:armor",base:0},{id:"minecraft:armor_toughness",base:0}],Health:1000f}')
c(L + "summon ancestralcraft:hidra 0 233 690 {NoAI:1b,Rotation:[0f,0f]}")
c(L + "summon ancestralcraft:caballero_espectral 0 233 699 " + K)
golpes = set()
prev = 1000.0
lento = False
for _ in range(16):
    time.sleep(0.5)
    lento |= "slowness" in c(L + "data get entity @e[tag=objetivo_prueba,limit=1] active_effects")
    h = num(c(L + "data get entity @e[tag=objetivo_prueba,limit=1] Health"))
    if h is not None and h < prev:
        golpes.add(round(prev - h, 1))
        prev = h
ok("mordida 15", 15.0 in golpes, str(sorted(golpes)))
ok("cono 6", 6.0 in golpes or 21.0 in golpes or 12.0 in golpes, str(sorted(golpes)))
ok("lentitud del cono", lento)
limpiar()
c(L + "summon ancestralcraft:hidra 0 233 690")
c(L + "summon ancestralcraft:caballero_espectral 0 233 698 " + K)
prev = 1000.0
garras = False
for _ in range(10):
    time.sleep(0.6)
    h = num(c(L + "data get entity @e[tag=objetivo_prueba,limit=1] Health"))
    if h is not None and h < prev:
        garras |= round(prev - h, 1) == 27.0
        prev = h
ok("garras 27", garras)
limpiar()
# Escalado por jugadores (valor guardado en la hidra, sin jugadores reales).
for n, cuerpo, cabeza in ((1, 480.0, 30.0), (4, 492.86, 44.21)):
    c(L + "summon ancestralcraft:hidra 0 233 690 {NoAI:1b,JugadoresPelea:%d}" % n)
    time.sleep(2)
    c(L + "damage " + H + " 100 minecraft:magic")
    c(L + "damage @e[type=ancestralcraft:hidra_cabeza,limit=1,x=0,y=233,z=690,distance=..90] 30 minecraft:player_attack")
    v = num(c(L + "data get entity " + H + " Health"))
    r = c(L + "data get entity " + H + " Cabezas")
    ok("escalado cuerpo %d" % n, v is not None and abs(v - cuerpo) < 0.1, str(v))
    ok("escalado cabeza %d" % n, str(round(cabeza * 100)) in r, r[-120:])
    limpiar()
    time.sleep(1)
print("FALLOS:", fallos)

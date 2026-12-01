"""Como offsets_cabezas.py pero leyendo la geometría que escribe hidra_pose.py (pose_geo.json)."""
import json, math, sys
d = json.load(open(sys.argv[1]))
G = {g["name"]: g for g in d["groups"]}
C = {c["name"]: c for c in d["cubes"]}
def rot(v, r):
    x, y, z = v; rx, ry, rz = [math.radians(a) for a in r]
    y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
    x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
    x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
    return [x, y, z]
def mundo(p, g):
    while g in G:
        o = G[g]["origin"]
        p = [a + b for a, b in zip(o, rot([a - b for a, b in zip(p, o)], G[g].get("rotation", [0, 0, 0])))]
        g = G[g]["parent"]
    return p
local = lambda p: (-p[0] * 3 / 16, p[1] * 3 / 16, -p[2] * 3 / 16)
pico = 0
for n in range(1, 9):
    c = C["craneo_%d_c" % n]
    cab = local(mundo([(a + b) / 2 for a, b in zip(c["from"], c["to"])], c["parent"]))
    k = C["cuello_%d_d_c" % n]
    mun = local(mundo([(k["from"][0] + k["to"][0]) / 2, (k["from"][1] + k["to"][1]) / 2, k["from"][2]], k["parent"]))
    for s in "abcd":
        q = C["cuello_%d_%s_c" % (n, s)]
        pico = max(pico, local(mundo([(q["from"][0] + q["to"][0]) / 2, q["to"][1], (q["from"][2] + q["to"][2]) / 2], q["parent"]))[1])
    print("            {%.2f, %.2f, %.2f, %.2f, %.2f, %.2f}," % (cab + mun))
print("arco más alto: %.1f bloques" % pico)

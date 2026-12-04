"""Textos del mod Java (lang/*.json) en el formato .lang de Bedrock.

Bedrock no admite saltos de línea dentro de un valor: cada renglón va en su propia clave (clave.l0, clave.l2…).
"""
import json
import os
import re

BEDROCK = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
LANG_JAVA = os.path.join(BEDROCK, "..", "src", "main", "resources", "assets", "ancestralcraft", "lang")
IDIOMAS = {"es_ES": "es_es", "es_MX": "es_mx", "en_US": "en_us"}
PREFIJOS = ("desc.", "msg.", "libro.", "codice.", "color.", "advancement.", "item.ancestralcraft.",
            "entity.ancestralcraft.")


# Propios del add-on: en Bedrock no hay cursor sobre el texto, los pasos se tocan.
PROPIOS = {"es_ES": "Toca un paso para ver su pista.", "es_MX": "Toca un paso para ver su pista.",
           "en_US": "Tap a step to see its hint."}


def cargar(idioma):
    with open(os.path.join(LANG_JAVA, IDIOMAS[idioma] + ".json"), encoding="utf-8") as f:
        return {k: v for k, v in json.load(f).items() if k.startswith(PREFIJOS)}


def renglones():
    """{clave: [hay texto en cada renglón]} de las claves con saltos; los idiomas deben coincidir."""
    r = {}
    for idioma in IDIOMAS:
        for k, v in cargar(idioma).items():
            forma = [bool(x) for x in v.split("\n")]
            if len(forma) > 1 or k in r:
                if r.setdefault(k, forma) != forma:
                    raise ValueError("%s: los renglones de %s no coinciden con los de otro idioma" % (k, idioma))
    return r


def lineas_lang(idioma):
    def valor(v):
        # Bedrock solo interpreta «%%» al sustituir argumentos; sin %s lo muestra tal cual.
        limpio = v.replace("%%", "%")
        return re.sub(r"%(?!s)", "%%", limpio) if "%s" in v else limpio

    r = ["codice.ancestralcraft.camino_toca=" + PROPIOS[idioma]]
    for k, v in cargar(idioma).items():
        partes = v.split("\n")
        if len(partes) == 1:
            r.append("%s=%s" % (k, valor(v)))
        else:
            r += ["%s.l%d=%s" % (k, i, valor(p)) for i, p in enumerate(partes) if p]
    return r

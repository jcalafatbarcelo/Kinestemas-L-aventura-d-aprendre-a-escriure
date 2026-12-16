#!/usr/bin/env python3
"""Single source of truth for letter/kinesteme data.

Writes app/src/main/assets/letters.json (used by the Android app at runtime)
and is imported by generate_audio.py so the spoken texts match the panel.
Gestures are an adaptation inspired by the public principles of the LEK
method (Lectura y escritura por kinestemas), not the official gestures from
its printed guide.
"""
import json
import pathlib

# order = kinesteme order: vowels, continuants, forced, short, special
# letter: (group, name_ca, name_es, sound, gesture_ca, gesture_es, example_ca, example_es, emoji)
L = {
 "O": ("vocales","o","o","ooo",
   "fes una rodona gran amb la mà esquerra, com una boca ben oberta, i digues ooo",
   "haz un círculo grande con la mano izquierda, como una boca bien abierta, y di ooo","os","oso","🐻"),
 "I": ("vocales","i","i","iii",
   "estira el dit índex de la mà esquerra cap amunt, ben prim i alt, i digues iii",
   "estira el dedo índice de la mano izquierda hacia arriba, bien fino y alto, y di iii","illa","isla","🏝️"),
 "A": ("vocales","a","a","aaa",
   "fes un arc gran amb el braç esquerre, obre bé la boca i nota com et vibra el pit mentre dius aaa",
   "haz un arco grande con el brazo izquierdo, abre bien la boca y nota cómo te vibra el pecho mientras dices aaa","abella","abeja","🐝"),
 "U": ("vocales","u","u","uuu",
   "tanca els dits de la mà esquerra fent un tub petit, posa els llavis com per bufar i digues uuu",
   "cierra los dedos de la mano izquierda haciendo un tubo pequeño, pon los labios como para soplar y di uuu","ull","uva","🍇"),
 "E": ("vocales","e","e","eee",
   "obre la mà esquerra de costat, amb els dits estirats com un somriure, i digues eee",
   "abre la mano izquierda de lado, con los dedos estirados como una sonrisa, y di eee","elefant","elefante","🐘"),
 "M": ("continuos","ema","eme","mmm",
   "posa't la mà esquerra a la galta, amb els llavis junts i relaxats, i digues mmm. Nota com et vibra la cara",
   "ponte la mano izquierda en la mejilla, con los labios juntos y relajados, y di mmm. Nota cómo te vibra la cara","mà","mano","✋"),
 "S": ("continuos","essa","ese","sss",
   "fes lliscar la mà esquerra com una serp que fa esses i digues sss, com l'aire que s'escapa",
   "desliza la mano izquierda como una serpiente que hace eses y di sss, como el aire que se escapa","sol","sol","☀️"),
 "F": ("continuos","efa","efe","fff",
   "posa les dents de dalt sobre el llavi de baix, bufa suaument sobre la mà esquerra i digues fff",
   "pon los dientes de arriba sobre el labio de abajo, sopla suavemente sobre la mano izquierda y di fff","flor","flor","🌸"),
 "L": ("continuos","ela","ele","lll",
   "toca't el paladar amb la punta de la llengua, aixeca el dit índex esquerre i digues lll",
   "tócate el paladar con la punta de la lengua, levanta el dedo índice izquierdo y di lll","lluna","luna","🌙"),
 "N": ("continuos","ena","ene","nnn",
   "toca't la punta del nas amb la mà esquerra, amb la llengua al paladar, i digues nnn",
   "tócate la punta de la nariz con la mano izquierda, con la lengua en el paladar, y di nnn","nas","nariz","👃"),
 "Ç": ("continuos","ce trencada","ce cedilla","sss",
   "fes una essa amb la mà esquerra i després un ganxet petit cap avall, i digues sss",
   "haz una ese con la mano izquierda y después un ganchito hacia abajo, y di sss","braç","brazo","💪"),
 "Ñ": ("continuos","eñe","eñe","ñññ",
   "fes una onada amb la mà esquerra sobre el cap, com la ratlleta de la eñe, i digues ñññ",
   "haz una ola con la mano izquierda sobre la cabeza, como la rayita de la eñe, y di ñññ","piña","piña","🍍"),
 "B": ("forzados","be","be","bbb",
   "obre i tanca la mà esquerra a poc a poc, com uns llavis que s'obren, allargant el so bbb sense colpejar",
   "abre y cierra la mano izquierda despacio, como unos labios que se abren, alargando el sonido bbb sin golpear","barca","barco","⛵"),
 "D": ("forzados","de","de","ddd",
   "toca't les dents amb la punta de la llengua i obre la mà esquerra a poc a poc allargant el so ddd",
   "tócate los dientes con la punta de la lengua y abre la mano izquierda despacio alargando el sonido ddd","drac","dragón","🐉"),
 "G": ("forzados","ge","ge","ggg",
   "posa't la mà esquerra a la gola i nota com vibra mentre allargues el so ggg, suau i sense colpejar",
   "ponte la mano izquierda en la garganta y nota cómo vibra mientras alargas el sonido ggg, suave y sin golpear","gat","gato","🐱"),
 "V": ("forzados","ve","uve","vvv",
   "posa les dents de dalt sobre el llavi de baix, fes vibrar la mà esquerra i digues vvv",
   "pon los dientes de arriba sobre el labio de abajo, haz vibrar la mano izquierda y di vvv","vela","vela","🕯️"),
 "Z": ("forzados","zeta","zeta","zzz",
   "fes vibrar la mà esquerra com una abella que vola i digues zzz",
   "haz vibrar la mano izquierda como una abeja que vuela y di zzz","zebra","zorro","🦓"),
 "J": ("forzados","jota","jota","jjj",
   "posa el dit índex esquerre davant dels llavis i nota l'aire calent mentre dius jjj",
   "pon el dedo índice izquierdo delante de los labios y nota el aire caliente mientras dices jjj","joc","juego","🎲"),
 "P": ("breves","pe","pe","p",
   "tanca el puny esquerre i obre'l de cop, com una explosió petita de llavis, i digues p",
   "cierra el puño izquierdo y ábrelo de golpe, como una pequeña explosión de labios, y di p","peix","pez","🐟"),
 "T": ("breves","te","te","t",
   "dona un copet curt amb la mà esquerra, com un tambor, i digues t amb la llengua a les dents",
   "da un golpecito corto con la mano izquierda, como un tambor, y di t con la lengua en los dientes","tren","tren","🚂"),
 "C": ("breves","ce","ce","k",
   "obre la mà esquerra de cop des de la gola, amb un so curt, i digues k",
   "abre la mano izquierda de golpe desde la garganta, con un sonido corto, y di k","casa","casa","🏠"),
 "K": ("breves","ca","ka","k",
   "obre la mà esquerra de cop des de la gola, amb un so curt i fort, i digues k",
   "abre la mano izquierda de golpe desde la garganta, con un sonido corto y fuerte, y di k","kiwi","kiwi","🥝"),
 "Q": ("breves","cu","cu","k",
   "fes una rodona amb la mà esquerra i un palet cap avall, i digues k",
   "haz un círculo con la mano izquierda y un palito hacia abajo, y di k","formatge","queso","🧀"),
 "R": ("especiales","erra","erre","rrr",
   "fes tremolar els dits de la mà esquerra com la llengua quan fa rrr, com un motoret",
   "haz temblar los dedos de la mano izquierda como la lengua cuando hace rrr, como un motorcito","ratolí","ratón","🐭"),
 "H": ("especiales","hac","hache","",
   "obre la mà esquerra en silenci, com un fantasma que no fa soroll: la hac no sona",
   "abre la mano izquierda en silencio, como un fantasma que no hace ruido: la hache no suena","hotel","huevo","🥚"),
 "X": ("especiales","ics","equis","ks",
   "creua els dits índex de la mà esquerra com una ics i digues ks",
   "cruza los dedos de la mano izquierda como una equis y di ks","xocolata","xilófono","🍫"),
 "Y": ("especiales","i grega","ye","i",
   "fes una forca amb dos dits de la mà esquerra, com una i grega, i digues i",
   "haz una horca con dos dedos de la mano izquierda, como una ye, y di i","iogurt","yoyó","🪀"),
 "W": ("especiales","ve doble","uve doble","u",
   "fes dues onades amb la mà esquerra, com dues ves juntes, i digues u",
   "haz dos olas con la mano izquierda, como dos uves juntas, y di u","waterpolo","wombat","🦘"),
}

ORDER_CA = list("OIAUE") + list("MSFLN") + ["Ç"] + list("BDGVZJ") + list("PTCKQ") + list("RHXYW")
ORDER_ES = list("OIAUE") + list("MSFLN") + ["Ñ"] + list("BDGVZJ") + list("PTCKQ") + list("RHXYW")

WORDS = {
 "ca": ["sol","mar","gat","gos","peix","lluna","casa","flor","braç","drac","tren","mà","ull","nas","ou"],
 "es": ["sol","mar","gato","perro","pez","luna","casa","flor","piña","tren","mano","ojo","nariz","huevo","ñu"],
}
DIGITS = {
 "ca": ["zero","un","dos","tres","quatre","cinc","sis","set","vuit","nou"],
 "es": ["cero","uno","dos","tres","cuatro","cinco","seis","siete","ocho","nueve"],
}

def build():
    letters = []
    for ch in ORDER_CA + ["Ñ"]:
        g, nca, nes, sound, gca, ges, eca, ees, emoji = L[ch]
        letters.append({
            "letter": ch, "group": g, "sound": sound, "emoji": emoji,
            "name_ca": nca, "name_es": nes,
            "gesture_ca": gca, "gesture_es": ges,
            "example_ca": eca, "example_es": ees,
            "audio_ca": ("ca_cedilla" if ch == "Ç" else f"ca_{ch.lower()}") if ch != "Ñ" else None,
            "audio_es": ("es_enye" if ch == "Ñ" else f"es_{ch.lower()}") if ch != "Ç" else None,
        })
    return {"order_ca": ORDER_CA, "order_es": ORDER_ES, "letters": letters,
            "words": WORDS, "digits": DIGITS}

if __name__ == "__main__":
    root = pathlib.Path(__file__).resolve().parent.parent
    out = root / "app/src/main/assets/letters.json"
    out.parent.mkdir(parents=True, exist_ok=True)
    data = build()
    assert len(data["order_ca"]) == 27 and len(set(data["order_ca"])) == 27
    assert len(data["order_es"]) == 27 and len(set(data["order_es"])) == 27
    out.write_text(json.dumps(data, ensure_ascii=False, indent=1), encoding="utf-8")
    print("wrote", out, len(data["letters"]), "letters")

def audio_text(entry, lang):
    """Spoken audio-description for one letter, matching the info panel."""
    if lang == "ca":
        text = (f"La lletra {entry['name_ca']}. "
                f"{entry['gesture_ca'][0].upper() + entry['gesture_ca'][1:]}. "
                f"Paraula d'exemple: {entry['example_ca']}.")
        return text.replace("'", "’")
    return (f"La letra {entry['name_es']}. "
            f"{entry['gesture_es'][0].upper() + entry['gesture_es'][1:]}. "
            f"Palabra de ejemplo: {entry['example_es']}.")

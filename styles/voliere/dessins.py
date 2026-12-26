#!/usr/bin/env python3
"""Volière — les planches : oiseaux et feuillage, dessinés une fois, exportés en SVG (page) et en
VectorDrawable (écran de la cage et icône).  Usage : python3 dessins.py
GPL-3.0-or-later"""
import json, math, os
ICI = os.path.dirname(os.path.abspath(__file__))
ENCRE = "#2f352b"

# Une forme = (remplissage ou None, trait ou None, épaisseur, chemin)
def f(c, d): return (c, None, 0, d)
def t(d, e=1.0, c=ENCRE): return (None, c, e, d)

CORPS = "M71,23C69,13 57,8 48,14C41,19 37,28 30,36C22,45 14,52 6,59L1,67L10,67C19,62 26,61 33,61C44,69 60,66 67,53C72,43 72,36 72,30Z"
AILE = "M49,32C41,33 28,43 12,58C27,59 45,57 53,47C57,41 55,34 49,32Z"
VENTRE = "M71,38C71,45 69,50 66,55C60,66 45,68 34,61C45,60 53,54 57,46C60,41 65,37 71,38Z"
CALOTTE = "M71,23C69,13 57,8 48,14C45,16 43,19 41,22C51,24 62,23 71,23Z"
BAVETTE = "M72,30C72,34 72,37 71,41C65,40 61,35 62,29Z"
JOUE = "M69,26C62,23 53,23 44,25C46,31 52,35 60,35C63,33 66,30 72,30Z"
MASQUE = "M71,22C65,20 60,21 58,25C60,31 66,33 72,31Z"

def passereau(dos, ventre, aile, calotte=None, bavette=None, joue=None, masque=None, huppe=None, bec="#5b574b",
              sourcil=None, barres=None, collier=None, poitrine=None):
    s = [t("M44,65L43,75M43,75L38,76M43,75L48,76M52,65L52,75M52,75L47,76M52,75L57,76", 1.3)]
    if huppe: s += [f(huppe, "M66,14C60,8 52,5 40,2C42,9 45,13 47,19Z"), t("M66,14C60,8 52,5 40,2C42,9 45,13 47,19")]
    s += [f(dos, CORPS), f(ventre, VENTRE)]
    if poitrine: s.append(f(poitrine, "M72,31C73,42 70,50 65,56C59,58 52,56 50,52C57,48 60,40 61,33Z"))
    if joue: s.append(f(joue, JOUE))
    if calotte: s.append(f(calotte, CALOTTE))
    if bavette: s.append(f(bavette, BAVETTE))
    if masque: s.append(f(masque, MASQUE))
    if sourcil: s += [t("M69,20C62,17 54,18 45,22", 2.4, sourcil), t("M70,25C62,23 54,24 44,28", 2.4, ENCRE)]
    if collier: s.append(t("M70,40C62,42 55,36 46,24", 2.4, collier))
    s += [f(aile, AILE)]
    if barres: s += [t("M50,38C47,42 43,45 38,47M53,43C49,48 44,51 38,52", 2, barres)]
    # gravure : plumes, ombre du ventre, queue
    s += [t(AILE, .9), t("M47,38C40,43 30,50 20,56M50,42C43,48 34,53 25,57M52,46C46,51 39,55 32,57", .6),
          t("M8,61L14,58M7,64L17,60", .6),
          t("M38,62C44,63 50,62 55,59M42,65C49,66 55,63 60,59M50,66C56,64 60,61 63,57", .5), t(CORPS, 1.1)]
    s += [f(bec, "M71,22L82,27L71,31Z"), t("M71,22L82,27L71,31ZM71,26.5L79,27", .8)]
    if sourcil or not (masque == ENCRE or calotte == ENCRE): pass
    s += [f("#fbf6e6", "M60.6,22a2.6,2.6 0 1 0 5.2,0a2.6,2.6 0 1 0 -5.2,0Z"), f(ENCRE, "M61.4,22a1.8,1.8 0 1 0 3.6,0a1.8,1.8 0 1 0 -3.6,0Z")]
    return s

def hibou(corps, disque, oeil, tache, aigrettes=False):
    c = "M41,8C27,8 21,19 22,32C22,50 26,64 34,71L41,76L48,71C56,64 60,50 60,32C61,19 55,8 41,8Z"
    s = [t("M35,71L34,77M37,72L38,77M45,72L44,77M47,71L48,77", 1.3)]
    if aigrettes: s += [f(corps, "M26,16L20,2C27,5 32,8 35,10ZM56,16L62,2C55,5 50,8 47,10Z"), t("M26,16L20,2C27,5 32,8 35,10M56,16L62,2C55,5 50,8 47,10")]
    s += [f(corps, c), f(disque, "M41,14C32,11 25,17 26,25C27,32 35,35 41,31C47,35 55,32 56,25C57,17 50,11 41,14Z")]
    n = []
    for i, y in enumerate((41, 47, 53, 59, 65)):
        l = 11 - i * 1.5
        for k in range(-2, 3):
            x = 41 + k * l / 2.2 + (l / 4.4 if i % 2 else 0)
            n.append("M%.1f,%.1fq1.6,2 3.2,0" % (x - 1.6, y))
    s += [t("".join(n), 1.3, tache)]
    s += [t("M23,36C22,52 27,63 34,71C36,58 32,44 23,36M59,36C60,52 55,63 48,71C46,58 50,44 59,36", .8),
          t("M41,14C32,11 25,17 26,25C27,32 35,35 41,31C47,35 55,32 56,25C57,17 50,11 41,14", .7), t(c, 1.1)]
    for x in (33.5, 48.5):
        s += [f(oeil, "M%s,22.500a4,4 0 1 0 8,0a4,4 0 1 0 -8,0Z" % (x - 4)), t("M%s,22.500a4,4 0 1 0 8,0a4,4 0 1 0 -8,0Z" % (x - 4), .8),
              f(ENCRE, "M%s,22.500a2,2 0 1 0 4,0a2,2 0 1 0 -4,0Z" % (x - 2))]
    s += [f("#4b463b", "M38.500,26L43.500,26L41,32Z")]
    return s

def colibri():
    c = "M58,26C56,19 48,18 44,23C38,30 34,40 26,49L14,64L22,61L24,66C32,60 45,55 51,44C54,38 58,33 58,29Z"
    a1, a2 = "M44,32C38,20 27,9 12,4C14,17 24,31 40,38Z", "M48,31C46,18 50,7 58,1C62,12 59,24 53,34Z"
    return [f("#b9c3b0", a2), t(a2, .9), t("M50,28C50,18 54,9 57,5M52,30C54,20 57,13 58,8", .5),
            f("#5f8a5c", c), f("#e9e2cd", "M57,33C54,41 49,48 38,54C42,46 46,38 50,33Z"), f("#a8322d", "M58,28C58,33 54,37 49,36C48,31 52,27 58,28Z"),
            f("#c9d0bd", a1), t(a1, .9), t("M41,35C33,26 24,15 15,8M42,33C36,24 28,15 20,9M39,37C29,30 20,20 15,12", .5),
            t("M18,61L30,49M23,62L33,51", .6), t(c, 1.2), t("M58,26L83,22M58,28L83,22", .9),
            f(ENCRE, "M51.500,24.500a1.700,1.700 0 1 0 3.400,0a1.700,1.700 0 1 0 -3.400,0Z")]

# Même ordre que les badges dans Mots.java
OISEAUX = [
    passereau("#8b9187", "#eadfc6", "#767c74", calotte="#2f352b", bavette="#2f352b", joue="#f6f0de"),            # mésange
    passereau("#6d6a60", "#c0603a", "#5a584f", calotte="#3b3b34", poitrine="#c0603a", bec="#d9a23c"),            # merle
    passereau("#e3b73f", "#ecc95c", "#3a3a33", calotte=None, masque=None, barres="#f6f0de", bec="#d98d4a", huppe=None),  # chardonneret
    passereau("#5f86a8", "#e9e4d6", "#4d7599", huppe="#5f86a8", joue="#f0ebdc", collier="#2f352b", barres="#f6f0de", bec="#3b3b34"),  # geai
    passereau("#b23a2e", "#c14b3a", "#97332a", huppe="#b23a2e", masque="#2f352b", bec="#d9783c"),               # cardinal
    hibou("#f7f2e4", "#fdfaf0", "#e3b73f", "#8d8a7c"),                                                          # harfang
    passereau("#7389a0", "#c98b56", "#64798f", calotte="#2f352b", sourcil="#f6f0de", bec="#3b3b34"),            # sittelle
    hibou("#a98356", "#c99e6c", "#e3b73f", "#4f3d28", True),                                                    # grand-duc
    colibri(),                                                                                                 # colibri
]
# calotte noire du chardonneret : seulement le front
OISEAUX[2].insert(-6, f("#2f352b", "M71,23C69,13 61,10 55,11C57,16 62,21 71,23Z"))
# L'oiseau de la cage : un merle-bleu de l'Est
HOTE = passereau("#5b83a6", "#eee6d3", "#4a7196", poitrine="#c77a4a", bec="#3b3b34")

def branche(chemin, n, taille, fruits, graine=0):
    """Feuilles alternes le long d'une courbe de Bézier, lavis légèrement décalé du trait."""
    p = chemin; s = []; feuilles = []; nerv = []; fr = []
    def pt(u): return tuple((1-u)**3*p[0][k] + 3*(1-u)**2*u*p[1][k] + 3*(1-u)*u*u*p[2][k] + u**3*p[3][k] for k in (0, 1))
    s.append(t("M%.1f,%.1fC%.1f,%.1f %.1f,%.1f %.1f,%.1f" % sum(p, ()), 1.5, "#5d4a35"))
    for i in range(n):
        u = (i + .6) / n; x, y = pt(u); x2, y2 = pt(min(1, u + .02)); a = math.atan2(y2 - y, x2 - x)
        cote = 1 if (i + graine) % 2 else -1
        b = a + cote * (.95 - .3 * u); L = taille * (1.05 - .45 * u); W = L * .3
        def q(l, w): return "%.1f,%.1f" % (x + l*math.cos(b) - w*math.sin(b), y + l*math.sin(b) + w*math.cos(b))
        d = "M%s C%s %s %s C%s %s %sZ" % (q(1, 0), q(L*.3, W*1.2), q(L*.75, W), q(L, 0), q(L*.75, -W), q(L*.3, -W*1.2), q(1, 0))
        feuilles.append((d, i)); nerv.append("M%s L%s" % (q(0, 0), q(L*.92, 0)))
        for k in (.3, .5, .7): nerv.append("M%s L%s M%s L%s" % (q(L*k, 0), q(L*(k+.13), W*.62), q(L*k, 0), q(L*(k+.13), -W*.62)))
        if i in fruits:
            c = a - cote * 1.0
            for r, da in ((6, -.35), (8, .15), (5.5, .6)):
                fx, fy = x + r*math.cos(c+da), y + r*math.sin(c+da); fr.append((x, y, fx, fy))
    for d, i in feuilles: s.append(f(["#7d9468", "#93a677", "#6b8560"][i % 3], d))
    s += [t("".join(d for d, _ in feuilles), .8), t("".join(nerv), .4)]
    for x, y, fx, fy in fr:
        R = "M%.1f,%.1fa2.3,2.3 0 1 0 4.6,0a2.3,2.3 0 1 0 -4.6,0Z" % (fx - 2.3, fy)
        s += [t("M%.1f,%.1fL%.1f,%.1f" % (x, y, fx, fy), .6), f("#8d2f3f", R), t(R, .7)]
    return s

GAUCHE = branche(((46, 118), (14, 124), (2, 92), (9, 58)), 9, 15, (1, 3, 5))
DROITE = branche(((60, 118), (92, 126), (104, 100), (96, 76)), 7, 14, (1, 3), 1)

def svg(formes, encre=None):
    o = ""
    for c, tr, e, d in formes:
        if c: o += '<path fill="%s" d="%s"/>' % (c, d)
        else: o += '<path fill="none" stroke="%s" stroke-width="%s" stroke-linecap="round" stroke-linejoin="round" d="%s"/>' % (tr, e, d)
    return o

def trait(formes):
    """Version non coloriée : le trait seul."""
    return svg([x for x in formes if x[1] == ENCRE])

def vecteur(nom, formes, w, h, avant="", dp=None):
    o = '<?xml version="1.0" encoding="utf-8"?>\n<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="%gdp" android:height="%gdp" android:viewportWidth="%g" android:viewportHeight="%g">\n' % (dp or w, (dp or w)*h/w, w, h)
    o += avant
    for c, tr, e, d in formes:
        o += '    <path android:pathData="%s" ' % d + ('android:fillColor="%s"' % c if c else 'android:strokeColor="%s" android:strokeWidth="%s" android:strokeLineCap="round" android:strokeLineJoin="round"' % (tr, e)) + ' />\n'
    if avant: o += "    </group>\n"
    open(os.path.join(ICI, "res/drawable", nom + ".xml"), "w").write(o + "</vector>\n")

def barreaux(n):
    r = []
    for i in range(n):
        x = 18 + 64 * (i + 1) / (n + 1)
        r.append("M%.2f,108L%.2f,58C%.2f,34 %.2f,22 50,16" % (x, x, x, 50 + (x - 50) * .55))
    return r

if __name__ == "__main__":
    vecteur("oiseau", HOTE, 84, 78)
    vecteur("feuillage", GAUCHE + DROITE, 110, 138)
    # icône : cage à cinq barreaux et son oiseau
    g = '    <group android:translateX="27.500" android:translateY="22.500" android:scaleX="0.53" android:scaleY="0.53">\n'
    def cage(e): return [t("M46,8a4,4 0 1 0 8,0a4,4 0 1 0 -8,0Z", e, e_c), t("M18,108L18,58C18,32 34,20 50,16C66,20 82,32 82,58L82,108", e*1.2, e_c)] + [t(b, e*.8, e_c) for b in barreaux(4)] + [t("M18,60Q50,66 82,60", e*.8, e_c), f(e_c, "M12,106L88,106L85,115L15,115Z")]
    e_c = ENCRE
    petit = []
    for c, tr, e, d in HOTE: petit.append((c, tr, e, d))
    o = "".join('            <path android:pathData="%s" %s />\n' % (d, 'android:fillColor="%s"' % c if c else 'android:strokeColor="%s" android:strokeWidth="%s"' % (tr, max(e, 1))) for c, tr, e, d in petit)
    vecteur("avant", cage(3.6), 108, 108, g + '        <group android:translateX="24" android:translateY="62" android:scaleX="0.6" android:scaleY="0.6">\n' + o + "        </group>\n", 108)
    e_c = "#ffffff"
    vecteur("notif", cage(9), 24, 24, '    <group android:translateX="1" android:translateY="1" android:scaleX="0.22" android:scaleY="0.19">\n', 24)
    js = "// Généré par dessins.py\nconst PLANCHES=" + json.dumps({
        "oiseaux": [[svg(o), trait(o)] for o in OISEAUX], "hote": svg(HOTE), "feuillage": svg(GAUCHE + DROITE)}, separators=(",", ":")) + ";\n"
    open(os.path.join(ICI, "assets/planches.js"), "w").write(js)

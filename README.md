<p align="center"><img src="docs/logo.png" alt="Rage of Copper" width="620"></p>

# Rage of Copper

Mod per **Minecraft 1.21.11** (Fabric) per giocare in singolo: infondi il rame nelle armi di ferro e d'oro e ogni colpo scarica elettricità. Fulmini disegnati a strati, onde d'urto e bagliori, niente particelle.

## Screenshot

| | |
|---|---|
| ![Infusione sull'altare ossidato](docs/screenshots/altare-infusione.jpg) | ![Arma infusa sopra l'altare](docs/screenshots/altare-finito.jpg) |
| Infusione sull'altare ossidato | L'arma infusa resta sopra l'altare |
| ![Ricarica nella bobina di Tesla](docs/screenshots/bobina-ricarica.jpg) | ![Fine della ricarica](docs/screenshots/bobina-scoppio.jpg) |
| Ricarica nella bobina di Tesla | Fine della ricarica |
| ![Colpo caricato della spada](docs/screenshots/spada-colpo.jpg) | ![Catene elettriche della spada](docs/screenshots/spada-catene.jpg) |
| Colpo caricato della spada | Catene elettriche e Lentezza |
| ![Campo elettrico della lancia](docs/screenshots/lancia-campo.jpg) | ![Fulmini del martello](docs/screenshots/martello-fulmini.jpg) |
| Campo elettrico della lancia | Fulmini del martello dall'alto |

## Installazione

1. Installa [Fabric Loader](https://fabricmc.net/use/) per Minecraft 1.21.11 (loader 0.20.1 o più recente).
2. Metti nella cartella `mods` il jar della mod (lo trovi nelle [Release](https://github.com/Lucytek/rage-of-copper/releases)) insieme a [Fabric API](https://modrinth.com/mod/fabric-api).
3. Serve Java 21.

## Come funziona

### Altare ossidato: l'infusione
Metti nella finestra dell'altare:
- l'arma al centro: spada, ascia o piccone di ferro o d'oro, lancia di ferro o d'oro, martello (mazza);
- 3 blocchi di **rame ossidato** nella fila in alto;
- 5 **blocchi di rame** negli altri posti.

Servono anche **12 livelli** di esperienza. Premi *Infondi*: l'arma sale sopra l'altare, i blocchi le girano intorno e si fondono, le rune si accendono e i parafulmini scoccano. Alla fine l'arma infusa è carica al massimo.

### Bobina di Tesla: la ricarica
Tasto destro con l'arma infusa per appoggiarla tra i due perni, poi tasto destro con un blocco di rame: il blocco cade sul piano, gli anelli si accendono dal basso e alla fine arriva lo scoppio.

| Blocco | Carica |
|---|---|
| Rame | 0%: brucia e basta |
| Rame esposto | 30% |
| Rame corroso | 75% |
| Rame ossidato | 100% |

A mano vuota riprendi l'arma.

### Rame e carica
- Ogni colpo a segno costa **1 lingotto di rame** dall'inventario e un po' di carica. I colpi a vuoto non costano niente.
- I colpi caricati costano **3 lingotti** (spada, ascia) o **5 lingotti** (lancia, martello).
- Senza rame l'arma fa solo 1 di danno. Con la carica a zero l'arma è spenta finché non la ricarichi.
- Carica: 780 per ferro e oro, 250 per il martello. L'oro fa il 30% di danno in più ma consuma 1,7 cariche a colpo.
- La barra azzurra sotto l'arma compare solo quando non è carica al massimo, come la durabilità.

### Le armi
- **Spada**: colpo caricato a mezzaluna, tre archi sul bersaglio, catene elettriche e Lentezza II per 3 secondi.
- **Ascia**: colpo caricato con scarica e contraccolpo di 3 blocchi, anche sui mob pesanti.
- **Piccone**: mina come il diamante. Scavando rocce e minerali di fila prende velocità fino alla *modalità veloce*; sui minerali a volte il drop è triplo (senza Fortuna).
- **Lancia**: tieni premuto, poi lascia: scatto in avanti, fulmine a danno doppio su chi trafiggi e un campo elettrico di 3 blocchi a terra che colpisce i nemici vicini.
- **Martello**: colpendo un mob dopo una caduta di almeno 3 blocchi evoca 7 fulmini veri (senza fuoco), 12 danni in tutto.

### Ricette (banco da lavoro)

**Altare ossidato**
```
rame ossidato cesellato | parafulmine          | rame ossidato cesellato
griglia di rame ossidata | rame ossidato        | griglia di rame ossidata
rame ossidato tagliato   | rame ossidato tagliato | rame ossidato tagliato
```

**Bobina di Tesla**
```
parafulmine     | lampada di rame      | parafulmine
lingotto di rame | blocco di redstone   | lingotto di rame
blocco di rame   | blocco di rame       | blocco di rame
```

## Compilare

```
./gradlew build
```
Il jar esce in `build/libs/`. Con `./gradlew runClient` parte un Minecraft di prova con la mod; `./gradlew runClientGameTest` lancia la prova automatica che fotografa effetti e blocchi in gioco.

La cartella `tools/` contiene gli script PowerShell che generano texture di carica, modelli delle armi, della bobina e dell'altare.

## Crediti

Creata da Lucytek.

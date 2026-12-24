<p align="center"><img src="docs/logo.png" alt="Rage of Copper" width="620"></p>

# Rage of Copper

Mod per **Minecraft 1.21.11** (Fabric) e **26.2** (Fabric e NeoForge): infondi il rame nelle armi di ferro e d'oro e ogni colpo scarica elettricità. Fulmini disegnati a strati, onde d'urto e bagliori, niente particelle.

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

Scegli il jar per il tuo Minecraft: armi, regole ed effetti sono gli stessi, ma i file non sono intercambiabili.

| Minecraft | Edizione | Cosa serve | File |
|---|---|---|---|
| 1.21.11 | [Fabric](https://github.com/Lucytek/rage-of-copper/releases/tag/v1.0.10) | Fabric Loader 0.20.1+, Fabric API, Java 21 | `rage-of-copper-1.0.10.jar` |
| 26.2 | [Fabric](https://github.com/Lucytek/rage-of-copper/releases/tag/v1.0.10-fabric-26.2) | Fabric Loader 0.20.1+, Fabric API, Java 25 | `rage-of-copper-fabric-26.2-1.0.10.jar` |
| 26.2 | [NeoForge](https://github.com/Lucytek/rage-of-copper/releases/tag/v1.0.10-neoforge) | NeoForge 26.2.0.95+, Java 25 | `rage-of-copper-neoforge-1.0.10.jar` |

1. Installa [Fabric Loader](https://fabricmc.net/use/) o [NeoForge](https://neoforged.net/) per la tua versione di Minecraft.
2. Metti il jar della mod nella cartella `mods`. Con Fabric aggiungi anche [Fabric API](https://modrinth.com/mod/fabric-api) per la stessa versione di Minecraft.

Questo ramo contiene il codice per Minecraft 1.21.11; quello per 26.2 è nei rami [`fabric-26.2`](https://github.com/Lucytek/rage-of-copper/tree/fabric-26.2) e [`neoforge-26.2`](https://github.com/Lucytek/rage-of-copper/tree/neoforge-26.2).

## Come funziona

### Altare ossidato: l'infusione
Metti nella finestra dell'altare:
- l'arma al centro: spada, ascia o piccone di ferro o d'oro, lancia di ferro o d'oro, martello (mazza);
- 3 blocchi di **rame ossidato** nella fila in alto;
- 5 **blocchi di rame** negli altri posti.

![Ricetta dell'arma infusa nella finestra dell'altare](docs/screenshots/altare-ricetta.png)

Servono anche **12 livelli** di esperienza. L'arma infusa compare a destra come in una crafting table: cliccaci sopra e l'arma sale sopra l'altare, i blocchi le girano intorno e si fondono, le rune si accendono e i parafulmini scoccano. Alla fine prendi l'arma infusa, carica al massimo, dallo stesso posto.

### Bobina di Tesla: la ricarica
Tasto destro con l'arma infusa per appoggiarla tra i due perni, poi tasto destro con un blocco di rame: il blocco cade sul piano e si smaterializza pezzo per pezzo, i frammenti volano dentro l'arma, gli anelli si accendono dal basso e alla fine arriva lo scoppio.

Altare e bobina occupano anche lo spazio sopra di sé (perni e aste escono dal blocco), quindi lì sopra non si può piazzare niente.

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
- **Armatura di rame**: se indossi anche un solo pezzo, le armi non consumano lingotti ma la durabilità dell'armatura (1 punto al posto di ogni lingotto). Con più pezzi addosso il costo si divide: paga ogni volta il pezzo più integro, così si consumano tutti in modo pari. Finita l'armatura, si torna ai lingotti.
- Senza rame l'arma fa solo 1 di danno. Con la carica a zero l'arma è spenta finché non la ricarichi.
- Carica: 780 per ferro e oro, 250 per il martello. L'oro fa il 30% di danno in più ma consuma 1,7 cariche a colpo.
- La barra azzurra sotto l'arma compare solo quando non è carica al massimo, come la durabilità.

### Le armi
- **Spada**: colpo caricato a mezzaluna, tre archi sul bersaglio, catene elettriche e Lentezza II per 3 secondi.
- **Ascia**: colpo caricato con scarica e contraccolpo di 3 blocchi, anche sui mob pesanti.
- **Piccone**: mina come il diamante. Scavando rocce e minerali di fila prende velocità fino alla *modalità veloce*, con le crepe dei blocchi azzurre come i fulmini; se smetti di scavare, la modalità veloce dura ancora 8 secondi. Sui minerali a volte il drop è triplo (senza Fortuna).
- **Lancia**: tieni premuto, poi lascia: scatto in avanti, fulmine a danno doppio su chi trafiggi e un campo elettrico di 3 blocchi attorno a te che colpisce i nemici vicini.
- **Martello**: colpendo un mob dopo una caduta di almeno 3 blocchi parte una breve scena vista di lato: salti col martello alzato, lo schiacci sul mob e cadono 4 fulmini (3 anche veri di Minecraft, senza fuoco), 12 danni in tutto. Poi torni alla tua visuale.

### Elettricità nell'acqua
Se usi un'arma infusa mentre sei in acqua, la scarica si propaga sulla superficie: onde e scariche a raggiera fino a **7 blocchi**. Tutti i mob in acqua in quel raggio prendono 1 danno, e anche tu.

### Nelle Trial Chamber
Altare ossidato e bobina di Tesla a volte si trovano già pronti nelle stanze delle Trial Chamber (le prigioni di rame), solo nelle zone del mondo generate dopo aver installato la mod.

### Ricette (banco da lavoro)

Compaiono nel libro delle ricette quando raccogli rame ossidato (altare) o un parafulmine (bobina). I blocchi di rame vanno bene anche cerati e i parafulmini di qualsiasi ossidazione.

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
Il jar esce in `build/libs/`. Con `./gradlew runClient` parte un Minecraft di prova con la mod; `./gradlew runClientGameTest` lancia la prova automatica che fotografa effetti e blocchi in gioco. `./gradlew runGameTest` prova ricette, infusioni e scossa in acqua senza aprire il gioco.

La cartella `tools/` contiene gli script PowerShell che generano texture di carica, modelli delle armi, della bobina e dell'altare.

### Com'è organizzato il codice

| Cartella o file | Ruolo |
|---|---|
| `src/main/.../item/` | Le armi infuse e le loro registrazioni |
| `src/main/.../logic/` | Regole di gioco: colpi (`HitLogic`), lancia, piccone (`Mining`), acqua, carica, effetti e suoni |
| `src/main/.../block/Altar*` | Altare ossidato: blocco, infusione, finestra |
| `src/main/.../block/TeslaCoilBlock`, `TeslaCoilBlockEntity` | Bobina di Tesla: blocco, ricarica e salvataggio |
| `src/main/.../block/CoilFuelBlock`, `CoilWeaponDisplay` | Parti visibili della bobina: il blocco di rame che si sbriciola e l'arma che galleggia |
| `src/main/.../world/` | Altare e bobina nelle Trial Chamber |
| `src/main/.../net/` | Pacchetti tra server e client |
| `src/client/` | Disegno di fulmini, crepe e bagliori, scena del martello, finestra dell'altare |
| `src/gametest/` | Prove automatiche: regole (`ProvaRegole`) e foto in gioco (`ProvaInGioco`) |

## Crediti

Sviluppata da [Lucytek](https://github.com/Lucytek).

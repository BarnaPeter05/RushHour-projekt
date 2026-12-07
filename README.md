# Rush Hour

Parancssoros Rush Hour (Zsúfolt csúcsforgalom) játék, Java 21 és Maven. A build- és kódstílus-beállítások a
Sudoku mintából származnak, a csomagszerkezet saját.

## Szabályok

- 6x6-os pálya, benne 2 vagy 3 mező hosszú járművek, vízszintesen vagy függőlegesen.
- A jármű csak a saját tengelye mentén csúszhat, más járművön nem mehet át.
- A piros autó (`X`) a 2. sorban áll. A cél: kivinni a pálya jobb oldali kijáratán.
- Egy lépés = egy jármű csúsztatása, tetszőleges számú mezővel. Kevesebb lépés = jobb helyezés.

## Indítás

```
mvn clean verify
java -jar target/rush-hour-1.0-SNAPSHOT-jar-with-dependencies.jar
```

## Szerkezet (`src/main/java`)

| Csomag | Tartalom |
|---|---|
| (gyökér) `Main` | belépési pont |
| `model` | `Position`, `Direction`, `Orientation`, `Vehicle`, `Board` (immutable + Builder), `Move`, `GamePhase`, `GameState` |
| `config` | `GameConfig` (Singleton) |
| `event`, `event.listener` | Observer: `GameEventPublisher`, listenerek |
| `businesslogic` | `BoardService` (szabályok), `LevelService`, `map.reader` / `map.parser` / `map.validation` (pályafájlok), `exception` |
| `command` | `Command`, `CommandRegistry`, `GameEngine` és a parancsok (`name`, `levels`, `load`, `versus`, `board`, `moves`, `move`, `save`, `resume`, `restart`, `menu`, `leaderboard`, `help`, `exit`) |
| `persistence` | `ScoreRepository`, `FileScoreRepository` (eredmények), `GameStore`, `FileGameStore` (mentett játékállás) |

Folyamatban lévő játék mentése: írd be a `save` parancsot. A `resume` paranccsal a menüből
folytathatod a legutóbb elmentett pályát, járműállást és lépésszámot. A mentés a
`rush-hour-save.properties` fájlba kerül a program indítási mappájában.

Player vs AI mód: a neved megadása után írd be a `versus` parancsot a nehézségek megjelenítéséhez,
majd válassz: `versus easy`, `versus medium` vagy `versus hard`. Az A autó a tiéd, a B autó az AI-é;
a pályafájl fejlécében `# target A RIGHT 2` és
`# target B LEFT 4` sorok írják le az autókat és kijárataikat (az utolsó szám a 0-tól indexelt sor
vagy oszlop). Te lépsz először, majd minden sikeres lépés után az AI egy szabályos lépést választ egy
véletlenszerűen kiválasztott járművel. A célautók csak a saját kijáratukon hagyhatják el a táblát.
A `restart` új versenyt indít ugyanazon a pályán, a `save` / `resume` pedig a verseny állását is megőrzi.

A JaCoCo kizárásai: `Main`, `model`, `config`, `event`. A 80%-ot a `businesslogic`, a `command` és a
`persistence` tesztjeinek kell hozniuk.
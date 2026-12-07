# Rush Hour NxM

Kétszemélyes, parancssoros, stratégiai csúszó-blokk táblajáték Java 21-ben (Maven projekt).
A humán játékos az **A**, a gépi játékos a **B** céljárművet irányítja; az nyer, aki a saját
céljárművét elsőként kicsúsztatja a tábláról a saját kijáratán keresztül.

## Fordítás és futtatás

```bash
mvn clean install
java -jar target/rush-hour-1.0.0-jar-with-dependencies.jar            # board.txt betöltése
java -jar target/rush-hour-1.0.0-jar-with-dependencies.jar palya.txt  # tetszőleges pályafájl
```

* Ha a megadott pályafájl nem létezik vagy hibás, a játék a beégetett 6x12-es alapértelmezett pályán indul.
* A high score adatbázis (H2) a munkakönyvtárban jön létre (`rushhour-db.mv.db`).
  Helye felülírható: `java -Drushhour.db=jdbc:h2:/utvonal/db -jar ...`
* A napló a `rushhour.log` fájlba kerül, hogy ne zavarja a konzolos játékot.
* Windows konzolon az ékezetekhez ajánlott előtte: `chcp 65001`.

## Játékszabályok

* A tábla NxM méretű (N sor, M oszlop); oszlopok: `a, b, c, ...`, sorok: `1, 2, 3, ...`.
* A járművek 1 dimenziósak, legalább 2 hosszúak, tájolásuk rögzített (vízszintes vagy függőleges).
* A humán játékos kezd. A soron lévő játékos **bármelyik** járművet mozgathatja (sajátját, ellenfeléét,
  semlegeset) a tengelye mentén, egy lépésben tetszőleges számú egybefüggő üres mezővel.
* A járművek nem ugorhatnak át egymáson, nem fedhetik át egymást és nem léphetnek le a pályáról –
  kivéve, ha a játékos a **saját** céljárművét a **saját** kijáratán át csúsztatja ki (szabad úton). Ez a győzelem.
* A gépi ellenfél véletlenszerűen választ egy figurát, és annak egy véletlen szabályos lépését;
  ha a figurának nincs lépése, újat választ.

## Parancsok

| Parancs | Leírás |
|---|---|
| `A r 2`, `C le`, `move G up 3` | csúsztatás: `<jármű> <irány> [lépés]` (alapértelmezés: 1 lépés) |
| irányok | `u/fel`, `d/le`, `l/bal`, `r/jobb` (angolul: `up/down/left/right`) |
| `moves A` | az A jármű lehetséges lépései |
| `show` | tábla kirajzolása |
| `save mentes.json` / `load mentes.json` | folyamatban lévő játék mentése / folytatása (JSON) |
| `export allas.txt` / `import allas.txt` | aktuális állás kiírása / pálya beolvasása szövegfájlból |
| `highscore` | ranglista (ki hány meccset nyert) |
| `help`, `quit` | súgó, kilépés |

Egy céljármű kivezetéséhez csúsztasd túl a tábla szélén, pl. `A r 12` (vagy nézd meg a `moves A` listát).

## Pályafájl formátum (`board.txt`)

```text
# megjegyzés
size 6 12          # sorok oszlopok
exit A RIGHT       # A (humán) kijárata
exit B LEFT        # B (gép) kijárata
turn HUMAN         # elhagyható
..C..DD...E.
..C...F...E.
AA..G.F.H...
....G..JH.BB
.KKK...J.L..
MM....NNNL..
```

`.` = üres mező, azonos betűk = egy jármű (egyenes, egybefüggő sávban, hossza ≥ 2).

## Projekt felépítése

```
src/main/java/hu/rushhour
├── Main.java                  belépési pont → GameFactory.create(...).start()
├── model/                     VO osztályok (immutable record-ok + Board)
│   Position, Direction, Orientation, Vehicle, Move, Board, GameState, BoardSnapshot, PlayerType, PlayerScore
├── logic/                     üzleti logika
│   Rules (lépésszabályok, győzelem), RandomAiPlayer, DefaultBoards
├── cli/                       parancsfeldolgozás és megjelenítés
│   CommandParser, Command, BoardRenderer, ConsoleUi
├── game/                      játékmenet
│   Game (start()), GameFactory, HighScoreFormatter
└── persistence/               fájlkezelés és adatbázis
    TextBoardFile (txt), JsonGameStore (JSON mentés), JdbcPlayerRepository (H2)
```

## Minőségbiztosítás

* **JUnit 5 + Mockito** egységtesztek (`mvn test`), a `Game` tesztjei mockolt `PlayerRepository`-t és
  szkriptelt konzolbemenetet használnak.
* **JaCoCo**: riport a `target/site/jacoco/index.html` fájlban; a `verify` fázis 80%-os sorlefedettséget
  ellenőriz az üzleti logikát tartalmazó osztályokra (a `model` VO csomag, a DTO-k és a `Main` kizárva).
* **Checkstyle**: a `checkstyle.xml` szabályai a `validate` fázisban futnak; a szabálysértések
  figyelmeztetésként jelennek meg a build kimenetében.

## Megjegyzések a specifikációhoz

* A leírás egyik pontja szerint bemeneti fájl hiányában „beégetett” pálya, egy másik szerint „üres pálya”
  indul. Üres pályán nincs céljármű, így nem lehetne játszani – ezért a beégetett alapértelmezett pálya indul.
* A győzelmeket mindkét félnél rögzíti (a gép „Számítógép” néven szerepel a ranglistán).
* Az ellenfél céljárművét lehet mozgatni, de kivezetni csak a saját céljárművet lehet.

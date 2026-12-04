#!/usr/bin/env python3
"""Membuat PDF di doc/. Data yang hanya diketahui kelompok ditulis sebagai [PLACEHOLDER]: isi lalu jalankan ulang."""
from pathlib import Path
from xml.sax.saxutils import escape

from pypdf import PdfReader
from reportlab.lib import colors
from reportlab.lib.pagesizes import A4, A5, landscape
from reportlab.lib.styles import ParagraphStyle
from reportlab.lib.utils import ImageReader
from reportlab.pdfbase import pdfmetrics
from reportlab.pdfbase.ttfonts import TTFont
from reportlab.pdfgen import canvas
from reportlab.platypus import Paragraph, Table, TableStyle

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "doc"
pdfmetrics.registerFont(TTFont("Pixel", str(ROOT / "assets/font/PixelifySans-Regular.ttf")))

FOREST = colors.HexColor("#27513B")
PAPER = colors.HexColor("#FFF4D7")
INK = colors.HexColor("#253629")
WOOD = colors.HexColor("#6B4226")
LEAF = colors.HexColor("#7EA850")
ALERT = colors.HexColor("#A8452E")

# ---- Data kelompok -------------------------------
GROUP = "Kelompok C"
ASSISTANT = "Rafael"
MEMBERS = [
    ("Muhammad Rizqi Azhar", "18225103", "F00, F05, F07", "Inisialisasi, validasi map, Normal Enemy, Draco, Green Garden."),
    ("Natasha Aurellia", "18225101", "F01, F09 core", "Player, input, command, dan transisi state permainan."),
    ("Banu Agil Triyanto", "18225109", "F02, F03, F04, F06", "Bomb, ledakan, block, dan power-up."),
    ("Herlambang Setiaji Prabowo", "18224113", "F08, F09 UI", "Skor, HUD, tampilan, integrasi, pengujian, dan dokumentasi."),
]

# (waktu, kegiatan, hasil). Sampai 3 Des disusun dari riwayat git repo tim.
HISTORY = {
    "Banu Agil Triyanto": [
        ("14 Nov 2026", "Menyiapkan repo dan konfigurasi awal", "README, Makefile, struktur package, dan file config tersedia"),
        ("17 Nov 2026", "Mengerjakan bomb, ledakan, block, dan power-up", "Class combat dibuat, dengan tes aturan block dan fuse"),
        ("3 Des 2026", "Sinkronisasi model bomb dan power-up", "Model combat di repo tim diperbarui"),
    ],
    "Natasha Aurellia": [
        ("17 Nov 2026", "Mengerjakan player, state, command, dan input", "Class Direction, GameState, GameCommand, Player, dan KeyBindings dibuat"),
        ("1 Des 2026", "Memperbaiki pengambilan power-up", "Method collect pada Player diperbarui"),
        ("3 Des 2026", "Menambah Entity, memperbaiki Player, dan merge", "Bagian core dan runtime digabung"),
    ],
    "Muhammad Rizqi Azhar": [
        ("16 Nov 2026", "Mulai mengerjakan map dan enemy", "Class tile, loader, validator map, dan kerangka Enemy dibuat"),
        ("19-21 Nov 2026", "Mengerjakan map dan enemy", "Map Green Garden, enemy patrol dan chase, serta Draco dibuat"),
        ("3 Des 2026", "Mengerjakan tools map dan enemy co-op", "Map editor, generator map dan rute, serta dukungan co-op ditambahkan"),
    ],
    "Herlambang Setiaji Prabowo": [
        ("1 Des 2026", "Mengerjakan engine, skor, dan tampilan", "GameEngine, skor, game loop, serta renderer terminal dan Swing ditambahkan"),
        ("1 Des 2026", "Menambah Map Maker, tes, dan build", "Map Maker, file tes, pom.xml, Makefile, dan README ditambahkan"),
        ("4 Des 2026", "Integrasi akhir kode", "Basis tubes-oop dan bagian repo tim disatukan; map acak dan efek suara tersambung"),
        ("4 Des 2026", "Pengujian", "make test (63 tes JUnit) dan make smoke (terminal) lulus"),
        ("4 Des 2026", "Menyusun dokumentasi", "README, buklet, class diagram, pembagian tugas, dan log activity dibuat"),
    ],
}


class Document:
    def __init__(self, name, size=A5, title="Nangor Blast"):
        self.path = OUT / name
        self.c = canvas.Canvas(str(self.path), pagesize=size, invariant=1)
        self.c.setTitle(title)
        self.w, self.h = size
        self.page = 0
        self.y = 0
        self.margin = 28

    def start(self, section, title):
        if self.page:
            self.c.showPage()
        self.page += 1
        c = self.c
        c.setFillColor(PAPER); c.rect(0, 0, self.w, self.h, fill=1, stroke=0)
        c.setFillColor(FOREST); c.rect(0, self.h - 62, self.w, 62, fill=1, stroke=0)
        c.setFillColor(LEAF); c.rect(0, self.h - 66, self.w, 4, fill=1, stroke=0)
        c.setFillColor(PAPER); c.setFont("Pixel", 20); c.drawString(self.margin, self.h - 42, title)
        c.setFont("Pixel", 9); c.drawString(self.margin, self.h - 18, "NANGOR BLAST / GREEN GARDEN")
        c.drawRightString(self.w - self.margin, self.h - 18, section)
        c.setFillColor(WOOD); c.rect(0, 0, self.w, 24, fill=1, stroke=0)
        c.setFillColor(PAPER); c.setFont("Pixel", 9); c.drawString(self.margin, 8, "IF2010 / " + GROUP)
        c.drawRightString(self.w - self.margin, 8, str(self.page))
        self.y = self.h - 82

    def _place(self, flowable, gap):
        _, height = flowable.wrapOn(self.c, self.w - 2 * self.margin, self.h)
        if self.y - height < 30:
            raise ValueError(f"{self.path.name}: halaman {self.page} kelebihan isi")
        flowable.drawOn(self.c, self.margin, self.y - height)
        self.y -= height + gap

    def para(self, text, size=9.5, gap=8, color=INK, font="Helvetica"):
        style = ParagraphStyle("p", fontName=font, fontSize=size, leading=size * 1.4, textColor=color)
        self._place(Paragraph(text, style), gap)

    def head(self, text):
        self.para(text, 13, 5, FOREST, "Pixel")

    def todo(self, text):
        self.para(escape(text), 9, 8, ALERT, "Helvetica-Oblique")

    def table(self, rows, widths, size=8, gap=10):
        style = ParagraphStyle("t", fontName="Helvetica", fontSize=size, leading=size * 1.3, textColor=INK)
        head = ParagraphStyle("th", parent=style, fontName="Helvetica-Bold", textColor=PAPER)
        data = [[Paragraph(cell, head if i == 0 else style) for cell in row] for i, row in enumerate(rows)]
        table = Table(data, colWidths=[(self.w - 2 * self.margin) * w for w in widths])
        table.setStyle(TableStyle([
            ("BACKGROUND", (0, 0), (-1, 0), FOREST), ("BACKGROUND", (0, 1), (-1, -1), colors.white),
            ("GRID", (0, 0), (-1, -1), 0.5, LEAF), ("VALIGN", (0, 0), (-1, -1), "TOP")]))
        self._place(table, gap)

    def image(self, name, height, gap=8):
        picture = ImageReader(str(OUT / "img" / name))
        iw, ih = picture.getSize()
        width = min(self.w - 2 * self.margin, height * iw / ih)
        height = width * ih / iw
        if self.y - height < 30:
            raise ValueError(f"{self.path.name}: gambar tidak muat di halaman {self.page}")
        self.c.drawImage(picture, (self.w - width) / 2, self.y - height, width, height)
        self.y -= height + gap

    def save(self, max_pages=None):
        self.c.save()
        pages = len(PdfReader(self.path).pages)
        if max_pages and pages > max_pages:
            raise ValueError(f"{self.path.name}: {pages} halaman, batas {max_pages}")
        print(f"{self.path.name}: {pages} halaman")


# ---- Class diagram --------------------------------------------------------
def box(c, x, y, w, name, lines=(), kind=""):
    """Kotak class dengan sudut kiri atas (x, y); mengembalikan tingginya."""
    h = 18 + (9 if kind else 0) + 9 * len(lines) + (5 if lines else 0)
    c.setFillColor(colors.white); c.setStrokeColor(FOREST); c.setLineWidth(0.8)
    c.rect(x, y - h, w, h, fill=1, stroke=1)
    top = y - 8
    if kind:
        c.setFillColor(WOOD); c.setFont("Helvetica-Oblique", 6.5); c.drawCentredString(x + w / 2, top, kind)
        top -= 9
    c.setFillColor(INK); c.setFont("Helvetica-Bold", 8); c.drawCentredString(x + w / 2, top - 3, name)
    if lines:
        c.line(x, top - 8, x + w, top - 8)
        c.setFont("Helvetica", 6.8)
        for i, line in enumerate(lines):
            c.drawString(x + 4, top - 17 - 9 * i, line)
    return h


def tree(c, x, y, parent, children, width=96, indent=22, space=6):
    """Pohon turunan menurun; panah segitiga kosong menunjuk induk. Mengembalikan y paling bawah."""
    name, lines, kind = parent
    bottom = y - box(c, x, y, width + indent, name, lines, kind)
    trunk = x + 9
    cursor = bottom - space
    last = cursor
    for child, child_lines, child_kind in children:
        h = box(c, x + indent, cursor, width, child, child_lines, child_kind)
        last = cursor - 9
        c.setStrokeColor(FOREST); c.line(trunk, last, x + indent, last)
        cursor -= h + space
    c.line(trunk, bottom - 6, trunk, last)
    head = c.beginPath(); head.moveTo(trunk, bottom); head.lineTo(trunk - 4, bottom - 6)
    head.lineTo(trunk + 4, bottom - 6); head.close()
    c.setFillColor(colors.white); c.drawPath(head, fill=1, stroke=1)
    return cursor


def entities(c, x, y):
    left = tree(c, x, y, ("Entity", ["id, position", "moveTo()"], "abstract"), [
        ("Player", ["lives, capacity, range", "collect(), loseLife()"], ""),
        ("Explosion", ["tiles, damaged ids"], ""),
        ("Enemy", ["health, update(now)", "vulnerable(), strike()"], "abstract"),
        ("Bomb", ["owner, range, due(now)"], "abstract")], width=128)
    right = x + 178
    a = tree(c, right, y, ("Enemy", [], "abstract"), [("NormalEnemy", [], ""), ("Draco", ["stage: BossStage"], "")])
    b = tree(c, right, a - 8, ("Bomb", [], "abstract"), [("TimedBomb", [], "abstract"), ("RemoteBomb", [], "")])
    d = tree(c, right, b - 8, ("TimedBomb", [], "abstract"), [("NormalBomb", ["fuse 3 s"], ""), ("PumpedBomb", ["fuse 4,5 s"], "")])
    return min(left, d)


def engine(c, x, y):
    h = box(c, x, y, 150, "GameEngine", ["ReentrantLock", "accept(), snapshot()", "pulseWorld(), pulseEnemies()"], "fasad")
    box(c, x + 190, y, 150, "GameState", ["handle(action, flow)"], "enum / State")
    box(c, x + 190, y - 46, 150, "GameCommand", ["Move, Select, BombAction, Action"], "interface / Command")
    row = y - h - 30
    s = box(c, x, row, 150, "Session", ["satu permainan", "tickWorld(), tickEnemies()"])
    box(c, x + 190, row, 150, "World", ["players, blocks, powerUps", "EntityStore<Enemy/Bomb/...>"])
    c.setStrokeColor(FOREST); c.line(x + 75, y - h, x + 75, row); c.line(x + 150, row - 20, x + 190, row - 20)
    c.line(x + 150, y - 20, x + 190, y - 20)
    row -= s + 30
    c.line(x + 75, row + 30, x + 75, row)
    box(c, x, row, 150, "rules.*", ["PlayerActions, BombSystem", "ExplosionSystem, DamageSystem", "RespawnService, PickupService", "GameRules, EnemyEnvironment", "PvpRules, PowerUpSpawner, PowerUpPool"])
    box(c, x + 190, row, 150, "map.*", ["MapDefinition, MapLoader", "Pathfinder, Position, Block", "generator.RandomMapGenerator", "generator.Difficulty"])
    return row - 84


def behaviour(c, x, y):
    a = tree(c, x, y, ("MovementStrategy", ["next(self, context)"], "interface / Strategy"),
             [("PatrolStrategy", [], ""), ("ChaseStrategy", [], "")], width=118)
    b = tree(c, x + 180, y, ("BossStage", ["update(), vulnerable()"], "abstract / State"),
             [("Waiting", [], ""), ("Warning", [], ""), ("Active", [], ""), ("Cooldown", [], "")], width=112)
    c2 = tree(c, x, a - 14, ("EnemyContext", ["hurt(), pathStep()"], "interface"),
              [("BossContext", [], "interface")], width=118)
    low = min(b, c2) - 10
    d = tree(c, x, low, ("Consumer<GameEvent>", ["didaftarkan ke EventBus<E>"], "interface / Observer"),
             [("EventLogger", [], ""), ("HighScoreRecorder", ["thread score-io"], ""), ("SoundPlayer", ["thread audio"], "")], width=118)
    e = tree(c, x + 180, low, ("Renderer", ["render(GameSnapshot)"], "interface"),
             [("TerminalRenderer", [], ""), ("SwingRenderer", [], "")], width=112)
    return min(d, e)


def diagram_page(d, section, title, drawing, note):
    d.start(section, title)
    d.para(note, 8.5, 8)
    c = d.c
    scale = (d.w - 2 * d.margin) / 340
    c.saveState(); c.translate(d.margin, d.y); c.scale(scale, scale)
    low = drawing(c, 0, 0)
    c.restoreState()
    if d.y + low * scale < 24:
        raise ValueError(f"Diagram terlalu tinggi: {title}")


NOTES = [
    ("DOMAIN", "Class diagram: objek", entities, "Semua objek di grid menurunkan <b>Entity</b>. Segitiga menunjuk class induk."),
    ("ENGINE", "Class diagram: engine", engine, "<b>GameEngine</b> mengatur state, waktu, dan lock. Aturan permainan tinggal di paket <b>rules</b>."),
    ("PERILAKU", "Class diagram: perilaku", behaviour, "Perilaku yang bisa diganti dipisahkan lewat interface dan class abstrak."),
]


# ---- Dokumen --------------------------------------------------------------
def booklet():
    d = Document("buklet.pdf", title="Buklet Nangor Blast")
    d.start("COVER", "Nangor Blast")
    d.image("menu.png", 250, 12)
    d.para("Green Garden / Map A", 18, 8, FOREST, "Pixel")
    d.para(f"{GROUP}", 11, 8, font="Helvetica-Bold")
    d.table([["Nama", "NIM"]] + [[m[0], m[1]] for m in MEMBERS], [0.68, 0.32], 9)
    d.para("Asisten: " + ASSISTANT, 9)

    d.start("MANUAL", "Mulai bermain")
    d.para("Kebutuhan: <b>JDK 17+</b> dan <b>Maven 3.9</b>. Dari folder proyek:")
    d.table([["Perintah", "Fungsi"], ["make build", "membuat target/nangor-blast.jar"], ["make test", "menjalankan tes JUnit"],
             ["make run", "mode terminal (JLine)"], ["make gui", "mode GUI (Swing)"], ["make pvp", "mode terminal PvP"], ["make web", "menyiapkan edisi browser"]], [0.35, 0.65])
    d.head("Opsi")
    d.para("--gui, --plain, --coop atau --pvp, --mute, --map FILE, --random mudah|normal|sulit, --config DIR, --scores FILE, --seed N")
    d.head("Menu terminal")
    d.para("1 mulai, 2 cara bermain, 3 keluar, C co-op, V PvP (tidak bisa aktif bersamaan), G ganti map, S suara.")
    d.head("Kontrol")
    d.table([["Aksi", "Pemain 1", "Pemain 2"], ["Gerak", "WASD (di terminal sendirian: juga panah)", "panah"],
             ["Pasang bomb", "Spasi", "Enter"], ["Jenis bomb", "1, 2 atau E, 3", "J, K, L"], ["Detonasi remote", "Q", "/"],
             ["Perisai", "V (terminal), Shift (GUI)", "C (terminal), Ctrl (GUI)"], ["Jeda", "P (GUI juga Escape)", ""],
             ["Suara", "S di menu terminal, M di GUI", ""]], [0.25, 0.45, 0.30])
    d.para("Saat jeda di terminal: P lanjut, R restart, M menu, Q keluar. Di GUI pakai tombol pada panel jeda.")

    d.start("GAMEPLAY", "Jalan permainan")
    d.image("arena.png", 270)
    d.para("Kamu adalah Deeper. Hancurkan peti, kumpulkan power-up, kalahkan <b>lima Normal Enemy</b> dan <b>Draco</b>, lalu masuk pintu keluar sebelum <b>300 detik</b> habis.")
    d.para("Mulai dengan 3 nyawa, 1 bomb, jangkauan 1. Kena damage berarti respawn di tile kosong terdekat dari titik awal, kebal 1,5 detik. Nyawa atau waktu habis: LOSE.")
    d.para("Layar: menu, petunjuk, bermain, jeda (semua timer beku), WIN, LOSE. Lima skor terbaik disimpan di config/highscores.txt.")

    d.start("COMBAT", "Bomb, block, item")
    d.table([["Bomb", "Fuse", "Keterangan"], ["Normal", "3 s", "jangkauan player, damage boss 1"],
             ["Pumped", "4,5 s", "jangkauan +2 (maks 7), damage boss 2, menembus R"],
             ["Remote", "manual", "perlu power-up r; Q meledakkan semua milikmu"]], [0.2, 0.15, 0.65])
    d.para("Ledakan berlangsung 0,5 detik ke empat arah dan memicu bomb lain (chain reaction). Setiap aktivasi melukai satu target paling banyak sekali.")
    d.table([["Block", "Dihancurkan oleh"], ["# Indestructible", "tidak ada"], ["D Destructible", "semua bomb; 30% menjatuhkan power-up"], ["R Reinforced", "hanya Pumped"]], [0.35, 0.65])
    d.table([["Power-up", "Efek (bertahan setelah respawn)"], ["+ Bomb Up", "kapasitas, maksimal 3"], ["f Fire Up", "jangkauan, maksimal 5"],
             ["s Speed Up", "kecepatan +50%, maksimal +100%"], ["r Remote", "membuka Remote Bomb; satu dijamin ada di map"], ["h Heart", "nyawa, maksimal 5"]], [0.3, 0.7])
    d.para("Hanya power-up yang masih berguna yang bisa muncul: yang sudah maksimal untuk semua pemain tidak muncul lagi, Remote paling banyak sekali per ronde, dan pada akhirnya hanya Heart.", 8.5)
    d.head("Skor")
    d.para("100 per Normal Enemy, 500 untuk Draco. Hanya saat WIN: +100 per nyawa tersisa dan +10 per detik tersisa.")

    d.start("MUSUH", "Enemy dan Draco")
    d.para("Normal Enemy bergerak tiap 0,7 detik. Tipe <b>patrol</b> bolak-balik di rute. Tipe <b>chase</b> mengejar lewat jalur terpendek bila kamu berjarak 3 tile atau kurang, lalu kembali ke rute.")
    d.para("<b>Draco</b> punya 8 HP; fase 2 saat HP 4 atau kurang. Tiap serangan: peringatan 1 detik (!), serangan (^), cooldown 5 detik. Pola yang sama tidak dipilih dua kali berturut-turut bila ada pilihan lain.")
    d.table([["Serangan", "Fase 1", "Fase 2", "Membuka rentan"], ["Fire Breath", "garis, 1 s", "0,5 s", "ya"],
             ["Swoop", "menerjang, 1 s", "0,5 s", "ya"], ["Bite", "jarak 1, 0,75 s", "jarak 2", "tidak"],
             ["Wing Gust", "radius 1, 1 s", "radius 2", "tidak"]], [0.28, 0.28, 0.2, 0.24])
    d.para("Draco hanya bisa dilukai pada <b>4 detik pertama</b> cooldown setelah Fire Breath atau Swoop. Pancing, menghindar, lalu pasang bomb.", color=FOREST)

    d.start("BONUS", "Lebih dari wajib")
    d.table([["Bonus", "Isi"], ["B01 GUI", "Swing dengan intro, menu, HUD, sprite, partikel; model-view-controller"],
             ["B02 Bomb Kick", "selalu aktif; tendang bomb; meluncur sampai terhalang; fuse tetap"],
             ["B03 Map Maker", "edit, urungkan, validasi, simpan/muat, pakai, dan map acak"],
             ["B04 Co-op", "dua pemain; nyawa dan bomb personal; power-up hanya untuk pengambil; skor dan timer bersama; boleh bertumpuk"],
             ["B05 Pattern", "Strategy, Factory Method, Command, State, Observer (+ Memento)"],
             ["Kreativitas", "mode PvP, perisai aktif, map acak 3 tingkat, efek suara sintesis, high score, edisi browser"]], [0.25, 0.75])
    d.para("<b>Mode PvP</b> (--pvp, V di menu terminal, atau checkbox di GUI): dua pemain di arena tanpa enemy. Pemain terakhir yang hidup menang. Kena damage tidak respawn, langsung kebal. Kapasitas bomb 3; power-up muncul acak tiap 5-8 detik (maks 3, tanpa Bomb Up); perisai cooldown 18 s, dipangkas saat menahan ledakan (Normal 3 s, Pumped 1 s, Remote 0); Normal Bomb yang ditendang meledak saat mencapai lawan.", 9)
    d.image("editor.png", 200)
    d.para("Map acak tersedia di Map Maker, menu terminal (G), dan opsi --random. Seed yang sama menghasilkan map yang sama.", 9)

    d.start("TIM", "Peran dan tugas")
    d.table([["Anggota", "Fitur", "Tanggung jawab"]] + [[m[0], m[2], m[3]] for m in MEMBERS], [0.3, 0.2, 0.5])
    d.para("Pada 4 Desember, Herlambang mengerjakan integrasi akhir, pengujian, dan dokumentasi.")

    for section, title, drawing, note in NOTES:
        diagram_page(d, section, title, drawing, note)

    d.start("PATTERN", "Design pattern")
    d.table([["Pattern", "Di mana", "Kenapa"],
             ["Strategy", "MovementStrategy, Patrol/Chase", "perilaku gerak bisa diganti tanpa mengubah NormalEnemy"],
             ["Factory Method", "BombType.create()", "tiap jenis membuat subclass Bomb yang tepat"],
             ["Command", "GameCommand", "input terminal dan GUI memakai aksi yang sama"],
             ["State", "GameState, BossStage", "aturan transisi menu dan fase boss tinggal di state-nya"],
             ["Observer", "EventBus, GameEvent", "log, high score, dan suara tidak dikenal oleh aturan game"],
             ["Memento", "MapDraft.Memento", "urungkan di Map Maker"]], [0.22, 0.33, 0.45])
    d.head("SOLID")
    d.para("<b>SRP</b>: tiap class di rules menangani satu aturan. <b>OCP</b>: enemy atau pendengar event baru cukup menambah class. <b>LSP</b>: semua Bomb dipakai lewat due(now). <b>ISP dan DIP</b>: enemy hanya melihat EnemyContext atau BossContext; engine menerima NanoClock.")
    d.head("Konsep OOP wajib")
    d.table([["Konsep", "Contoh"], ["Inheritance", "Entity, Bomb, TimedBomb, NormalBomb"], ["Abstract / interface", "Enemy, Bomb, MovementStrategy, Renderer"],
             ["Polymorphism", "Enemy.update(), Bomb.due(), AttackPattern.area()"], ["Generics", "EntityStore&lt;T&gt;, EventBus&lt;E&gt;, CommandQueue&lt;T&gt;"],
             ["Exceptions", "MapValidationException"], ["Collections", "peta block, antrean BFS dan chain reaction"],
             ["Concurrency", "thread terpisah, ReentrantLock, snapshot immutable"]], [0.35, 0.65])

    d.start("PARALEL", "Proses paralel")
    d.table([["Thread", "Tugas"], ["input-reader", "membaca keyboard (terminal)"], ["player-action / EDT", "mengeksekusi perintah pemain"],
             ["enemy-loop", "enemy dan Draco"], ["bomb-map-loop", "waktu, fuse, ledakan, damage"], ["renderer / EDT", "menggambar snapshot"],
             ["score-io", "menyimpan high score"], ["audio", "memutar efek suara"]], [0.35, 0.65])
    d.para("Satu ReentrantLock pada GameEngine melindungi state. Renderer hanya membaca GameSnapshot immutable. Pendengar event dipanggil saat lock dipegang, jadi pekerjaan lambat (disk, suara) dipindah ke thread sendiri.")
    d.head("Pengujian")
    d.para("make test menjalankan tes JUnit: aturan player dan bomb, Draco, validasi map, skor, alur game, bonus, thread paralel, terminal, GUI headless, suara, map acak (600 seed), dan satu campaign sampai menang. make smoke menguji keyboard nyata pada pseudo-terminal.")

    d.start("CERITA", "Proses pengembangan")
    d.table([["Waktu", "Yang terjadi"],
             ["9 Nov", "implementasi awal Map A di repo tubes-oop"],
             ["14-17 Nov", "Milestone 1: branch per fitur di repo tim; combat, command, state, player"],
             ["16-21 Nov", "tile, map, dan enemy"],
             ["30 Nov - 3 Des", "GUI, bonus, MVC, dan web di tubes-oop; engine, skor, UI, Map Maker, generator di repo tim"],
             ["4 Des", "integrasi akhir oleh Herlambang: satu basis kode dengan paket baru, tes JUnit, thread paralel, JLine, suara, map acak, dokumentasi"]], [0.25, 0.75])

    d.start("PERUBAHAN", "Rancangan vs hasil")
    d.table([["Rancangan awal (Milestone 1)", "Hasil akhir", "Alasan"],
             ["Tiap anggota membangun bagiannya di branch fitur", "Basis dari tubes-oop, ditambah bagian repo tim", "penggabungan branch belum bisa dikompilasi (tercatat di README M1)"],
             ["Package core datar", "core dibagi: map, entity, bomb, enemy, world, rules, event, score", "mengurangi class serba bisa"],
             ["Satu game loop", "loop enemy, bomb/map, renderer, dan input terpisah", "memenuhi proses paralel F09.3"],
             ["Kompilasi dengan javac", "Maven, JUnit, JLine, SLF4J", "tes, input real-time, dan logging"]], [0.34, 0.33, 0.33], 8)
    d.save(max_pages=15)


def class_diagram():
    d = Document("class-diagram.pdf", A4, "Class diagram Nangor Blast")
    for section, title, drawing, note in NOTES:
        diagram_page(d, section, title, drawing, note)
    d.save()


def assignments():
    d = Document("pembagian-tugas.pdf", A4, "Pembagian tugas")
    d.start("TIM", "Pembagian tugas")
    d.para(f"{GROUP}. Asisten: {ASSISTANT}", 11, 12)
    d.table([["Anggota / NIM", "Fitur", "Tanggung jawab"]] + [[f"{m[0]} / {m[1]}", m[2], m[3]] for m in MEMBERS], [0.32, 0.18, 0.5], 10)
    d.save()


def activity():
    d = Document("log-activity.pdf", A4, "Log activity")
    nim = {m[0]: m[1] for m in MEMBERS}
    d.start("MILESTONE 2", "Log activity")
    d.para(f"{GROUP}. Asisten: {ASSISTANT}", 11, 12)
    for name, rows in HISTORY.items():
        # Helvetica: angka 5 pada font pixel mirip huruf S.
        d.para(f"{name} / {nim[name]}", 11, 5, FOREST, "Helvetica-Bold")
        d.table([["Waktu", "Kegiatan", "Hasil"]] + [list(row) for row in rows], [0.17, 0.38, 0.45], 9)
    d.save(max_pages=1)


if __name__ == "__main__":
    booklet(); class_diagram(); assignments(); activity()

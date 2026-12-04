# Folder doc

| File | Isi |
|---|---|
| `buklet.pdf` | buklet A5, 14 halaman |
| `class-diagram.pdf`, `class-diagram.mmd` | struktur objek (ringkas dan sumber Mermaid) |
| `pembagian-tugas.pdf` | pembagian tugas |
| `log-activity.pdf` | log activity 1 halaman, disusun dari riwayat git |
| `testing.md` | hasil pengujian |
| `img/` | screenshot GUI yang dipakai buklet |

## Mengubah isi PDF
Data kelompok (`GROUP`, `ASSISTANT`, `MEMBERS`) dan isi log activity (`HISTORY`) ada di
`scripts/build_docs.py`. NIM di semua PDF diambil dari `MEMBERS`. Setelah mengubah, buat ulang:

    python3 -m venv .venv
    .venv/bin/pip install -r scripts/requirements-docs.txt
    make docs PYTHON=.venv/bin/python

Skrip menolak bila buklet lebih dari 15 halaman atau log activity lebih dari 1 halaman.

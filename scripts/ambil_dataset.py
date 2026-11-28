#!/usr/bin/env python3
"""Ambil produk nyata Indonesia dari Open Food Facts, lengkapi harga/stok simulasi.

Sumber data produk: Open Food Facts (world.openfoodfacts.org), lisensi ODbL.
Harga beli, harga jual, dan stok TIDAK ada di sumber -> dibangkitkan deterministik
dari kategori produk, jadi bukan data nyata toko mana pun.
"""
import csv
import json
import time
import random
import urllib.request
from pathlib import Path

OUT = Path(__file__).resolve().parent.parent / "dataset" / "produk.csv"
UA = {"User-Agent": "minimarket-lab/1.0 (latihan java swing)"}

# kategori OFF (bahasa Inggris) -> kategori minimarket Indonesia
PETA = [
    ("water", "MINUMAN"),
    ("tea", "MINUMAN"),
    ("coffee", "MINUMAN"),
    ("juice", "MINUMAN"),
    ("soda", "MINUMAN"),
    ("milk", "MINUMAN"),
    ("yogurt", "MINUMAN"),
    ("snack", "MAKANAN RINGAN"),
    ("chip", "MAKANAN RINGAN"),
    ("biscuit", "MAKANAN RINGAN"),
    ("cookie", "MAKANAN RINGAN"),
    ("candy", "MAKANAN RINGAN"),
    ("chocolate", "MAKANAN RINGAN"),
    ("wafer", "MAKANAN RINGAN"),
    ("noodle", "MAKANAN INSTAN"),
    ("instant", "MAKANAN INSTAN"),
    ("soup", "MAKANAN INSTAN"),
    ("rice", "BERAS"),
    ("flour", "TEPUNG"),
    ("sugar", "GULA"),
    ("oil", "MINYAK"),
    ("sauce", "BUMBU"),
    ("spice", "BUMBU"),
    ("seasoning", "BUMBU"),
    ("salt", "BUMBU"),
    ("soy", "BUMBU"),
    ("detergent", "KEBERSIHAN"),
    ("soap", "KEBERSIHAN"),
    ("shampoo", "KEBERSIHAN"),
    ("toothpaste", "KEBERSIHAN"),
    ("cleaner", "KEBERSIHAN"),
    ("diaper", "KEBERSIHAN"),
    ("tissue", "KEBERSIHAN"),
]

# harga dasar (Rp) per kategori: (beli, jual)
HARGA = {
    "MINUMAN": (3500, 5000),
    "MAKANAN RINGAN": (6500, 9500),
    "MAKANAN INSTAN": (2500, 3500),
    "BERAS": (58000, 68000),
    "TEPUNG": (11000, 14000),
    "GULA": (14000, 17000),
    "MINYAK": (16000, 19500),
    "BUMBU": (4000, 6000),
    "KEBERSIHAN": (12000, 16500),
}
SATUAN = {
    "MINUMAN": ["pcs", "botol", "dus"],
    "MAKANAN RINGAN": ["pcs", "bungkus"],
    "MAKANAN INSTAN": ["pcs", "bungkus"],
    "BERAS": ["karung", "sak"],
    "TEPUNG": ["kg", "pcs"],
    "GULA": ["kg", "pcs"],
    "MINYAK": ["pouch", "botol"],
    "BUMBU": ["pcs", "sachet"],
    "KEBERSIHAN": ["pcs", "botol"],
}


def kategori_off(teks: str) -> str:
    t = (teks or "").lower()
    for kunci, kat in PETA:
        if kunci in t:
            return kat
    return ""


# Item rumah tangga: Open Food Facts hanya memuat produk pangan, jadi barang
# non-pangan minimarket dilengkapi manual dengan harga pasaran warung (Rp).
SUPLAI = [
    ("8999999000011", "SABUN MANDI LIFEBUOY 110 G", "KEBERSIHAN", "pcs", 4200, 5500, 96),
    ("8999999000028", "SABUN CAIR DETTOL 250 ML", "KEBERSIHAN", "botol", 18500, 23500, 48),
    ("8999999000035", "SHAMPOO CLEAR 170 ML", "KEBERSIHAN", "botol", 21000, 26500, 40),
    ("8999999000042", "PASTA GIGI PEPSODENT 190 G", "KEBERSIHAN", "pcs", 12500, 16000, 62),
    ("8999999000059", "DETERGEN RINSO 800 G", "KEBERSIHAN", "pcs", 19500, 24500, 55),
    ("8999999000066", "SABUN CUCI PIRING SUNLIGHT 400 ML", "KEBERSIHAN", "botol", 9800, 13000, 70),
    ("8999999000073", "PEMBERSIH LANTAI WIPOL 800 ML", "KEBERSIHAN", "botol", 14500, 18500, 44),
    ("8999999000080", "TISSUE PASEO 250 LEMBAR", "KEBERSIHAN", "pcs", 11000, 14500, 58),
    ("8999999000097", "POPOK MAMY POKO M 20", "KEBERSIHAN", "pack", 42000, 52000, 24),
    ("8999999000103", "SABUN MANDI LIFEBUOY 75 G", "KEBERSIHAN", "pcs", 3100, 4000, 120),
    ("8999999000110", "DETERGEN DAIA 1 KG", "KEBERSIHAN", "pcs", 22000, 27500, 36),
    ("8999999000127", "PEMUTIH BAYCLIN 500 ML", "KEBERSIHAN", "botol", 8500, 11000, 42),
    ("8999999000134", "MINYAK GORENG BIMOLI 2 L", "MINYAK", "pouch", 34500, 39500, 64),
    ("8999999000141", "MINYAK GORENG SANIA 1 L", "MINYAK", "pouch", 17500, 21000, 78),
    ("8999999000158", "MINYAK GORENG FORTUNE 2 L", "MINYAK", "pouch", 35000, 40500, 52),
    ("8999999000165", "MINYAK GORENG SEDAP 1 L", "MINYAK", "pouch", 17000, 20500, 60),
    ("8999999000172", "TEPUNG TERIGU SEGITIGA BIRU 1 KG", "TEPUNG", "kg", 11500, 14000, 88),
    ("8999999000189", "TEPUNG TERIGU CAKRA KEMBAR 1 KG", "TEPUNG", "kg", 11000, 13500, 74),
    ("8999999000196", "TEPUNG BUMBU SASA 210 G", "TEPUNG", "pcs", 5500, 7500, 90),
    ("8999999000202", "GULA PASIR GULAKU 1 KG", "GULA", "kg", 15500, 18500, 100),
    ("8999999000219", "GULA PASIR PREMIUM 500 G", "GULA", "pcs", 8500, 10500, 84),
    ("8999999000226", "BERAS PANDAN WANGI 5 KG", "BERAS", "karung", 68000, 78000, 30),
    ("8999999000233", "BERAS RAMOS 5 KG", "BERAS", "karung", 62000, 72000, 28),
    ("8999999000240", "BERAS SETRA PREMIUM 10 KG", "BERAS", "karung", 128000, 145000, 18),
    ("8999999000257", "TELUR AYAM NEGERI 1 KG", "SEMBAKO", "kg", 26000, 31000, 40),
    ("8999999000264", "GARAM DAPUR REFINA 250 G", "BUMBU", "pcs", 2500, 3500, 110),
    ("8999999000271", "KECAP MANIS BANGO 520 ML", "BUMBU", "botol", 19500, 24000, 46),
    ("8999999000288", "SAUS SAMBAL ABC 335 ML", "BUMBU", "botol", 14500, 18500, 50),
    ("8999999000295", "ROTI TAWAR SARI ROTI 10 LEMBAR", "MAKANAN RINGAN", "pcs", 13500, 17000, 34),
    ("8999999000301", "KOPI KAPAL API 165 G", "MINUMAN", "pcs", 14500, 18000, 66),
]

def _get(url: str, coba: int = 6) -> dict:
    last = None
    for i in range(coba):
        try:
            req = urllib.request.Request(url, headers=UA)
            with urllib.request.urlopen(req, timeout=90) as r:
                return json.load(r)
        except Exception as e:  # 503/timeout: tunggu lalu ulang
            last = e
            time.sleep(5 + 5 * i)
    raise RuntimeError(f"gagal ambil {url}: {last}")


def ambil() -> list[dict]:
    hasil: dict[str, dict] = {}
    for page in range(1, 21):
        if len(hasil) >= 150:
            break
        url = (
            "https://world.openfoodfacts.org/api/v2/search"
            "?countries_tags_en=indonesia"
            "&fields=code,product_name,brands,categories,quantity"
            f"&page_size=50&page={page}"
        )
        cache = OUT.parent / ".cache" / f"page-{page}.json"
        try:
            if cache.exists():
                data = json.loads(cache.read_text(encoding="utf-8"))
            else:
                data = _get(url)
                cache.parent.mkdir(parents=True, exist_ok=True)
                cache.write_text(json.dumps(data), encoding="utf-8")
                time.sleep(2.5)  # sopan ke server publik
        except Exception as e:
            print(f"  lewat page {page}: {e}")
            continue
        for p in data.get("products", []):
            kode = (p.get("code") or "").strip()
            nama = (p.get("product_name") or "").strip()
            if not kode.isdigit() or not (8 <= len(kode) <= 14):
                continue
            if len(nama) < 3:
                continue
            kat = kategori_off(p.get("categories"))
            if not kat:
                continue
            nama = " ".join(nama.split()).upper()
            if len(nama) > 46:
                nama = nama[:46].rsplit(" ", 1)[0]
            if kode in hasil:
                continue
            hasil[kode] = {"kode": kode, "nama": nama, "kategori": kat}
        if len(hasil) >= 400:
            break
    return list(hasil.values())


def lengkapi(rows: list[dict]) -> list[dict]:
    rnd = random.Random(20261118)
    out = []
    for r in rows:
        beli, jual = HARGA[r["kategori"]]
        faktor = rnd.choice([0.8, 1.0, 1.0, 1.2, 1.5, 2.0, 2.5])
        hb = int(round(beli * faktor, -2))
        hj = int(round(hb * rnd.choice([1.15, 1.2, 1.25, 1.3]), -2))
        if hj <= hb:
            hj = hb + 500
        r.update(
            satuan=rnd.choice(SATUAN[r["kategori"]]),
            harga_beli=hb,
            harga_jual=hj,
            stok=rnd.randint(12, 240),
        )
        out.append(r)
    out.sort(key=lambda x: (x["kategori"], x["nama"]))
    return out


def main() -> None:
    rows = lengkapi(ambil())[:110]
    # rapikan salah kategori: "rice" kadang muncul di kategori produk ringan
    for r in rows:
        if r["kategori"] == "BERAS" and not any(
            k in r["nama"] for k in ("BERAS", "PANDAN", "RAMOS", "SETRA")
        ):
            r["kategori"] = "MAKANAN RINGAN"
    ada = {r["kode"] for r in rows}
    for kode, nama, kat, sat, hb, hj, stok in SUPLAI:
        if kode in ada:
            continue
        rows.append(
            {
                "kode": kode,
                "nama": nama,
                "kategori": kat,
                "satuan": sat,
                "harga_beli": hb,
                "harga_jual": hj,
                "stok": stok,
            }
        )
    rows.sort(key=lambda x: (x["kategori"], x["nama"]))
    OUT.parent.mkdir(parents=True, exist_ok=True)
    with OUT.open("w", newline="", encoding="utf-8") as f:
        w = csv.DictWriter(
            f,
            fieldnames=["kode", "nama", "kategori", "satuan", "harga_beli", "harga_jual", "stok"],
        )
        w.writeheader()
        w.writerows(rows)
    kat = {}
    for r in rows:
        kat[r["kategori"]] = kat.get(r["kategori"], 0) + 1
    print(f"tulis {len(rows)} produk -> {OUT}")
    print("per kategori:", dict(sorted(kat.items())))
    print("harga jual min/max:", min(r["harga_jual"] for r in rows), max(r["harga_jual"] for r in rows))


if __name__ == "__main__":
    main()

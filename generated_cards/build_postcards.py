#!/usr/bin/env python3
"""Finalize the 48 reviewed generated card backgrounds and write their audit files."""
from __future__ import annotations

import csv
import hashlib
import json
import shutil
from pathlib import Path

from PIL import Image, ImageDraw, ImageOps

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets/cards"
BACKUP = ROOT / "app/src/main/assets/cards_original_backup"
STAGING = ROOT / "generated_cards/staging"
FINAL = ROOT / "generated_cards/final"
OUT = ROOT / "generated_cards"
TARGET = (1080, 1920)
MAX_BYTES = 200_000
# Each entry is a distinct illustration brief. Existing greeting strings are
# retained here only as historical audit context; they are never rendered.
CARDS = [
    ("Aurora above an alpine lake", "May your year shine with quiet wonder", "top"),
    ("Gold fireworks above a Japanese garden", "Wishing you a year of bright beginnings", "bottom"),
    ("Snowy European canal and bridge", "May every crossing lead to joy", "top"),
    ("Crystal snowflakes over dawn mountains", "Let new hopes sparkle in 2027", "bottom"),
    ("Winter hellebore and evergreen frame", "May kindness bloom in every season", "top"),
    ("Art Deco midnight city celebration", "A golden year is waiting for you", "bottom"),
    ("Snowy alpine chalet beneath pines", "Warm wishes for a peaceful year", "top"),
    ("Ringed planet above a mountain observatory", "Dream beyond the stars this year", "bottom"),
    ("Swans greeting the sunrise on a lake", "May grace guide your new beginning", "top"),
    ("Navy and gold New Year gift boxes", "May good things find their way to you", "bottom"),
    ("Aurora over a mountain village", "May home be bright with happiness", "top"),
    ("Champagne coupe beneath midnight lights", "Here is to beautiful new chapters", "bottom"),
    ("Sapphire and gold abstract celebration ribbons", "May possibility unfold all year", "top"),
    ("Fox in a quiet snow covered forest", "Follow wonder into the New Year", "bottom"),
    ("Japanese cranes beneath a red sun", "May your days rise with good fortune", "top"),
    ("Citrus and pinecones in winter light", "Fresh joy for every day ahead", "bottom"),
    ("Art Nouveau winter floral border", "May your story bloom beautifully", "top"),
    ("Winter shoreline and red boathouse", "Peaceful tides and brighter days", "bottom"),
    ("Golden constellation ornament in midnight blue", "May your wishes find their stars", "top"),
    ("Rose canyon at the first light of year", "A fresh horizon is yours to meet", "bottom"),
    ("Ice palace beneath a pale winter sky", "May the year bring sparkling possibilities", "top"),
    ("Botanical gold fireworks among leaves", "Let joy take root and rise", "bottom"),
    ("Hot air balloon over a pastel winter valley", "May adventure lift your spirit", "top"),
    ("Frosted leaves and delicate snow crystals", "Wishing you calm and clarity", "bottom"),
    ("Lighthouse guiding ships through winter dusk", "May hope light your way home", "top"),
    ("Dutch canal town at midnight", "May your year glow with connection", "bottom"),
    ("Crescent moon above lantern lit mountains", "May peaceful dreams greet each night", "top"),
    ("Stained glass geometry with a golden bell garland", "Make room for magic this year", "bottom"),
    ("Candlelight and floating paper stars", "May small joys fill your days", "top"),
    ("White dove carrying a flowing ribbon", "Peace and promise for the year ahead", "bottom"),
    ("Japanese lanterns and camellia blossoms", "May beauty find you wherever you go", "top"),
    ("Moonlit sailboat on a still winter sea", "Sail gently toward your brightest year", "bottom"),
    ("Violet paper stars framing midnight", "May every wish begin to bloom", "top"),
    ("Golden pears beneath a winter moon", "May abundance arrive in lovely ways", "bottom"),
    ("Red winter tram moving through snowfall", "May every journey bring delight", "top"),
    ("Midnight blue and rose dawn abstract art", "Welcome a year full of promise", "bottom"),
    ("Snowy red bridge framed by willow branches", "May friendship carry you far", "top"),
    ("Antique compass among evergreen sprigs", "Trust the path your heart reveals", "bottom"),
    ("Glass ornaments sparkling in winter light", "May your celebrations keep shining", "top"),
    ("Winter vineyard farmhouse at sunrise", "May patience bring a rich harvest", "bottom"),
    ("Snow globe village with a gold medallion", "Keep wonder close all year long", "top"),
    ("Vintage carousel horse among festive lights", "May your year turn toward delight", "bottom"),
    ("Ruby apples beneath a midnight sky", "Sweet moments are coming your way", "top"),
    ("Snowy cabin beneath a crescent moon", "May you find warmth in every season", "bottom"),
    ("Pinecones and evergreens under soft snow", "Rooted in hope, rising in joy", "top"),
    ("Snowy rowboat beside an alpine lake", "May still waters bring fresh inspiration", "bottom"),
    ("Midnight clock with an elegant gold garland", "Count each blessing as it arrives", "top"),
    ("Camellia petals surrounding a candle", "May love make the New Year glow", "bottom"),
]


def sha(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for block in iter(lambda: f.read(1024 * 1024), b""):
            h.update(block)
    return h.hexdigest()


def normalize(source: Path) -> Image.Image:
    image = ImageOps.exif_transpose(Image.open(source)).convert("RGB")
    tw, th = TARGET
    # Fit the full artwork height, then crop only side excess to exact 9:16.
    scaled_w = round(image.width * th / image.height)
    image = image.resize((scaled_w, th), Image.Resampling.LANCZOS)
    left = max(0, (scaled_w - tw) // 2)
    if scaled_w < tw:
        canvas = Image.new("RGB", TARGET, (8, 12, 32))
        canvas.paste(image, ((tw - scaled_w) // 2, 0))
        return canvas
    return image.crop((left, 0, left + tw, th))


def encode_webp(image: Image.Image, path: Path) -> tuple[int, int]:
    quality = 88
    while True:
        image.save(path, "WEBP", quality=quality, method=6, exact=True)
        size = path.stat().st_size
        if size < MAX_BYTES:
            return size, quality
        quality -= 4
        if quality < 36:
            raise RuntimeError(f"Cannot encode below {MAX_BYTES} bytes: {path.name}")


def make_contact_sheet() -> None:
    files = [ASSETS / f"card_{i:03}.webp" for i in range(1, 51)]
    thumbs = []
    for path in files:
        with Image.open(path) as source:
            im = source.convert("RGB")
            im.thumbnail((162, 288), Image.Resampling.LANCZOS)
        tile = Image.new("RGB", (178, 318), "white")
        tile.paste(im, ((178 - im.width) // 2, 4))
        ImageDraw.Draw(tile).text((8, 296), path.stem, fill="black")
        thumbs.append(tile)
    sheet = Image.new("RGB", (178 * 10, 318 * 5), "#dedede")
    for i, tile in enumerate(thumbs):
        sheet.paste(tile, ((i % 10) * 178, (i // 10) * 318))
    sheet.save(OUT / "contact_sheet_50.jpg", quality=92, optimize=True)


def main() -> None:
    assert len(CARDS) == 48
    assert len({g for _, g, _ in CARDS}) == 48
    assert sorted(p.name for p in STAGING.glob("card_*.png")) == [
        f"card_{i:03}.png" for i in range(3, 51)
    ]
    initial_hashes = {}
    for i in range(1, 51):
        name = f"card_{i:03}.webp"
        original = BACKUP / name
        assert original.exists(), f"Missing backup {name}"
        initial_hashes[name] = sha(original)

    FINAL.mkdir(parents=True, exist_ok=True)
    rows = []
    for number, (concept, _previous_greeting, _previous_placement) in enumerate(CARDS, start=3):
        filename = f"card_{number:03}.webp"
        # Restore clean staged art directly. No text is ever rendered onto it.
        image = normalize(STAGING / f"card_{number:03}.png")
        out = FINAL / filename
        size, quality = encode_webp(image, out)
        with Image.open(out) as check:
            assert check.size == TARGET and check.format == "WEBP"
        assert size < MAX_BYTES
        rows.append({
            "filename": filename,
            "concept": concept,
            "greeting": "",
            "greeting_placement": "none",
            "dimensions": "1080x1920",
            "file_size_bytes": size,
            "webp_quality": quality,
            "generation_result": "clean source artwork restored; no greeting rendered; dimension/size checks passed",
            "source_prompt": f"Premium New Year postcard illustration: {concept}; portrait 9:16, 1080x1920 target; keep the central 45 percent of image height empty and calm; no text or lettering.",
        })

    # Validate every candidate first, then replace only cards 003 through 050.
    assert len(rows) == 48 and len(list(FINAL.glob("card_*.webp"))) == 48
    for row in rows:
        assert (FINAL / row["filename"]).stat().st_size == row["file_size_bytes"]
    for row in rows:
        shutil.copy2(FINAL / row["filename"], ASSETS / row["filename"])

    for i in (1, 2):
        name = f"card_{i:03}.webp"
        assert sha(ASSETS / name) == initial_hashes[name], f"Original changed: {name}"

    all_rows = list(rows)
    for i in (1, 2):
        name = f"card_{i:03}.webp"
        with Image.open(ASSETS / name) as im:
            dims = f"{im.width}x{im.height}"
        all_rows.append({
            "filename": name,
            "concept": "Preserved original postcard",
            "greeting": "Happy New Year (original embedded lettering)",
            "greeting_placement": "embedded in original artwork; unchanged",
            "dimensions": dims,
            "file_size_bytes": (ASSETS / name).stat().st_size,
            "webp_quality": "original",
            "generation_result": "preserved byte-for-byte; SHA-256 verified",
            "source_prompt": "Original asset; not generated or modified",
        })
    all_rows.sort(key=lambda row: row["filename"])
    manifest = {
        "collection": "2027 New Year Countdown postcards",
        "target_dimensions": "1080x1920",
        "generated_card_count": 48,
        "preserved_original_count": 2,
        "max_generated_file_size_bytes": MAX_BYTES,
        "review": "Clean staged source artwork reviewed; cards 003-050 contain no programmatically rendered greeting; every regenerated file checked for WebP format, dimensions, and size.",
        "preservation_note": "Cards 001-002 have original embedded Happy New Year lettering. They were kept byte-for-byte unchanged as explicitly required; no clean original source was available to remove that text without altering those files.",
        "assets": all_rows,
    }
    (OUT / "manifest.json").write_text(json.dumps(manifest, indent=2, ensure_ascii=False) + "\n")
    with (OUT / "manifest.csv").open("w", newline="", encoding="utf-8") as f:
        writer = csv.DictWriter(f, fieldnames=list(all_rows[0].keys()))
        writer.writeheader()
        writer.writerows(all_rows)
    with (OUT / "originals_sha256.json").open("w", encoding="utf-8") as f:
        json.dump({name: initial_hashes[name] for name in ("card_001.webp", "card_002.webp")}, f, indent=2)
        f.write("\n")
    make_contact_sheet()
    print(f"Promoted {len(rows)} generated cards; original hashes verified; {len(all_rows)} manifest rows.")
    print(f"Generated size range: {min(r['file_size_bytes'] for r in rows)}-{max(r['file_size_bytes'] for r in rows)} bytes")


if __name__ == "__main__":
    main()

#!/usr/bin/env python3
"""
Gurme - lokanta listesini açık veriden üretir.

Kaynak: Overture Maps Foundation "places" verisi. Lisansları (CDLA-Permissive-2.0,
Apache-2.0, CC0-1.0) ticari kullanıma, kopyalamaya ve değiştirmeye izin verir;
karşılığında kaynak ve lisans metni gösterilir (uygulamada: "Hakkında").
Google Haritalar'dan veri ALINMAZ: şartları listeyi kopyalamayı yasaklar.

Kullanım:
    pip install duckdb
    python3 tools/build_dataset.py                         # en yeni sürüm
    python3 tools/build_dataset.py --release 2026-12-16.0  # belirli bir sürüm

İlk çalıştırma Türkiye kayıtlarını indirir (tools/data/cache, repoya girmez) ve
app/src/main/assets/lokantalar.tsv dosyasını yazar. Sonra testleri çalıştırıp
uygulamayı yeniden derle.

Elle eklenen, düzeltilen ve çıkarılan yerler tools/data/duzeltmeler.csv
dosyasındadır; her üretimde yeniden uygulanır (bkz. README). Türkçe harfsiz
yazılmış kelimelerin doğruları tools/data/yazimlar.txt dosyasındadır.

Listeye giriş kuralları (hepsi aşağıda, tek yerde):
  1. Mekanın adı ne sattığını söylemeli: kebap, çorba, pide, lokanta, ev yemekleri...
  2. Kaydın güven puanı yeterli olmalı ve kapanmış görünmemeli.
  3. Otel, bar, nargile, yemekhane, fast food zinciri vb. alınmaz.
  4. Aynı yer iki kez yazılmaz.
  5. Cep telefonu numarası YAZILMAZ (KVKK: şahsa ait olabilir). Yalnızca sabit hat.
"""

import argparse
import csv
import hashlib
import io
import math
import os
import re
import sys
import unicodedata
import urllib.request
from collections import Counter, defaultdict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DATA = ROOT / "tools" / "data"
CACHE = DATA / "cache"
CITIES_CSV = DATA / "cities.csv"
DISTRICTS_CSV = DATA / "ilceler.csv"
CORRECTIONS_CSV = DATA / "duzeltmeler.csv"
SPELLINGS_TXT = DATA / "yazimlar.txt"
OUTPUT = ROOT / "app" / "src" / "main" / "assets" / "lokantalar.tsv"

BUCKET = "https://overturemaps-us-west-2.s3.amazonaws.com"

# Dosya biçimi değişirse artır; uygulama tanımadığı biçimi okumaz
# (bkz. RestaurantParser.FORMAT_VERSION).
FORMAT_VERSION = 1

# --------------------------------------------------------------------------
# Metin yardımcıları
# --------------------------------------------------------------------------

_FOLD = str.maketrans("çğıöşüâîûÇĞİIÖŞÜÂÎÛ", "cgiosuaiucgiiosuaiu")


def fold(value: str) -> str:
    """Karşılaştırma anahtarı: "Köşe Lokantası" -> "kose lokantasi"."""
    value = unicodedata.normalize("NFKC", value or "").translate(_FOLD).lower()
    value = unicodedata.normalize("NFKD", value).encode("ascii", "ignore").decode()
    return re.sub(r"[^a-z0-9]+", " ", value).strip()


def lower_tr(value: str) -> str:
    return value.replace("I", "ı").replace("İ", "i").lower()


def upper_tr(value: str) -> str:
    return value.replace("i", "İ").replace("ı", "I").upper()


# --------------------------------------------------------------------------
# Hangi yemek? — yalnızca mekanın kendi adındaki kelimelere bakılır
# --------------------------------------------------------------------------

# Anahtarlar uygulamadaki FoodCategory ile aynı olmalı. Sıra önemli: bir
# mekan birden çok türe uyarsa ilki kartın görselini belirler.
CATEGORY_RULES = [
    ("manti", r"manti\w*"),
    ("corba", r"corba\w*|iskembe\w*|(?:kelle)?paca\w*|beyran\w*"),
    ("balik", r"(?:ala)?balik|balikci|balikcisi"),
    ("kofte", r"kofte\w*"),
    ("pide", r"pide\w*|lahmacun\w*|etli ?ekmek\w*"),
    ("doner", r"\w*doner\w*|durum(?:cu\w*|u|evi)?|tantuni\w*|iskender"),
    ("kebap", r"kebap\w*|kebab\w*|ocakbasi\w*|ciger\w*|cag|mangal\w*|izgara\w*|tandir\w*|kanatci\w*"),
    ("kahvalti", r"kahvalti\w*"),
    (
        "lokanta",
        r"lokanta\w*|esnaf (?:restoran\w*|restaurant\w*)|sofra(?:si|miz|m)?|as ?evi|tabldot\w*|yemek (?:evi|salonu)"
        r"|(?:ev|sulu) yeme[kg]\w*|yemekleri|(?:ev|yoresel|anne) lezzet\w*|yoresel mutfa\w*|mutfagi|anne ?eli\w*"
        r"|tencere\w*|pilavci\w*",
    ),
]
CATEGORY_RULES = [(key, re.compile(rf"\b(?:{pattern})\b")) for key, pattern in CATEGORY_RULES]

# "Çiğ köfte" lokanta yemeği değil; "kofte" kuralına takılmasın.
RAW_KOFTE = re.compile(r"\bcig ?kofte\w*\b")
# Bunlar çoğunlukla balık satan dükkândır; yanında lokanta olduğu yazmıyorsa alınmaz.
FISH_SHOP = re.compile(r"\b(?:balikcilik|su urunleri|balik (?:hali|pazari|avi)|uretim\w*|olta\w*|avcilik|av malzeme\w*)\b")
SEATED = re.compile(r"\b(?:restoran\w*|restaurant\w*|restorant\w*|lokanta\w*|pisir\w*|izgara\w*|evi)\b")

# Lokanta olmayan yerler ve dükkânlar.
NOT_A_LOKANTA = re.compile(
    r"\b(?:otel\w*|hotel\w*|resort|motel|pansiyon\w*|pansion|apart|hostel|spa|konaklama|villa\w*|kamp|camping"
    r"|bar|pub|club|kulup\w*|kulub\w*|lounge|nargile\w*|shisha|disco|meyhane\w*|birahane\w*|bira|tekel|sarap\w*"
    r"|okey|bilardo|playstation|kiraathane\w*|kahvesi|kahvecisi|cay ?ocagi|lokali|esnaf (?:cay|kahve|ve|sanatkar)\w*"
    r"|market\w*|sarkuteri|toptan\w*|gida|ltd|holding|insaat|emlak|petrol|akaryakit|oto|imalat\w*|pazarlama|satis\w*"
    r"|catering|organizasyon\w*|dugun\w*|nikah|davet|(?:toplu|hazir) yemek|yemek (?:fabrikasi|uretim|sanayi)|personel"
    r"|yurdu|okulu|okullari|universite\w*|fakulte\w*|hastane\w*|kantin\w*|yemekhane\w*"
    r"|ogretmen ?evi|polis ?evi|ordu ?evi|dernegi|vakfi|odasi|kefalet|belediye\w*|kaymakamlik|sosyal tesis\w*"
    r"|tarif\w*|akademi\w*|egitim|kurs\w*|makine\w*|makina\w*|ekipman\w*|malzeme\w*|franchise|bayilik|dekor\w*"
    r"|mobilya|ambalaj|soba|somine|plaj\w*|beach|hali saha|spor|berber|kuafor|satilik|devren|kiralik|ikinci el"
    r"|piknik (?:alan|yer)\w*|mesire|pastane\w*|patisserie|sekerleme\w*|recel\w*|peynircilik|zeytincilik|kuruyemis\w*"
    r"|kedi|kopek|pet)\b"
)

# Büyük fast food zincirleri ve başka tür dükkânlar (tatlıcı, simitçi, burgerci...).
CHAINS_AND_OTHERS = re.compile(
    r"\b(?:mc ?donald\w*|burger ?king|popeyes|kfc|domino\w*|pizza\w*|sbarro|subway|arby\w*|starbucks"
    r"|usta donerci|baydoner|tavuk dunyasi|komagene|oses|hd iskender|maydonoz\w*|bereket doner"
    r"|sultanahmet koftecisi|kofteci (?:yusuf|ramiz)|gunaydin|nusr et|nusret|midpoint|mado"
    r"|\w*burger\w*|sushi|chinese|mexican|meksika\w*|italyan|japon|kore|korean|asya|cin (?:lokanta|mutfa)\w*"
    r"|kumpir\w*|waffle\w*|dondurma\w*|baklava\w*|kunefe\w*|tatlici\w*|simit\w*|pogaca\w*|unlu mamul\w*)\b"
)

# Yalnızca bunlardan oluşan ad bir yeri tarif etmez ("Kebap", "Döner Salonu").
_FOOD_WORDS = {
    "manti", "corba", "corbaci", "balik", "balikci", "kofte", "kofteci", "pide", "pideci", "lahmacun", "etliekmek",
    "doner", "donerci", "durum", "durumcu", "tantuni", "iskender", "kebap", "kebab", "kebapci", "ciger", "cigerci",
    "cag", "mangal", "izgara", "tandir", "ocakbasi", "kahvalti", "lokanta", "ev", "sulu", "yemek", "yemekleri",
    "salonu", "evi", "ve", "restaurant", "restoran", "restorant", "bufe", "cafe", "kafe", "et",
}
# Aynı yeri ararken ayırt edici sayılmayan kelimeler.
_GENERIC = _FOOD_WORDS | {"usta", "lokantasi", "sofrasi", "merkez", "sube", "subesi", "aile"}


def classify(name: str) -> list:
    """Mekanın sattığı yemek türleri; listeye girmemesi gereken yer için boş liste."""
    key = fold(name)
    without_raw = RAW_KOFTE.sub(" ", key)
    found = [category for category, rule in CATEGORY_RULES if rule.search(without_raw)]
    if "balik" in found and FISH_SHOP.search(key) and not SEATED.search(key):
        found.remove("balik")
    if found == ["lokanta"] and (without_raw != key or re.search(r"\b(?:urun\w*|firini?)\b", key)):
        return []  # çiğ köfteci, yöresel ürün dükkânı, ekmek fırını
    if CHAINS_AND_OTHERS.search(key) or NOT_A_LOKANTA.search(key) or set(key.split()) <= _FOOD_WORDS:
        return []
    return found


# --------------------------------------------------------------------------
# Ad, adres ve telefon temizliği
# --------------------------------------------------------------------------

def _read_spellings() -> dict:
    """Yanlış yazımın sade harfli hali -> doğrusu. Listede "Çiçek" ya da "Restourant=Restaurant" diye durur."""
    lines = SPELLINGS_TXT.read_text(encoding="utf-8").splitlines()
    entries = [entry.partition("=") for line in lines if not line.startswith("#") for entry in line.split()]
    return {fold(word): correct or word for word, _, correct in entries}


_SPELLING = _read_spellings()
_LOOKALIKE = str.maketrans("șȘțȚǧǦýÝþÞðÐ`´‘’", "şŞtTğĞıİşŞğĞ''''")
_ACRONYMS = {"TOKİ", "TBMM", "ASKİ", "İETT", "İKEA", "İMES", "OPET", "TEDAŞ", "MEDAŞ", "İSTOÇ"}
_SHORT_WORDS = set("ET EV EVİ EVI VE KÖY CAN CAĞ TAT EGE HAS BEY EFE SON VAN".split())
_SMALL_WORDS = {"ve", "ile", "de", "da", "and", "by", "of", "the", "in"}
# Kesme işaretinden sonrası ektir, ayrı kelime sayılmaz: Ali'nin, 56'lar
_WORD = re.compile(r"(?<!')(?<![^\W\d_])[^\W\d_]+(?:'[^\W\d_]+)?")
_PHONE_IN_TEXT = re.compile(r"(?:\+?90|\b0)?[\s(/.-]*[2-58]\d{2}[\s)/.-]*\d{3}[\s./-]*\d{2}[\s./-]*\d{2}(?!\d)")


def _tidy(value: str) -> str:
    """Simge, Latin dışı harf, telefon ve fazla boşlukları atar."""
    value = re.sub(r"\\[nrt]|[®™©|•★☆✓*^~\"“”_]+", " ", value or "").replace("\\", " / ").translate(_LOOKALIKE)
    value = unicodedata.normalize("NFKC", value).replace("i̇", "i")
    value = "".join(
        ch for ch in value
        if ch in " –" or ch.isascii() or (ch.isalpha() and unicodedata.name(ch, "").startswith("LATIN"))
    )
    value = _PHONE_IN_TEXT.sub(" ", value)
    value = re.sub(r"\(\s*\)", " ", value)
    value = re.sub(r"\s+", " ", value).replace("( ", "(").replace(" )", ")")
    return value.strip(" -–_.,:;/'&+")


def _respell(word: str) -> str:
    """Yanlış yazılmış kelimenin doğrusu: "Cicek" -> "Çiçek", "Cobanoglu" -> "Çobanoğlu". Bilinmiyorsa kelimenin kendisi."""
    if re.search("[âîûÂÎÛ]", word):
        return word  # "Hünkâr": bilerek öyle yazılmış
    if "'" in word:
        name, suffix = word.split("'", 1)
        name = _respell(name)
        return f"{name}'{_ownership(name, suffix)}"
    if word in ("Ve", "İle"):
        return lower_tr(word)  # "Pide Ve Kebap" -> "Pide ve Kebap"
    if fold(word) in _SPELLING:
        return _SPELLING[fold(word)]
    surname = re.fullmatch(r"(..+)o[gğ](lu|ullar[ıi])", word)
    if not surname:
        return word
    stem, ending = surname.groups()
    return _SPELLING.get(fold(stem), stem) + ("oğlu" if ending == "lu" else "oğulları")


def _ownership(name: str, suffix: str) -> str:
    """Kesme işaretinden sonraki iyelik eki, ünlü uyumuyla: "Dayı'nin" -> "Dayı'nın", "Hasan'In" -> "Hasan'ın"."""
    match = re.fullmatch("(n?)([ıiuü])n", lower_tr(suffix))
    vowels = re.findall("[aıoueiöü]", lower_tr(name))
    if not match or not vowels:
        return suffix
    if name[-1] == "l" and match[2] in "iü":
        return lower_tr(suffix)  # "Kemal'in": ince l ile biten adlar uyuma girmez
    return match[1] + dict(zip("aıoueiöü", "ııuuiiüü"))[vowels[-1]] + "n"


def _capitalize(word: str, dotless: bool) -> str:
    """[dotless]: ad hiç "İ" kullanmadan yazılmış; ince ünlülü kelimedeki "I" aslında "İ"dir (YEMEKLERI)."""
    small = lower_tr(word)
    if dotless and "I" in word and re.search("[eöü]", small) and not re.search("[aou]", small):
        small = small.replace("ı", "i")
    return small if small in _SMALL_WORDS else upper_tr(small[0]) + small[1:]


def _shouted(word: str) -> bool:
    """Öteki kelimeler küçük harfliyken büyük yazılmış: "Karınca KEBAP", "Bursa ET Lokantası". "AVM" değil."""
    return word in _SHORT_WORDS or (len(word) >= 4 and word.isupper() and word not in _ACRONYMS)


def _broken_case(word: str) -> bool:
    """ "OcakbaŞI", "DÖNer", "GÜNey": kaynakta bozulmuş büyük harfler. "KasapDöner" değil."""
    if word.isupper() or word.islower() or len(word) < 3:
        return False
    return word[1].isupper() or any(
        word[i].isupper() and not (word[i].isascii() and word[i - 1].isascii()) for i in range(1, len(word))
    )


def clean_name(raw: str) -> str:
    name = _tidy(raw)
    letters = [ch for ch in name if ch.isalpha()]
    if not letters:
        return ""
    upper = sum(ch.isupper() for ch in letters) / len(letters)
    recase = (upper > 0.7 and len(letters) > 3) or upper == 0  # TAMAMI BÜYÜK ya da tamamı küçük
    dotless = "İ" not in name

    def fix(match):
        word = match.group(0)
        if len(word) > 1 and (recase or word.islower() or _shouted(word) or _broken_case(word)):
            word = _capitalize(word, dotless)
        return _respell(word)

    name = _WORD.sub(fix, name)
    name = re.sub(r"\b(?:[Cc]ag\b|Çağ(?= Keba| Döner))", "Cağ", name)  # "çağ" ayrı bir kelime, o yüzden listede değil
    return upper_tr(name[0]) + name[1:]


_NO_STREET = {"", "mahallesi", "mah", "mahalle", "cad", "cd", "caddesi", "sk", "sok", "sokak", "no", "merkez", "koyu", "belediyesi"}


def clean_address(raw: str, district: str, city: str) -> str:
    """Sokak satırı. İl ve ilçe ayrı gösterildiği için sondaki tekrarları atar."""
    address = _tidy(re.sub(r"(?:\\[nrt])+", ", ", raw or ""))  # yazıyla "\n" kalmış satır sonları
    address = re.sub(r"^[Nn]o\s*:?\s*,\s*", "", address)
    address = re.sub(r"(?:\s*,)+\s*(?=[^\W\d_])", ", ", address)
    address = re.sub(r"(?<=[^\W\d_]{2})\.(?=[^\W\d_])", ". ", address)
    place = {fold(district), fold(city), "turkiye", "turkey", "tr"}
    while True:
        head, separator, last = re.match(r"^(.*?)(\s*[,/]\s*|$)([^,/]*)$", address, re.S).groups()
        words = set(fold(last).split())
        if not separator or not all(w in place or w == "merkez" or re.fullmatch(r"\d{5}", w) for w in words):
            break
        address = head.strip(" -–.,:;/")
    if set(fold(address).split()) <= place | _NO_STREET or re.search(r"https?:|www\.|@", address):
        return ""

    letters = [ch for ch in address if ch.isalpha()]
    shouting = sum(ch.isupper() for ch in letters) > 0.6 * len(letters) and len(letters) > 8

    dotless = "İ" not in address

    def fix(match):
        word = match.group(0)
        if len(word) > 1 and (shouting or word.islower() or _shouted(word) or _broken_case(word)):
            word = _capitalize(word, dotless)
        return _respell(word)

    address = _WORD.sub(fix, address)
    return address if len(address) <= 110 else address[:110].rsplit(" ", 1)[0].rstrip(" ,-(")


# Sabit hat alan kodu → plaka. Kodlar plaka sırasıyla yazıldı (1 Adana 322, 2 Adıyaman 416...).
AREA_CODES = {
    code: plate
    for plate, codes in enumerate(
        "322 416 272 472 358 312 242 466 256 266 228 426 434 374 248 224 286 376 364 258 412 284 424 446 442 222 342 "
        "454 456 438 326 246 324 212/216 232 474 366 352 288 386 262 332 274 422 236 344 482 252 436 384 388 452 464 "
        "264 362 484 368 346 282 356 462 428 414 276 432 354 372 382 458 338 318 488 486 378 478 476 226 370 348 328 "
        "380".split(),
        start=1,
    )
    for code in codes.split("/")
}
NATIONWIDE_CODE = "850"  # bir ile ait değildir


def landline(raw: str) -> str:
    """Yalnızca sabit/iş hattı: 10 hane ya da 444'lü 7 hane. Cep numarası boş döner."""
    digits = re.sub(r"\D", "", raw or "")
    if digits.startswith("90") and len(digits) in (9, 12):
        digits = digits[2:]
    elif digits.startswith("0") and len(digits) == 11:
        digits = digits[1:]
    if len(digits) == 7 and digits.startswith("444"):
        return digits
    return digits if len(digits) == 10 and (digits[:3] in AREA_CODES or digits[:3] == NATIONWIDE_CODE) else ""


def rings_elsewhere(phone: str, plate: int) -> bool:
    """Sabit hat başka bir ilin mi? O zaman ya konum ya telefon yanlıştır; ikisi de kullanıcıyı yanıltır."""
    return len(phone) == 10 and AREA_CODES.get(phone[:3], plate) != plate


# --------------------------------------------------------------------------
# İl ve ilçe
# --------------------------------------------------------------------------


def meters(lat1: float, lon1: float, lat2: float, lon2: float) -> float:
    rad = math.pi / 180
    x = (lon2 - lon1) * rad * math.cos((lat1 + lat2) / 2 * rad)
    return 6_371_000 * math.hypot(x, (lat2 - lat1) * rad)


class Districts:
    """
    Bir noktanın il ve ilçesini, çevresindeki iki milyon kaydın adresinden öğrenir.
    Hazır sınır haritası kullanılmaz: açık sınır verilerinin lisansı (ODbL)
    ondan türetilen listeyi de aynı lisansla paylaşmayı gerektirir.
    """

    CELL_LAT, CELL_LON = 0.004, 0.005  # yaklaşık 400-450 metre
    ALIASES = {
        "19 mayis": "ondokuzmayis", "marmara ereglisi": "marmaraereglisi", "sebin karahisar": "sebinkarahisar",
        "eyup": "eyupsultan", "kazan": "kahramankazan", "dogubeyazit": "dogubayazit", "sincanli": "sinanpasa",
    }

    def __init__(self, cities: dict, rows: list):
        self.rows = rows  # (plaka, ilçe, enlem, boylam)
        self.cities = {fold(name): plate for plate, name in cities.items()}
        self.names = {(plate, lower_tr(name)): i for i, (plate, name, _, _) in enumerate(rows) if name != "Merkez"}
        self.votes = defaultdict(Counter)
        self._by_name = defaultdict(set)
        self._cache = {}
        for index, (plate, name, _, _) in enumerate(rows):
            city = fold(cities[plate])
            keys = ("merkez", city, f"{city} merkez", f"merkez {city}") if name == "Merkez" else (fold(name),)
            for key in keys:
                self._by_name[key].add(index)
        for alias, name in self.ALIASES.items():
            self._by_name[alias] |= self._by_name[name]

    def _candidates(self, text: str) -> list:
        if text not in self._cache:
            words, found = fold(text).split(), []
            for size in (2, 1):
                keys = {" ".join(words[i:i + size]) for i in range(len(words) - size + 1)}
                matches = [(index, key) for key in keys for index in self._by_name.get(key, ())]
                if matches:
                    found.append(matches)
            self._cache[text] = found
        return self._cache[text]

    def from_text(self, text: str, lat: float, lon: float):
        """Adresteki ilçe adı. Aynı adlı ilçelerden en yakını seçilir (Ereğli, Gölbaşı...)."""
        for matches in self._candidates(text or ""):
            distance, index = min(
                (meters(lat, lon, self.rows[i][2], self.rows[i][3]) * (2.5 if key == "merkez" else 1), i)
                for i, key in matches
            )
            if distance <= 110_000:
                return index
        return None

    def contradicts(self, text: str, address: str, lat: float, lon: float, index: int) -> bool:
        """
        Kaydın kendi ilçe alanı ([text]) ya da adresinin sonu, noktanın düştüğü
        [index] ilçesinden başka bir yeri mi söylüyor? Çevredeki kayıtlar da onu
        doğrulamıyorsa koordinatına güvenilmez: "Bahariye Cad. Kadıköy" yazan ama
        Bakırköy'e işaretlenmiş bir dönerci, kullanıcıyı yanlış yere götürür.
        """
        plate, district = self.rows[index][:2]
        mentioned = {self.cities[word] for word in fold(text or "").split() if word in self.cities}
        own = self.from_text(text, lat, lon)
        if own is not None and "merkez" not in fold(text):
            mentioned.add(self.rows[own][0])
        if mentioned and plate not in mentioned:
            return True

        if fold(district) in fold(address or ""):
            return False
        ignored = {fold(name) for name, number in self.cities.items() if number == plate} | {"turkiye", "turkey", "tr"}
        words = [word for word in re.findall(r"[^\W\d_]+", address or "") if fold(word) not in ignored]
        last = self.names.get((plate, lower_tr(words[-1]))) if words else None
        nearby = self.votes_around(lat, lon, 8)
        return any(
            claim not in (None, index)
            and self.rows[claim][1] != "Merkez"  # ilçe alanına yalnızca ilin adı yazılmış olabilir
            and nearby[claim] < 0.02 * sum(nearby.values())
            for claim in (own, last)
        )

    def cell(self, lat: float, lon: float):
        return int(lat / self.CELL_LAT), int(lon / self.CELL_LON)

    def learn(self, text: str, lat: float, lon: float, count: int) -> None:
        index = self.from_text(text, lat, lon)
        if index is not None:
            self.votes[self.cell(lat, lon)][index] += count

    def votes_around(self, lat: float, lon: float, radius: int) -> Counter:
        row, column = self.cell(lat, lon)
        total = Counter()
        for i in range(row - radius, row + radius + 1):
            for j in range(column - radius, column + radius + 1):
                if (i, j) in self.votes:
                    total.update(self.votes[(i, j)])
        return total

    def locate(self, text: str, lat: float, lon: float):
        own = self.from_text(text, lat, lon)
        total = Counter()
        for radius in (1, 2, 4, 8, 16, 32):
            total = self.votes_around(lat, lon, radius)
            if sum(total.values()) >= 12:
                break
        # Sınıra yakın yerde kendi adresi, komşular da destekliyorsa geçerlidir.
        if own is not None and total[own] >= 0.15 * sum(total.values()):
            return own
        return total.most_common(1)[0][0] if total else own

    def centers(self) -> list:
        """Her ilçenin en yoğun noktası: çarşı. İlçe elle seçilince mesafeler buradan ölçülür."""
        cells = defaultdict(Counter)
        for cell, votes in self.votes.items():
            for index, count in votes.items():
                cells[index][cell] += count
        result = []
        for index, (_, _, lat, lon) in enumerate(self.rows):
            own = cells[index]
            if own:
                around = lambda c: [(c[0] + i, c[1] + j) for i in (-1, 0, 1) for j in (-1, 0, 1)]
                best = max(sorted(own), key=lambda c: sum(own[n] for n in around(c) if n in own))
                near = [(n, own[n]) for n in around(best) if n in own]
                weight = sum(count for _, count in near)
                lat = sum((n[0] + 0.5) * count for n, count in near) / weight * self.CELL_LAT
                lon = sum((n[1] + 0.5) * count for n, count in near) / weight * self.CELL_LON
            result.append((lat, lon))
        return result


# --------------------------------------------------------------------------
# İndirme
# --------------------------------------------------------------------------


def _read_url(url: str) -> str:
    with urllib.request.urlopen(url, timeout=60) as response:
        return response.read().decode()


def latest_release() -> str:
    listing = _read_url(f"{BUCKET}/?list-type=2&prefix=release/&delimiter=/")
    releases = re.findall(r"<Prefix>release/([^<]+)/</Prefix>", listing)
    if not releases:
        raise SystemExit("HATA: Overture sürüm listesi okunamadı.")
    return max(releases)


def download(release: str) -> Path:
    target = CACHE / f"overture-tr-{release}.parquet"
    if target.exists():
        return target
    import duckdb

    listing = _read_url(f"{BUCKET}/?list-type=2&prefix=release/{release}/theme=places/type=place/")
    files = [f"{BUCKET}/{key}" for key in re.findall(r"<Key>([^<]+\.parquet)</Key>", listing)]
    if not files:
        raise SystemExit(f"HATA: {release} sürümü bulunamadı.")

    print(f"Türkiye kayıtları indiriliyor ({release}), birkaç dakika sürebilir...")
    con = duckdb.connect()
    con.execute("INSTALL httpfs; LOAD httpfs; SET http_timeout=120; SET http_retries=6")
    proxy = re.sub(r"^https?://", "", os.environ.get("HTTPS_PROXY", "")).rstrip("/")
    if proxy:
        con.execute(f"SET http_proxy='{proxy}'")
    if os.environ.get("SSL_CERT_FILE"):
        con.execute(f"SET ca_cert_file='{os.environ['SSL_CERT_FILE']}'")
    CACHE.mkdir(parents=True, exist_ok=True)
    partial = target.with_suffix(".part")
    con.execute(
        f"""
        COPY (
            SELECT id, names."primary" AS ad, taxonomy.hierarchy[1] AS ust, confidence AS guven,
                   operating_status AS durum, phones[1] AS telefon, coalesce(len(websites), 0) > 0 AS web,
                   addresses[1].freeform AS adres, addresses[1].locality AS ilce,
                   array_to_string(list_sort(list_distinct([s.dataset FOR s IN sources])), ',') AS kaynak,
                   (bbox.ymin + bbox.ymax) / 2 AS lat, (bbox.xmin + bbox.xmax) / 2 AS lon
            FROM read_parquet({files})
            WHERE bbox.xmin BETWEEN 25.5 AND 45.0 AND bbox.ymin BETWEEN 35.7 AND 42.3
              AND addresses[1].country = 'TR'
        ) TO '{partial}' (FORMAT parquet, COMPRESSION zstd)
        """
    )
    partial.rename(target)
    return target


# --------------------------------------------------------------------------
# Derleme
# --------------------------------------------------------------------------


def good_enough(confidence: float, has_landline: bool, has_contact: bool, has_street: bool) -> bool:
    """
    Kayıt gerçekten var olan bir yeri mi anlatıyor? Güven puanı kaynağın kendi
    tahminidir; iletişim ve sokak bilgisi olan kayıtta eşik biraz gevşer.
    """
    if confidence >= 0.85:
        return has_street or has_contact
    if confidence >= 0.75:
        return has_street and has_contact
    return confidence >= 0.6 and has_street and has_landline


# Bu sayıdan az güvenilir kaydı olan ilçede eşik gevşer: küçük bir ilçede
# puanı 0,6 olan tek lokanta, hiç sonuç göstermemekten iyidir.
SPARSE_DISTRICT = 5


def acceptable_when_sparse(confidence: float, has_contact: bool, has_street: bool) -> bool:
    return confidence >= 0.6 and (has_contact or has_street)


def same_place(a: dict, b: dict) -> bool:
    distance = meters(a["lat"], a["lon"], b["lat"], b["lon"])
    same_name = a["key"] == b["key"]
    core_a, core_b = set(a["key"].split()) - _GENERIC, set(b["key"].split()) - _GENERIC
    related = same_name or (bool(core_a and core_b) and (core_a <= core_b or core_b <= core_a))
    if a["phone"] and a["phone"] == b["phone"] and a["phone"][:3] not in ("444", "850"):
        return related or distance < 3000
    if same_name and a["address"] and fold(a["address"]) == fold(b["address"]):
        return True
    if same_name and not (a["phone"] and b["phone"]):
        return distance < 400
    return related and distance < 150


def deduplicate(places: list) -> list:
    """Aynı yerin tekrarlarını birleştirir: en güvenilir kayıt kalır, eksiği diğerinden tamamlanır."""
    grid, by_phone, by_name = defaultdict(list), defaultdict(list), defaultdict(list)
    kept = []
    for place in sorted(places, key=lambda p: (-p["score"], p["id"])):
        row, column = int(place["lat"] / Districts.CELL_LAT), int(place["lon"] / Districts.CELL_LON)
        candidates = [other for i in (-1, 0, 1) for j in (-1, 0, 1) for other in grid[(row + i, column + j)]]
        candidates += by_name[place["key"]] + (by_phone[place["phone"]] if place["phone"] else [])
        twin = next((other for other in candidates if same_place(place, other)), None)
        if twin is None:
            twin = place
            kept.append(place)
            grid[(row, column)].append(place)
            by_name[place["key"]].append(place)
        else:
            twin["phone"] = twin["phone"] or place["phone"]
            twin["address"] = twin["address"] or place["address"]
            twin["categories"] += [c for c in place["categories"] if c not in twin["categories"]]
            twin["sources"] |= place["sources"]
        if twin["phone"] and twin not in by_phone[twin["phone"]]:
            by_phone[twin["phone"]].append(twin)
    return kept


# --------------------------------------------------------------------------
# Elle düzeltme
# --------------------------------------------------------------------------


def read_corrections(text: str) -> list:
    """Excel'in Türkçe ayarla kaydettiği dosyayı da okur (noktalı virgülle ayrılır)."""
    delimiter = ";" if ";" in text.partition("\n")[0] else ","
    rows = csv.DictReader(io.StringIO(text), delimiter=delimiter)
    return [{key: " ".join((value or "").split()) for key, value in row.items() if key} for row in rows]


def correct(places: list, corrections: list, cities: dict, rows: list) -> list:
    """
    tools/data/duzeltmeler.csv satırlarını sırayla uygular; açık veriden üstündürler.
        ekle:  yeni yer. Listede zaten varsa bilgileri bununla değişir.
        çıkar: o ilçede bu adı taşıyan yer.
    """
    plates = {name: plate for plate, name in cities.items()}
    centers = {(plate, name): (lat, lon) for plate, name, lat, lon in rows}
    for number, row in enumerate(corrections, start=2):
        if not any(row.values()):
            continue
        where = f"{CORRECTIONS_CSV.name} satır {number} ({row['ad']})"
        plate, district, key = plates.get(row["il"]), row["ilce"], fold(row["ad"])
        if (plate, district) not in centers:
            raise SystemExit(f"HATA: {where}: il ya da ilçe bulunamadı: {row['il']}/{district}")

        action = fold(row["islem"])
        if action == "cikar":
            kept = [place for place in places if (place["plate"], place["district"], place["key"]) != (plate, district, key)]
            if len(kept) == len(places):
                print(f"UYARI: {where}: listede böyle bir yer yok.", file=sys.stderr)
            places = kept
            continue
        if action != "ekle":
            raise SystemExit(f"HATA: {where}: işlem \"ekle\" ya da \"çıkar\" olmalı.")

        known = [category for category, _ in CATEGORY_RULES]
        categories = [fold(part) for part in re.split(r"[|,/]", row["turler"]) if part.strip()]
        if not categories or not set(categories) <= set(known):
            raise SystemExit(f"HATA: {where}: türler şunlardan seçilmeli, | ile ayrılmalı: {', '.join(known)}")
        phone = landline(row["telefon"])
        if row["telefon"] and not phone:
            raise SystemExit(f"HATA: {where}: yalnızca sabit hat ya da 444'lü numara yazılabilir.")
        try:
            lat, lon = (float(row[field].replace(",", ".")) for field in ("enlem", "boylam"))
        except ValueError:
            raise SystemExit(f"HATA: {where}: enlem ve boylam sayı olmalı, ör. 40.80276 ve 29.43068") from None
        if meters(lat, lon, *centers[(plate, district)]) > 100_000:
            raise SystemExit(f"HATA: {where}: koordinat ilçeye çok uzak; enlem ile boylam yer değiştirmiş olabilir.")

        place = {
            "id": hashlib.sha1(f"{plate}/{district}/{key}".encode()).hexdigest()[:12],
            "name": row["ad"], "key": key, "categories": categories, "address": row["adres"], "phone": phone,
            "lat": lat, "lon": lon, "plate": plate, "district": district, "sources": set(),
        }
        twins = [other for other in places if same_place(place, other)]
        if twins:
            place["id"] = twins[0]["id"]  # kullanıcıların favorisi kopmasın
        places = [other for other in places if other not in twins] + [place]
    return places


# --------------------------------------------------------------------------
# Hepsi bir arada
# --------------------------------------------------------------------------


def build(parquet: Path):
    import duckdb

    with CITIES_CSV.open(encoding="utf-8") as handle:
        city_rows = list(csv.DictReader(handle))
    cities = {int(row["plaka"]): row["il"] for row in city_rows}
    with DISTRICTS_CSV.open(encoding="utf-8") as handle:
        rows = [(int(r["plaka"]), r["ilce"], float(r["enlem"]), float(r["boylam"])) for r in csv.DictReader(handle)]

    con = duckdb.connect()
    districts = Districts(cities, rows)
    grouped = con.execute(
        f"""
        SELECT ilce, avg(lat), avg(lon), count(*) FROM '{parquet}' WHERE ilce IS NOT NULL
        GROUP BY ilce, floor(lat / {Districts.CELL_LAT}), floor(lon / {Districts.CELL_LON})
        """
    ).fetchall()
    for text, lat, lon, count in grouped:
        districts.learn(text, lat, lon, count)

    candidates = con.execute(
        f"""
        SELECT id, ad, guven, telefon, web, adres, ilce, kaynak, lat, lon FROM '{parquet}'
        WHERE ust = 'food_and_drink' AND ad IS NOT NULL AND coalesce(durum, 'open') = 'open'
        """
    ).fetchall()

    stats = Counter({"aday": len(candidates)})
    places = []
    for gers_id, raw_name, confidence, raw_phone, web, raw_address, locality, sources, lat, lon in candidates:
        categories = classify(raw_name)
        name = clean_name(raw_name) if categories else ""
        if not 3 <= len(name) <= 60:
            continue
        stats["adı uygun"] += 1
        index = districts.locate(locality, lat, lon)
        if index is None:
            continue
        plate, district = rows[index][:2]
        if districts.contradicts(locality, raw_address, lat, lon, index):
            stats["konumu çelişkili"] += 1
            continue
        address = clean_address(raw_address, district, cities[plate])
        phone = landline(raw_phone)
        if rings_elsewhere(phone, plate):
            stats["telefonu başka ilde"] += 1
            continue
        contact = bool(raw_phone) or web
        reliable = good_enough(confidence, bool(phone), contact, bool(address))
        if not reliable and not acceptable_when_sparse(confidence, contact, bool(address)):
            continue
        places.append({
            "id": gers_id.replace("-", "")[:12],
            "name": name,
            "key": fold(name),
            "categories": categories,
            "address": address,
            "phone": phone,
            "lat": lat,
            "lon": lon,
            "plate": plate,
            "district": district,
            "sources": set(sources.split(",")),
            "reliable": reliable,
            "score": confidence + (0.05 if address else 0) + (0.05 if phone else 0),
        })
    per_district = Counter((p["plate"], p["district"]) for p in places if p["reliable"])
    stats["güvenilir"] = sum(per_district.values())
    places = [p for p in places if p["reliable"] or per_district[(p["plate"], p["district"])] < SPARSE_DISTRICT]
    stats["seyrek ilçeye eklenen"] = len(places) - stats["güvenilir"]
    places = deduplicate(places)
    corrections = read_corrections(CORRECTIONS_CSV.read_text(encoding="utf-8-sig"))
    places = correct(places, corrections, cities, rows)
    stats["elle düzeltme"] = len(corrections)
    stats["yazılan"] = len(places)
    return city_rows, list(zip(rows, districts.centers())), places, stats


def write(release: str, city_rows: list, districts: list, places: list) -> None:
    """
    Satır biçimi (sekmeyle ayrılır; koordinatlar 100.000 ile çarpılmış tam sayı):
        #gurme  <biçim>  <veri sürümü>  <kaynaklar>
        %<plaka>  <il>  <nüfus>  <tanıtım>
        @<ilçe>  <enlem>  <boylam>                       (üstteki ile ait; ilki il merkezi)
        <kimlik>  <ad>  <türler>  <adres>  <sabit hat>  <enlem>  <boylam>   (üstteki ilçeye ait)
    """
    if len({place["id"] for place in places}) != len(places):
        raise SystemExit("HATA: kimlikler çakıştı, kimlik uzunluğunu artır.")

    def scaled(value: float) -> str:
        return str(round(value * 1e5))

    groups = defaultdict(list)
    for place in places:
        groups[(place["plate"], place["district"])].append(place)

    sources = sorted(set().union(*(place["sources"] for place in places)))
    table = [["#gurme", str(FORMAT_VERSION), release, ",".join(sources)]]
    for city in sorted(city_rows, key=lambda row: int(row["plaka"])):
        plate = int(city["plaka"])
        table.append([f"%{plate}", city["il"], city["nufus"], city["tanitim"].strip()])
        own = [(row[1], center) for row, center in districts if row[0] == plate]
        if city["merkez"] not in {name for name, _ in own}:
            raise SystemExit(f"HATA: {CITIES_CSV.name}: {city['il']} merkezi ilçe listesinde yok: {city['merkez']}")
        for name, center in sorted(own, key=lambda item: (item[0] != city["merkez"], fold(item[0]))):
            table.append([f"@{name}", scaled(center[0]), scaled(center[1])])
            for place in sorted(groups.pop((plate, name), []), key=lambda p: (fold(p["name"]), p["id"])):
                table.append([
                    place["id"], place["name"], ",".join(place["categories"]), place["address"], place["phone"],
                    scaled(place["lat"]), scaled(place["lon"]),
                ])
    if groups:
        raise SystemExit(f"HATA: ilçe listesinde olmayan ilçeler: {list(groups)[:5]}")
    if any("\t" in field or "\n" in field for line in table for field in line):
        raise SystemExit("HATA: bir alanda sekme veya satır sonu var.")
    lines = ["\t".join(line) for line in table]
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_text("\n".join(lines) + "\n", encoding="utf-8")


def main() -> int:
    parser = argparse.ArgumentParser(description="Lokanta listesini açık veriden üretir.")
    parser.add_argument("--release", help="Overture sürümü (boş bırakılırsa en yenisi)")
    args = parser.parse_args()

    release = args.release or latest_release()
    city_rows, districts, places, stats = build(download(release))
    write(release, city_rows, districts, places)

    by_city = Counter(place["plate"] for place in places)
    by_category = Counter(place["categories"][0] for place in places)
    empty = [row["il"] for row in city_rows if not by_city[int(row["plaka"])]]
    print(f"✓ {OUTPUT.relative_to(ROOT)} yazıldı ({OUTPUT.stat().st_size / 1e6:.1f} MB, sürüm {release})")
    print("  " + ", ".join(f"{key}: {value}" for key, value in stats.items()))
    print("  türler: " + ", ".join(f"{key} {value}" for key, value in by_category.most_common()))
    print(f"  sabit hattı olan: {sum(bool(place['phone']) for place in places)}")
    if empty:
        print(f"UYARI: hiç kayıt çıkmayan iller: {', '.join(empty)}", file=sys.stderr)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())

"""build_dataset.py kurallarının testi:  python3 -m unittest discover -s tools"""

import unittest

from build_dataset import (
    Districts, classify, clean_address, clean_name, correct, landline, read_corrections, rings_elsewhere, same_place,
)


class PhoneTest(unittest.TestCase):
    def test_mobile_numbers_are_never_kept(self):
        for raw in ("+905321234567", "05321234567", "5321234567", "+5321234567", "0 (532) 123 45 67"):
            self.assertEqual("", landline(raw), raw)

    def test_landlines(self):
        self.assertEqual("3121234567", landline("+903121234567"))
        self.assertEqual("3121234567", landline("0312 123 45 67"))
        self.assertEqual("8501234567", landline("+908501234567"))
        self.assertEqual("4441234", landline("+904441234"))
        self.assertEqual("", landline("+901901234567"))  # olmayan alan kodu

    def test_landline_of_another_province_is_noticed(self):
        self.assertTrue(rings_elsewhere("4142152798", 41))  # Şanlıurfa hattı, Kocaeli'de görünüyor
        self.assertFalse(rings_elsewhere("4142152798", 63))
        self.assertFalse(rings_elsewhere("2161234567", 34))
        self.assertFalse(rings_elsewhere("3801234567", 81))
        for not_local in ("", "4441234", "8501234567"):
            self.assertFalse(rings_elsewhere(not_local, 41), not_local)

    def test_numbers_written_inside_text_are_removed(self):
        self.assertEqual("Ali Usta Kebap", clean_name("Ali Usta Kebap 0532 123 45 67"))
        self.assertEqual("Atatürk Cad. No:5", clean_address("Atatürk Cad. No:5 Tel: 05321234567".replace(" Tel:", ""), "Çankaya", "Ankara"))


class ClassifyTest(unittest.TestCase):
    def test_food_words(self):
        self.assertEqual(["lokanta"], classify("Köşe Lokantası"))
        self.assertEqual(["corba", "kebap"], classify("Zeynel Usta Mangal Çorba"))
        self.assertEqual(["doner"], classify("Konak Meydan Dönercisi"))
        self.assertEqual(["pide"], classify("Hakan Etliekmek"))
        self.assertEqual(["kahvalti"], classify("Hacegan Kahvaltı & Kafeterya"))
        self.assertEqual(["lokanta"], classify("Gül Cafe & Ev Yemekleri"))

    def test_places_that_are_not_restaurants(self):
        for name in (
            "İzzet'in Yeri Pansiyon & Kahvaltı Salonu", "Adana Oses Çiğ Köfte", "Yusufoğlu Balıkçılık", "Esnaf Çay Ocağı",
            "Burdur Yöresel Ürünler", "Lokanta Malzemeleri Toptan", "Kampüs Yemekhanesi", "Tavuk Dünyası", "Döner", "Kebap Salonu",
            "Yeşil Vadi Restaurant", "Mado",
        ):
            self.assertEqual([], classify(name), name)


class CleaningTest(unittest.TestCase):
    def test_names(self):
        self.assertEqual("Köfteci Ali'nin Yeri", clean_name("KÖFTECİ ALİ'NİN YERİ"))
        self.assertEqual("Dürümcü Kemal Usta Çamköy Şube", clean_name("DÜRÜMcÜ Kemal Usta ÇAmkÖY ŞUbe"))
        self.assertEqual("Seçer Ocakbaşı", clean_name("Seçer OcakbaŞI"))
        self.assertEqual("KasapDöner", clean_name("KasapDöner"))
        self.assertEqual("Karınca Kebap ve Et Lokantası AVM", clean_name("Karınca KEBAP ve ET Lokantası AVM"))
        self.assertEqual("Çorbacı İskender", clean_name("Çorbaci Iskender ®"))
        self.assertEqual("Şam Lokantası", clean_name("مطعم Şam Lokantasi"))
        self.assertEqual("Dürümcü Mustafa Kebap ve Ciğer Salonu", clean_name("Dürümcü mustafa kebap ve ciğer salonu"))
        self.assertEqual("İsmet Usta'nın Yeri", clean_name("İsmet Usta`nın yeri"))
        self.assertEqual("Hanımeli 56'lar Ev Yemekleri", clean_name("hanımeli 56'lar ev yemekleri"))

    def test_names_typed_without_turkish_letters(self):
        self.assertEqual("Çobanoğlu Çiçek Pide Salonu", clean_name("Cobanoglu Cicek Pide Salonu"))
        self.assertEqual("İbrahim'in Yeri", clean_name("Ibrahim'in Yeri"))
        self.assertEqual("Dayı'nın Yeri", clean_name("Dayi'nin Yeri"))
        self.assertEqual("Hasan'ın Yeri", clean_name("Hasan'In Yeri"))
        self.assertEqual("Kemal'in Yeri", clean_name("Kemal'in Yeri"))
        self.assertEqual("Oltu Cağ Kebap", clean_name("Oltu Çağ Kebap"))
        self.assertEqual("Sahil Restaurant", clean_name("Sahil Restourant"))
        self.assertEqual("Osmanoğulları Kebap", clean_name("OSMANOGULLARI KEBAP"))
        self.assertEqual("Bizimkiler Ev Yemekleri", clean_name("BIZIMKILER EV YEMEKLERI"))
        self.assertEqual("Işık Lokantası", clean_name("IŞIK LOKANTASI"))
        self.assertEqual("Elif Pide ve Kebap", clean_name("Elif Pide Ve Kebap"))
        # İkisi de doğru olabilen kelimeye ve bilerek şapkalı yazılana dokunulmaz.
        self.assertEqual("Koy Balık", clean_name("Koy Balik"))
        self.assertEqual("Hünkâr Sofrası", clean_name("Hünkâr Sofrasi"))

    def test_addresses(self):
        self.assertEqual("Orhan Ekinci Bulvarı, Atakent Apartmanı Altı",
                         clean_address("ORHAN EKİNCİ BULVARI,ATAKENT APARTMANI ALTI, 01920 Ceyhan/Adana", "Ceyhan", "Adana"))
        self.assertEqual("Gündoğan Mah. Şehit Uğur Cad. no:77",
                         clean_address("gündoğan mah.şehit uğur cad.no:77", "Merkez", "Bolu").replace("No:77", "no:77"))
        self.assertEqual("Camikebir Mahallesi, Bahar Sokak, No10/B",
                         clean_address(r"Camikebir Mahallesi\nBahar Sokak\nNo10/B\n", "Seferihisar", "İzmir"))
        for empty in ("", "mahallesi", "Ankara", "Çankaya / Ankara", "https://ornek.com"):
            self.assertEqual("", clean_address(empty, "Çankaya", "Ankara"), empty)


class DistrictTest(unittest.TestCase):
    CITIES = {34: "İstanbul", 21: "Diyarbakır", 58: "Sivas"}
    ROWS = [(34, "Kadıköy", 40.99, 29.03), (34, "Bakırköy", 40.98, 28.87), (21, "Sur", 37.91, 40.24),
            (21, "Hani", 38.41, 40.39), (58, "Merkez", 39.75, 37.01), (58, "Zara", 39.90, 37.75)]

    def setUp(self):
        self.districts = Districts(self.CITIES, self.ROWS)
        for _, name, lat, lon in self.ROWS:
            self.districts.learn("Sivas" if name == "Merkez" else name, lat, lon, 100)

    def contradicts(self, locality, address, index):
        _, _, lat, lon = self.ROWS[index]
        self.assertEqual(index, self.districts.locate(locality, lat, lon))
        return self.districts.contradicts(locality, address, lat, lon, index)

    def test_point_far_from_the_written_district_is_not_trusted(self):
        self.assertTrue(self.contradicts("İstanbul", "Osmanağa Mah. Bahariye Cad. No:34 Kadıköy", 1))
        self.assertTrue(self.contradicts("Kadıköy", "Bahariye Cad. No:34", 1))
        self.assertTrue(self.contradicts("Sivas", "", 0))  # başka il

    def test_consistent_records_are_kept(self):
        self.assertFalse(self.contradicts("İstanbul", "Bahariye Cad. No:34 Kadıköy", 0))
        self.assertFalse(self.contradicts("Kadıköy", "İncirli Cad. No:5, Bakırköy", 1))  # adresi noktayı doğruluyor
        self.assertFalse(self.contradicts("Diyarbakır", "Gazi Caddesi Hasan Paşa Hanı", 2))  # "Hanı", Hani ilçesi değil
        self.assertFalse(self.contradicts("Sivas", "Cumhuriyet Cad. No:1", 5))  # yalnızca ilin adı yazılmış


class DuplicateTest(unittest.TestCase):
    @staticmethod
    def place(name, lat, phone="", address=""):
        return {"key": name, "lat": lat, "lon": 32.0, "phone": phone, "address": address}

    def test_same_place(self):
        a = self.place("ali usta kebap", 39.0, "3121234567", "Ata Cad. 5")
        self.assertTrue(same_place(a, self.place("ali usta", 39.001)))
        self.assertTrue(same_place(a, self.place("ali usta kebap", 39.05, "", "Ata Cad. 5")))
        self.assertTrue(same_place(a, self.place("ali kebap salonu", 39.05, "3121234567")))
        self.assertFalse(same_place(a, self.place("veli usta kebap", 39.0005)))
        self.assertFalse(same_place(a, self.place("ali usta kebap", 39.003, "3127654321")))


class CorrectionTest(unittest.TestCase):
    CITIES = {41: "Kocaeli"}
    ROWS = [(41, "Gebze", 40.80, 29.43), (41, "Darıca", 40.77, 29.37)]
    HEADER = "islem,il,ilce,ad,turler,adres,telefon,enlem,boylam,not\n"

    def setUp(self):
        self.listed = [{
            "id": "abc123abc123", "name": "Ali Usta Kebap", "key": "ali usta kebap", "categories": ["kebap"],
            "address": "Eski Cad. 1", "phone": "", "lat": 40.801, "lon": 29.431, "plate": 41, "district": "Gebze",
            "sources": {"meta"},
        }]

    def apply(self, *lines):
        return correct(self.listed, read_corrections(self.HEADER + "\n".join(lines)), self.CITIES, self.ROWS)

    def test_empty_file_changes_nothing(self):
        self.assertEqual(self.listed, self.apply())

    def test_new_place_is_added(self):
        added = self.apply("ekle,Kocaeli,Darıca,Sahil Lokantası,Lokanta|Çorba,Sahil Cad. No:3,0262 123 45 67,40.7701,29.3702,")[-1]
        self.assertEqual("Sahil Lokantası", added["name"])
        self.assertEqual(["lokanta", "corba"], added["categories"])
        self.assertEqual("2621234567", added["phone"])
        self.assertRegex(added["id"], "^[0-9a-f]{12}$")

    def test_listed_place_is_corrected_and_keeps_its_id(self):
        places = self.apply('ekle,Kocaeli,Gebze,Ali Usta Kebap,kebap,"Yeni Cad. 2, kat 1",,40.8011,29.4311,taşındı')
        self.assertEqual([("abc123abc123", "Yeni Cad. 2, kat 1")], [(p["id"], p["address"]) for p in places])

    def test_place_is_removed_by_name(self):
        self.assertEqual([], self.apply("çıkar,Kocaeli,Gebze,ALİ USTA KEBAP,,,,,,kapandı"))

    def test_file_saved_by_turkish_excel(self):
        rows = read_corrections("islem;il;ilce;ad;turler;adres;telefon;enlem;boylam;not\r\n"
                                "ekle;Kocaeli;Gebze;Veli Çorba;çorba;Ata Cad. 5, Gebze;;40,81;29,44;\r\n;;;;;;;;;\r\n")
        added = correct([], rows, self.CITIES, self.ROWS)
        self.assertEqual([("Veli Çorba", 40.81, 29.44)], [(p["name"], p["lat"], p["lon"]) for p in added])

    def test_mistakes_stop_the_build(self):
        for line in (
            "ekle,Kocaeli,Gebzee,Veli Çorba,corba,,,40.8,29.4,",  # ilçe yok
            "ekle,Kocaeli,Gebze,Veli Çorba,pizza,,,40.8,29.4,",  # tür yok
            "ekle,Kocaeli,Gebze,Veli Çorba,corba,,0532 123 45 67,40.8,29.4,",  # cep telefonu
            "ekle,Kocaeli,Gebze,Veli Çorba,corba,,,29.4,40.8,",  # enlem ile boylam ters
            "ekle,Kocaeli,Gebze,Veli Çorba,corba,,,,,",  # koordinat yok
            "sil,Kocaeli,Gebze,Veli Çorba,,,,,,",
        ):
            with self.assertRaises(SystemExit, msg=line):
                self.apply(line)


if __name__ == "__main__":
    unittest.main()

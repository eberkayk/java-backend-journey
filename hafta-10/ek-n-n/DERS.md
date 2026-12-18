# Hafta 10 · Ek Oturum — N-N ilişki (berber ↔ hizmet)

**Hedef:**
1. "Çoka çok" ilişkiyi tanımak: neden ne `barbers`'a ne `services`'a kolon eklenemez.
2. Ara tabloyu (**join table**) **kendin** Flyway migration olarak yazmak.
3. JPA'da `@ManyToMany` ile eşlemek ve iki endpoint'le kullanmak.
4. N+1 problemini konsolda **gözle görmek**.

Yeni olan 3 şey:
1. **Join table** — iki tabloyu bağlayan, sadece iki FK'den oluşan ara tablo (`barber_services`)
2. **`@ManyToMany` + `@JoinTable`** — Hibernate'e "bu liste ara tablodan gelir" demek
3. **N+1** — 1 sorgu liste için + her satır için 1 sorgu daha

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/randevu-api`. Paket: `com.eberkayk.randevu_api`.

---

## 1. Neden ara tablo?

Bugüne kadar bildiğimiz ilişki **1-N**: bir berberin çok randevusu var, bir randevunun **tek** berberi var.
Bu yüzden "çok" taraf (`appointments`) bir kolon tutuyor: `barber_id`. Her randevu satırı tek bir sayı tutar, yeter.

Yeni istek: **bir berber birden çok hizmet verir** (Saç kesimi, Sakal, Yıkama), **bir hizmeti birden çok berber verir**.

Kolonu nereye koyacağız?
- `services` tablosuna `barber_id` → "Sakal" satırı **tek** berber tutabilir. Ama sakalı 3 berber yapıyor.
- `barbers` tablosuna `service_id` → Ahmet satırı **tek** hizmet tutabilir. Ama Ahmet 2 hizmet veriyor.

İki taraf da "çok" → hiçbirine kolon sığmaz. Çözüm: **üçüncü bir tablo**, her satırı bir eşleşme:

```
barbers            barber_services            services
id | name          barber_id | service_id     id | name
1  | Ahmet         1         | 1              1  | Saç kesimi
2  | Mehmet        1         | 2              2  | Sakal
                   2         | 1              3  | Yıkama
```
Okuma: Ahmet → Saç kesimi + Sakal. Mehmet → Saç kesimi.

Analoji: okul. Öğrenci çok ders alır, dersi çok öğrenci alır. Okul ne öğrenci kartına ders yazar ne ders kartına öğrenci —
**kayıt defteri** tutar: "Ali – Matematik", "Ali – Fizik", "Ayşe – Matematik".

---

## 2. Görevler

### Görev A — V3 migration (sen yazıyorsun)

**A1.** `V3__barber_services.sql`:
- `services` tablosu: `id` (aynı `barbers.id` gibi), `name` (boş olamaz, **aynı isim iki kez olamaz**)
- `barber_services` tablosu: `barber_id`, `service_id` — ikisi de boş olamaz, ikisi de FK
- Aynı eşleşme (1, 2) iki kez eklenememeli → **ikisinin birlikte** PRIMARY KEY'i: `PRIMARY KEY (barber_id, service_id)`

**A2.** `V4__seed_services.sql`: üç hizmeti ekle (`INSERT INTO ... VALUES (...), (...), (...)`).

### Görev B — Entity ve eşleme

Java'da sınıfa `Service` adını veremeyiz: Spring'in `@Service` anotasyonu da `Service` adında,
`BarberService` içinde ikisi çakışır. Sınıf adı: **`ServiceItem`**, tablo adı: `services`.

**B1.** `ServiceItem` entity'si (id + name, `Barber` gibi).

**B2.** `Barber`'a liste (syntax kartı — ezber değil):
```java
@ManyToMany
@JoinTable(
    name = "barber_services",
    joinColumns = @JoinColumn(name = "barber_id"),          // bu tarafın (Barber) kolonu
    inverseJoinColumns = @JoinColumn(name = "service_id")    // karşı tarafın kolonu
)
private Set<ServiceItem> services = new HashSet<>();
```
- Neden `Set`, `List` değil: aynı hizmet bir berberde iki kez olamaz.
- `ServiceItem`'a berber listesi **eklemiyoruz** (tek yönlü). İki yönlü olunca JSON sonsuz döngüye girer.

**B3.** Uygulamayı çalıştır → `validate` geçiyor mu?

### Görev C — Ticket (önce plan, sonra kod)

> Berbere hizmet atanabilsin ve berberin hizmetleri listelenebilsin.
> - `PUT /barbers/{barberId}/services/{serviceId}` → hizmeti berbere ekler. Başarılı: **204**.
>   Aynı atama ikinci kez yapılırsa da 204 (hata değil, zaten var).
>   Berber yoksa **404**, hizmet yoksa **404**.
> - `GET /barbers/{barberId}/services` → berberin hizmetleri, **200**. Berber yoksa **404**.

**C1.** Plan: hangi sınıflar değişir / eklenir, hangi metod, hangi status. (Sadece değişenleri yaz.)
**C2.** Kodla, Postman/curl ile dene: ata, listele, aynı atamayı tekrar et, olmayan berber, olmayan hizmet.

### Görev D — N+1'i gör

`show-sql=true` açık. 3 berberin olsun.

**D1.** `GET /barbers` at. Konsolda kaç `select` var? Hangisi neyi çekiyor?
**D2.** 100 berber olsaydı kaç sorgu olurdu?

---

## Kağıda Yaz

```
N-N = iki taraf da "çok" -> kolon hiçbir tabloya sığmaz
Çözüm: JOIN TABLE (barber_services): sadece 2 FK
  PRIMARY KEY (barber_id, service_id) -> aynı eşleşme 2 kez olmaz
JPA: @ManyToMany + @JoinTable(name, joinColumns, inverseJoinColumns)
  Set kullan (tekrar yok), tek yönlü tut (JSON döngüsü)
PUT ile ata -> idempotent: 2 kez yapmak = 1 kez yapmak
N+1: 1 sorgu liste + her satır için 1 sorgu (LAZY koleksiyon)
```

---

## Oturum Sonu

- [ ] A1–A2, B1–B3, C1–C2, D1–D2 bitti
- [ ] Commit + push
- [ ] Sıradaki: Gün 58 — @DataJpaTest

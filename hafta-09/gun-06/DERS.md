# Hafta 9 · Gün 6 (Gün 55) — HAFTA 9 SINAVI (Spring Data JPA)

**Hedef:** Hafta 9'un tamamını (entity → kısıtlar → 1-N ilişki → N+1 / join fetch → pagination) tek sınavla ölçmek.
C bölümü yine **kapalı kitap, sıfırdan kod**: bu sefer **veritabanına bağlı** küçük bir Spring Boot API (iki tablo, ilişkili).

**Süre:** Tekrar 15 dk · Sınav 150 dk · Mola · Not + düzeltme · LeetCode

**Kurallar:**
- Kapalı kitap: not, DERS dosyaları, eski proje kodu (`randevu-api` dahil), internet **yok**. **AI kapalı**.
- IntelliJ'de derlemek, uygulamayı çalıştırmak, Postman ile denemek, `psql` ile tabloya bakmak **serbest**.
- Başlangıç/bitiş saatini `SINAV.md`'ye yaz. 150 dk dolunca bırak — yarım cevap da teslim edilir.
- Test yazmana gerek yok. C bölümünü ben kendi isteklerimle (19 kontrol) deniyorum.

---

## 0. Kurulum (5 dk) — sınav süresine dahil değil

Sınav projesi hazır: `hafta-09/gun-06/exam` (Spring Boot 4.2.0, Web + Validation + JPA + PostgreSQL, içinde sadece `LibraryApplication`).
Boş veritabanı da hazır: **`library_exam`** (ben oluşturdum, içinde tablo yok).

1. IntelliJ → sağdaki **Maven** paneli → **+** → `hafta-09/gun-06/exam/pom.xml` seç.
2. `application.properties` hazır (bak ama değiştirme). Şifre yine `${DB_PASSWORD}`'dan okunuyor.
3. `LibraryApplication`'ı bir kere çalıştır → run config oluşsun → durdur.
   **Run → Edit Configurations → LibraryApplication → Environment variables** → `DB_PASSWORD=...` (randevu-api'de yazdığın şifrenin aynısı).
4. Tekrar çalıştır → konsolda `Started LibraryApplication` görünmeli. Sonra durdur.
5. `randevu-api` açıksa **durdur** (ikisi de 8080 ister).
6. Paket: `com.eberkayk.library` — bütün sınıflar bu klasöre (`src/main/java/com/eberkayk/library`).

---

## 1. Tekrar (15 dk) — sınavdan ÖNCE, notlara bakmak serbest

1. Hafta 9 kağıt notlarını oku.
2. Tek bakış — bu hafta kaçanlar:
   - Entity sınıfı = `@Entity` + `@Table` + `@Id` + **boş constructor** (Barber'da üçünü de unutmuştun).
   - `@JoinColumn(name = "...")` → **kolonun** adı, ismin/adın değil.
   - Bir service başka bir tablonun satırına ihtiyaç duyuyorsa → o tablonun **repository'si** de constructor'a gelir.
   - JPQL'de **sınıf + alan** adı, SQL'de **tablo + kolon** adı. `sort` parametresi de **alan** adı ister, tırnak içinde.
   - `@PageableDefault(...)` metodun **üstüne** değil, `Pageable` parametresinin **önüne**.
   - Metot çağırırken parametreye **tip yazılmaz**: `repo.find(pageable)`, `repo.find(Pageable pageable)` değil.
3. Sorun varsa **şimdi** sor. Sınav başladıktan sonra soru yok.

---

## 🧪 SINAV (150 dk)

| Bölüm             | Nerede          | Puan | Önerilen süre |
| ----------------- | --------------- | ---- | ------------- |
| A — Teori         | `SINAV.md`      | 25   | 25 dk         |
| B — Çıktı tahmini | `SINAV.md`      | 25   | 25 dk         |
| C — Sıfırdan kod  | `exam/` projesi | 50   | 100 dk        |

### Konu bazında puan

| Konu                              | Sorular            | Puan |
| --------------------------------- | ------------------ | ---- |
| ORM / entity / repository         | A1, A2, A3, B4     | 14   |
| Kısıtlar / ddl-auto               | A4, B3             | 9    |
| 1-N ilişki                        | A5                 | 3    |
| N+1 / join fetch / JPQL           | A6, A7, B2         | 12   |
| Pagination                        | A8, B1             | 7    |
| Java temelleri (Optional, bölme)  | B5                 | 5    |
| JPA ile API (sıfırdan)            | C1–C7              | 50   |
| **Toplam**                        |                    | 100  |

---

### Bölüm A + B → `SINAV.md`

Sorular orada hazır.

---

### Bölüm C — Sıfırdan kod (50p) → `exam/src/main/java/com/eberkayk/library/`

Küçük bir **kütüphane API'si**: yazarlar ve kitaplar. **Bir yazarın çok kitabı olur, her kitabın tek yazarı vardır.**
Yazmadan önce koşul listesini oku, bitince `SINAV.md`'deki spec ritüelinde her koşulu ✔ diye işaretle.

Veritabanı **boş** başlar. Tabloları Hibernate kurar (`ddl-auto=update` hazır).

---

#### C1. Entity'ler (12p)

**`Author`** → tablo adı **`authors`**

| Alan   | Tip       | Kural                          |
| ------ | --------- | ------------------------------ |
| `id`   | `Integer` | veritabanı üretir (1, 2, 3...) |
| `name` | `String`  | DB'de boş (NULL) olamaz        |

**`Book`** → tablo adı **`books`**

| Alan     | Tip       | Kural                                                          |
| -------- | --------- | -------------------------------------------------------------- |
| `id`     | `Integer` | veritabanı üretir                                              |
| `title`  | `String`  | DB'de NULL olamaz                                              |
| `isbn`   | `String`  | DB'de NULL olamaz, **iki kitap aynı isbn'e sahip olamaz** (DB) |
| `author` | `Author`  | kitabın yazarı; kolon adı **`author_id`**, NULL olamaz         |

İkisinde de: JPA'nın istediği constructor + senin kullanacağın constructor + getter'lar (setter yok).

---

#### C2. DTO'lar (4p)

| Record                | Alan       | Tip       | Kural                              |
| --------------------- | ---------- | --------- | ---------------------------------- |
| `CreateAuthorRequest` | `name`     | `String`  | boş / sadece boşluk / eksik olamaz |
| `CreateBookRequest`   | `title`    | `String`  | boş / sadece boşluk / eksik olamaz |
|                       | `isbn`     | `String`  | boş / sadece boşluk / eksik olamaz |
|                       | `authorId` | `Integer` | eksik olamaz                       |

---

#### C3. Repository'ler (8p)

`AuthorRepository` ve `BookRepository` — ikisi de Spring Data interface'i.
**Hiçbir metodun gövdesini yazmıyorsun.** Ek metot adlarını / sorgularını **sen** buluyorsun:

| `BookRepository`'de olması gereken                                                          |
| -------------------------------------------------------------------------------------------- |
| verilen isbn'de kitap var mı (`boolean`)                                                     |
| bütün kitaplar **yazarlarıyla birlikte**, **sayfalı** — kitap + yazar **tek SELECT**'te gelir |
| bir yazarın kitapları, **başlığa göre** sıralı (`List<Book>`)                                |

---

#### C4. Exception'lar (3p)

İkisi de `RuntimeException`'dan türer, her biri ayrı dosyada.

| Sınıf                     | Constructor     | Mesaj (birebir)              |
| ------------------------- | --------------- | ---------------------------- |
| `AuthorNotFoundException` | `(int id)`      | `Author not found: 7`        |
| `DuplicateIsbnException`  | `(String isbn)` | `ISBN already exists: 978-1` |

---

#### C5. `LibraryService` (8p)

Tek service. Repository'ler constructor ile **dışarıdan** gelir.

| Metot                                                       | Ne yapar                                                                                                     |
| ----------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------ |
| `Author createAuthor(String name)`                          | yazarı kaydet, döndür                                                                                        |
| `Book createBook(String title, String isbn, int authorId)`  | yazar yoksa `AuthorNotFoundException` · isbn zaten varsa `DuplicateIsbnException` · yoksa kaydet, döndür     |
| `Page<Book> findBooks(Pageable pageable)`                   | sayfalı kitap listesi (yazarlarıyla)                                                                         |
| `List<Book> findBooksByAuthor(int authorId)`                | yazar yoksa `AuthorNotFoundException` · varsa kitapları başlığa göre (kitabı yoksa boş liste)                |

---

#### C6. Hata cevapları (5p)

**`ErrorResponse`** — `record`: `int status`, `String message`.

**`GlobalExceptionHandler`** — 3 handler:

| Exception                             | Status | Body örneği                                                                    |
| ------------------------------------- | ------ | ------------------------------------------------------------------------------ |
| `AuthorNotFoundException`             | 404    | `{"status":404,"message":"Author not found: 9"}`                               |
| `DuplicateIsbnException`              | 409    | `{"status":409,"message":"ISBN already exists: 111"}`                          |
| validation hatası (`@Valid` patlarsa) | 400    | `{"status":400,"message":"title must not be blank"}` → **ilk** alan + boşluk + mesaj |

---

#### C7. `LibraryController` (10p)

| İstek                                       | Başarılı cevap                                                                                     |
| ------------------------------------------- | -------------------------------------------------------------------------------------------------- |
| `POST /authors` (body doğrulanır)           | **201** + `Location: /authors/{yeni id}` + body'de yazar                                           |
| `POST /books` (body doğrulanır)             | **201** + `Location: /books/{yeni id}` + body'de kitap (içinde `"author":{...}`)                   |
| `GET /books`                                | 200 + sayfa. **Varsayılan:** sayfa başına **3** kitap, **başlığa göre**, aynı başlıkta **id'ye göre** |
| `GET /authors/{id}/books`                   | 200 + liste                                                                                        |

`application.properties`'te `max-page-size=20` hazır — `?size=100` gelirse 20'ye kesilir, senin bir şey yapmana gerek yok.

---

#### Kendi kontrolün için (Postman, sırayla, DB boş)

| #   | İstek                                                          | Beklenen                                |
| --- | -------------------------------------------------------------- | --------------------------------------- |
| 1   | `POST /authors` `{"name":"Frank Herbert"}`                     | 201, `Location: /authors/1`             |
| 2   | `POST /books` `{"title":"Dune","isbn":"111","authorId":1}`     | 201, `Location: /books/1`, içinde yazar |
| 3   | `POST /books` `{"title":"Dune 2","isbn":"111","authorId":1}`   | 409 `ISBN already exists: 111`          |
| 4   | `GET /authors/9/books`                                         | 404 `Author not found: 9`               |
| 5   | `GET /books` → konsola bak                                     | `join` içeren **tek** kitap SELECT'i    |

(Bunlar benim 19 kontrolümün bir kısmı. Kalanları sen düşün: spec'teki her satır bir kontrol.)

Denemeden sonra DB'yi temizlemek istersen: `psql` → `\c library_exam` → `DROP TABLE books, authors;` → uygulamayı yeniden başlat.

---

## ☕ Bitince

`SINAV.md` + `exam/` kaydet, uygulamayı **durdur**, chat'e **"bitti"** yaz.
Ben: C'yi **boş** bir veritabanında kendim açıp 19 istekle deniyorum (SQL sayısı dahil), A + B'yi okuyorum → konu bazında not.
Sonra yanlışları birlikte düzeltiyoruz.

---

## 🧩 Sınavdan sonra — LeetCode (30 dk)

| #   | Problem                                                                                      | Konu                                             |
| --- | -------------------------------------------------------------------------------------------- | ------------------------------------------------ |
| L1  | [1721. Swapping Nodes in a Linked List](https://leetcode.com/problems/swapping-nodes-in-a-linked-list/) | baştan k. ve sondan k. düğüm (LC 19'daki iki işaretçi) |
| L2  | [620. Not Boring Movies](https://leetcode.com/problems/not-boring-movies/)                   | `WHERE` + tek sayı (`%`) + `ORDER BY ... DESC` (PostgreSQL) |

---

## 🔧 GIT (10 dk)

```bash
git add hafta-09/gun-06
git status            # sadece .md, .java, pom.xml, mvnw, .mvn, application.properties
git commit -m "feat: day 55 - week 9 exam"
git push
```

Not verildikten sonra: `ILERLEME.md` → Gün 55 logu + **Haftalık Kontrol tablosunda Hafta 9 satırı** → `docs: day 55 progress log`.
(ILERLEME satırlarını ben hazırlarım.)

---

## ✅ Gün Sonu

- [ ] Kurulum (Maven panelinde `exam`, `DB_PASSWORD`, uygulama açılıyor)
- [ ] Tekrar 15 dk
- [ ] Sınav: `SINAV.md` A + B, `exam/` C1–C7
- [ ] Not → yanlışları düzelt
- [ ] LeetCode 1721 + SQL 620
- [ ] Commit + push

Sayaç: 103 + 1 (L2) = **104** SQL sorusu.
**Sonraki:** Hafta 10 — Test (JUnit 5 + Mockito, `@WebMvcTest`, `@DataJpaTest`).

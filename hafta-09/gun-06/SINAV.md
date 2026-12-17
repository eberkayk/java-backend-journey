# Hafta 9 Sınavı — Gün 55 (Spring Data JPA)

Başlangıç saati:
Bitiş saati:

Kapalı kitap. Not, eski kod, internet, AI yok. Sadece `Cevap:` satırlarını doldur.

---

## Bölüm A — Teori (her biri 1–3 cümle) · 25 puan

**A1. (3p)** JDBC ile çalışırken her sorgu için SQL'i elle yazıp, `ResultSet`'ten gelen her satırı elle nesneye çeviriyorduk.
ORM (Hibernate) bu iki işten hangisini / hangilerini bizim yerimize yapıyor?
Sonra: bir `record`'un alanları `final`'dır ve tek constructor'ı **bütün alanları** ister:
```java
public record Book(Integer id, String title) {}   // new Book() yazılamaz, book.title değiştirilemez
```
Hibernate DB'den bir satır okuyunca önce **boş** bir nesne kurup alanlarını **sonradan** dolduruyor. Bu yüzden record neden entity olamaz (2 sebep)?
Cevap:orm bizim yerimize gelen satırları nesneye çevirir. ve bazı özel durumlardaki sql'leri bizim yerimize yazar. record entity olamaz çünkü sonradan değiştirilemez ve parametresiz yeni bir nesne oluşturulamaz.

**A2. (3p)**
```java
@Id
@GeneratedValue(strategy = GenerationType.IDENTITY)
private Integer id;
```
id'yi kim üretiyor (Java mı, veritabanı mı)? `new Book("Dune", "111", author)` yazdıktan hemen sonra, `save`'den **önce** `getId()` ne döner?
Bu yüzden tip neden `int` değil de `Integer`?
Cevap: id'yi veritabanı üretiyor. getId() 0 döner çünkü nesne henüz veritabanına kayıtlı değil. neden int değil de Integer olduğunu bilmiyorum.

**A3. (3p)** `public interface BookRepository extends JpaRepository<Book, Integer> {}`
(a) `<Book, Integer>` içindeki iki tip neyi söylüyor?
(b) Hiç metot yazmadan kullanabildiğin 3 metot adı yaz.
(c) `boolean existsByIsbn(String isbn);` satırının gövdesini hiç yazmıyoruz — çalışan kodu kim, neye bakarak üretiyor?
Cevap: a) repo'nun book tipinde nesneleri tutacağını ve bunları integer ile etiketleyip saklayacağını b) findAll findById delete c) hibernate metod adına göre üretiyor

**A4. (4p)** Kitabın başlığı için iki ayrı koruma var:
```java
// entity
@Column(nullable = false) private String title;
// DTO
public record CreateBookRequest(@NotBlank String title, ...) {}
```
(a) Hangisi hangi katmanda çalışıyor, hangisi hangi hatayı üretiyor? `@NotBlank` varken `nullable = false` neden yine lazım (1 sebep)?
(b) `title` kolonu tabloda **zaten vardı** (NULL'a izin veriyordu). Sonradan `nullable = false` ekledin, `ddl-auto=update` ile yeniden başlattın. Tablodaki kolon NOT NULL olur mu?
Cevap: a) DTO controller katmanında entity repo katmanında. çünkü db'e başka yollardan da erişim sağlanıp title eklenmeye çalışılabilir, bunu engellemek için.
b) olmaz

**A5. (3p)**
```java
@ManyToOne
@JoinColumn(name = "author_id")
private Author author;
```
`author_id` nedir, hangi tablodadır? 1-N ilişkide (bir yazar → çok kitap) bağlantı kolonu neden `authors` tablosunda değil de `books` tablosunda durur?
Cevap: author_id kitap tablosundadır, yazar tablosundaki yazarın id'sini gösterir. çünkü tersi olsaydı yazar tablosunda bir yazar için birden çok kitap değeri girilmesi gerekirdi.

**A6. (4p)** Tabloda **10 kitap** var, bu kitapların **4 farklı** yazarı var. `@ManyToOne` varsayılan (EAGER), `bookRepo.findAll()` çağrıldı.
(a) Kaç SQL çalışır? Neden? Bu duruma ne ad veriyoruz?
(b) `@ManyToOne(fetch = FetchType.LAZY)` yaptın, endpoint listeyi JSON olarak döndürüyor. SQL sayısı azalır mı? Neden?
Cevap: a) 5 sql çalışır, buna N+1 denir. b) azalmaz çünkü JSON olarak yazılırken yazarları bulmak için olan sorgular yine çalışır.

**A7. (3p)** `@Query("select b from Book b join fetch b.author")`
Burada `Book` ve `author` nedir (tablo mu, kolon mu, sınıf mı, alan mı)? Aynı şeyi düz SQL'de yazsan yerlerine ne gelirdi?
`join fetch` düz `join`'den ne farklı yapıyor (1 cümle)?
Cevap: Book sınıf, author alan. SELECT * FROM Book b JOIN Author a ON b.author_id = a.id;
join fetch join'den farklı olarak eşleştirme yapılacak alanın adını bilir ve tabloları ona göre birleştirir. 

**A8. (2p)** `ORDER BY title LIMIT 3 OFFSET 3` — iki kitabın başlığı aynıysa sayfalarda ne sorun çıkabilir? Nasıl çözülür?
Cevap: bir kitap iki sayfada gçrünürken bir kitap hiçbir sayfada görünmeyebilir. ikinci bir sıralama kıstası vererek (çoğunlukla id) çözülür.

---

## Bölüm B — Çıktı tahmini (ÇALIŞTIRMADAN) · 25 puan (her blok 5p)

B1–B4 için ortak kod (C'deki API ile aynı):

```java
@Entity @Table(name = "authors")
public class Author {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Integer id;
    @Column(nullable = false) private String name;
    // boş ctor, ctor(name), getter'lar
}

@Entity @Table(name = "books")
public class Book {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Integer id;
    @Column(nullable = false) private String title;
    @Column(nullable = false, unique = true) private String isbn;
    @ManyToOne @JoinColumn(name = "author_id", nullable = false) private Author author;
    // boş ctor, ctor(title, isbn, author), getter'lar
}
```

Tablolardaki veri (show-sql açık, `max-page-size=20`):

```
authors                   books
id | name                 id | title      | isbn | author_id
---+---------------       ---+------------+------+----------
 1 | Ursula Le Guin        1 | Dune       | 111  | 2
 2 | Frank Herbert         2 | Atlas      | 222  | 1
 3 | Toni Morrison         3 | Emma       | 333  | 3
                           4 | Beloved    | 444  | 3
                           5 | Atlas      | 555  | 2
                           6 | Clean Code | 666  | 1
```

**B1.** Pagination. Controller:
```java
@GetMapping("/books")
Page<Book> books(@PageableDefault(size = 3, sort = {"title", "id"}) Pageable pageable) {
    return service.findBooks(pageable);   // join fetch + Pageable
}
```
```
1) GET /books              → kitapların id'leri sırayla + "page":{size, number, totalElements, totalPages}
2) GET /books?page=1       → kitapların id'leri sırayla
3) GET /books?page=2       → status + content
4) GET /books?size=100     → "page" içindeki size kaç?
5) GET /books?sort=price   → status
```
Cevap:
1) 2, 5, 4 page:{size:3, number:0 totalElements:6, totalPages:2}
2) 6, 1, 3
3) 200 + []
4) 20
5) 400 Bad Request

**B2.** SQL sayısı. Her senaryoda konsolda kaç tane `Hibernate: ...` satırı çıkar? (Veri yukarıdaki tablo: 6 kitap, 3 farklı yazar.)
```
a) @ManyToOne (varsayılan), endpoint bookRepo.findAll()'u JSON döndürüyor
b) @ManyToOne(fetch = FetchType.LAZY), aynı endpoint
c) @Query("select b from Book b join fetch b.author") List<Book> ... — sayfalama yok
d) join fetch + Pageable: GET /books          (sayfa başına 3)
e) join fetch + Pageable: GET /books?size=10
```
Cevap:
a) 4
b) 4
c) 1
d) 2
e) 1

**B3.** Kısıtlar. Her biri ayrı senaryo, tablolar yukarıdaki gibi dolu, `ddl-auto=update`.
```
a) Book'a yeni alan eklendi:  @Column(nullable = false) private Integer pageCount;
   Uygulama yeniden başlatıldı. Hibernate hangi komutu dener, başarılı olur mu, uygulama açılır mı?
b) psql: INSERT INTO books (title, isbn, author_id) VALUES ('Z', '777', 99);   → olur mu? olmazsa neden?
c) psql: INSERT INTO books (isbn, author_id) VALUES ('778', 1);               → olur mu? olmazsa neden?
d) Service'te existsByIsbn kontrolünü yazmayı UNUTTUN (handler'da sadece 404/409/400 var).
   POST /books {"title":"X","isbn":"111","authorId":1}  → status?
e) POST /books {"title":"X","isbn":"999"}   → status + message?
```
Cevap:
a) auto-update dener, başarılı olamaz, uygulama açılır.
b) olur
c) olmaz isbn nullable=false
d) 400 
e) 400 Author must not be null

**B4.** `BookRepository`'ye aşağıdakilerden **biri** eklendi. Uygulama **açılır mı**? Açılmazsa neden (1 kısa cümle)?
```java
a) boolean existsByIsbn(String isbn);
b) List<Book> findByAuthorIdOrderByTitle(Integer authorId);
c) List<Book> findByName(String name);
d) @Query("select b from books b join fetch b.author")      Page<Book> x(Pageable p);
e) @Query("select b from Book b join fetch b.author_id")    Page<Book> y(Pageable p);
```
Cevap:
a) açılır
b) açılır
c) açılmaz, book'da name diye bir alan yok
d) açılmaz books sınıf adı değil
e) açılmaz author_id alan adı değil

**B5.** Çıktı ne? Exception olan satırda exception'ın **adını** yaz.
```java
Optional<String> a = Optional.of("Ali");
Optional<String> b = Optional.empty();
int total = 23, size = 5;

System.out.println(a.map(String::toUpperCase));     // satır 1
System.out.println(b.map(String::toUpperCase));     // satır 2
System.out.println(total / size);                   // satır 3
System.out.println((total + size - 1) / size);      // satır 4
System.out.println(b.orElseThrow());                // satır 5
```
Cevap:
satır 1: Optional[ALI]
satır 2: Optional.empty
satır 3: 4
satır 4: 5
satır 5: NoSuchElementException

---

## Bölüm C — Sıfırdan kod · 50 puan

Spec `DERS.md`'de. Kod `exam/` projesinde. Burada sadece spec ritüeli (bitince `[x]`):

```
C1 entity:     [ ] Author @Entity/@Table  [ ] Book @Entity/@Table  [ ] id'ler DB üretir     [ ] boş ctor'lar
               [ ] name/title NOT NULL    [ ] isbn NOT NULL + unique                          [ ] author ilişkisi author_id NOT NULL
C2 DTO:        [ ] name kuralı            [ ] title kuralı          [ ] isbn kuralı           [ ] authorId eksik olamaz
C3 repo:       [ ] iki interface          [ ] isbn var mı           [ ] sayfalı + tek SELECT  [ ] yazarın kitapları başlığa göre
C4 exception:  [ ] NotFound mesajı        [ ] Duplicate mesajı
C5 service:    [ ] repo'lar dışarıdan     [ ] createBook 404        [ ] createBook 409        [ ] findBooksByAuthor 404 / []
C6 handler:    [ ] 404                    [ ] 409                   [ ] 400 "alan mesaj"
C7 controller: [ ] POST /authors 201+Loc  [ ] POST /books 201+Loc   [ ] GET /books 3 / title,id  [ ] GET /authors/{id}/books
```

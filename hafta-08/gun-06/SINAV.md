# Hafta 8 Sınavı — Gün 49 (Spring Boot)

Başlangıç saati:
Bitiş saati:

Kapalı kitap. Not, eski kod, internet, AI yok. Sadece `Cevap:` satırlarını doldur.

---

## Bölüm A — Teori (her biri 1–3 cümle) · 25 puan

**A1. (3p)** Spring'siz bir uygulamada nesneleri `main` içinde biz `new` ile kurup birbirine veriyorduk:
```java
TodoRepository repo = new InMemoryTodoRepository();
TodoService service = new TodoService(repo);
TodoController controller = new TodoController(service);
```
Spring Boot'ta bu satırları kim yapıyor? "Inversion of Control" (kontrolün tersine çevrilmesi) burada neyin tersine çevrilmesi?
Cevap: bean'ler ile nesneler oluşturuluyor @Repository @Controller gibi beanler hangi türde nesne üretileceğini etiketliyor. burada kendi yarattığımız nesneleri spring boot kendi yaratıyor buna IoC debir.

**A2. (4p)** "Bean" nedir (1 cümle)? Aşağıdaki 4 annotation'ın her biri hangi katmandaki sınıfa konur?
`@Component` · `@Service` · `@Repository` · `@RestController`
Cevap: bean, spring'in sınıfları tanıması için konulan etiketlerdir, bu etiketlere göre gerekli nesneleri üretir.  @Service iş kurallarının olduğu yer, @Repository veri saklanan yer, @RestController isteği karşılayan yer, @Component'i bilmiyorum.

**A3. (3p)**
```java
@Service
public class TodoService {
    private final TodoRepository repo;

    public TodoService(TodoRepository repo) {
        this.repo = repo;
    }
}
```
`repo`'yu içeride `new InMemoryTodoRepository()` ile kurmak yerine neden constructor'dan alıyoruz (1 sebep)?
Bu `repo`'yu constructor'a **kim** veriyor?
Cevap: çünkü spring kendisi repo'yu oluşturuyor ve nereden istenirse oraya veriyor. bu yüzden biz oluşturmuyoruz. repo'yu constructor'a spring veriyor.

**A4. (3p)** Randevu API'de "aynı saatte iki randevu olamaz" kuralı controller'da mı, service'te mi, repository'de mi olmalı? Neden? Diğer iki katman ne iş yapar (birer cümle)?
Cevap: service'de olmalı, service iş mantığının olduğu yer. repository veri katmanı, controller da http isteklerinin karşılandığı yer.

**A5. (3p)** Her parça hangi annotation ile metoda gelir? (`@PathVariable` / `@RequestParam` / `@RequestBody`)
```
GET  /todos/5                 → 5
GET  /todos?userId=2          → 2
POST /todos   {"title":"Süt"} → {"title":"Süt"}
```
Cevap: ilki @PathVariable ikincisi @RequestParam üçüncüsü @RequestBody

**A6. (3p)** `POST /todos` metodunda body'yi neden `Todo` olarak değil de `CreateTodoRequest` (DTO) olarak alıyoruz?
```java
public record Todo(int userId, int id, String title, boolean completed) {}
public record CreateTodoRequest(String title, int userId) {}
```
Cevap: çünkü userId ve id dışarıdan verilmemeli.

**A7. (3p)** Randevu API'de iki istek de reddedildi:
(1) `startTime` geçmiş bir tarih → **400**. (2) `startTime` dolu bir saat → **409**.
Birini **validation** (annotation) yakaladı, diğerini **service**. Hangisi hangisi, neden ikisi aynı yerde yakalanamaz?
Cevap: 400'ü validation yakaladı, 409'u service. 400 record yaratılırken gelen veriyi kontrol ederken yakalanır, 409 service'de iş mantığına aykırı bir durum olup olmadığına göre yakalanır.

**A8. (3p)** `@RestControllerAdvice` sınıfı hangi sorunu çözüyor (öncesinde controller'larda ne yazıyorduk)?
Service bir exception fırlattı ama advice'ta o exception için handler **yok** → istemci ne görür?
Cevap: öncesinde controller'da hata durumlarında veya hatasız durumlarda isteklerin ne döndüreceğini yazıyorduk tek tek, @RestControllerAdvice ile bu tüm istek cevaplarını tek yerde toplayıp oradan kontrol ediyoruz.
advice'da o exception için handler yoksa istemci 500 Internal Server Error görür

---

## Bölüm B — Çıktı tahmini (ÇALIŞTIRMADAN) · 25 puan (her blok 5p)

**B1.** Uygulama **yeni açıldı**. İçinde kitap **1** ve **2** var. Kod:

```java
@Service
public class BookService {
    // ... map'te 1 ve 2 var
    public Book findById(int id) {
        return repo.findById(id).orElseThrow(() -> new BookNotFoundException(id)); // mesaj: "Book not found: " + id
    }
    public int count() { return repo.count(); }
    public void delete(int id) {
        if (!repo.deleteById(id)) {
            throw new IllegalStateException("cannot delete " + id);
        }
    }
}

@RestController
public class BookController {
    // ... service constructor ile geliyor
    @GetMapping("/books/{id}")    Book one(@PathVariable int id) { return service.findById(id); }
    @GetMapping("/books/count")   int count() { return service.count(); }
    @DeleteMapping("/books/{id}") ResponseEntity<Void> delete(@PathVariable int id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}

@RestControllerAdvice
public class GlobalExceptionHandler {
    // SADECE BookNotFoundException → 404 {"status":404,"message":...}
}
```

İstekler bu sırayla. Her satır için **status** yaz; 3. satırda **body**'yi de yaz.
```
1) GET    /books/1
2) GET    /books/count
3) GET    /books/7
4) DELETE /books/2
5) DELETE /books/2
6) GET    /books/abc
7) POST   /books/1
```
Cevap:
1) 200 OK
2) 200 OK
3) 404 Not Found message: Book not found: 7
4) 204 No Content
5) 500 Internal Server Error
6) 400 Bad Request
7) 405 Method Not Allowed

**B2.** Üç ayrı senaryo. Her biri için: uygulama **açılır mı**? Açılmazsa neden? Açılırsa `GET /notes` ne döner (status)?
Her senaryoda geri kalan her şey doğru (`NoteService`'te `@Service`, controller'da `@GetMapping("/notes")` var vs.).

```java
// (a) — @Repository silinmiş
public class InMemoryNoteRepository implements NoteRepository { ... }

// (b) — NoteService'te @Service silinmiş; controller constructor'da NoteService istiyor
public class NoteService { ... }

// (c) — controller'da @RestController silinmiş
public class NoteController {
    @GetMapping("/notes") List<Note> all() { ... }
}
```
Cevap:
(a) açılmaz, spring bean olmadığı için repo üretemez ve istenen yerlere veremez. 
(b) açılmaz, spring bean olmadığı için service üretemez ve istenen yerlere veremez.
(c) açılmaz, spring bean olmadığı için controller üretemez ve gelen istekleri nerede karşılayacağını bilemez

**B3.** DTO ve handler:
```java
public record CreateUserRequest(@NotBlank String name, @Positive int age) {}

// controller: @PostMapping("/users") → @Valid @RequestBody CreateUserRequest → başarılıysa 201
// advice: MethodArgumentNotValidException → 400 {"status":400,"message": <ilk alan> + " " + <mesaj>}
```
Her body için **status** + **message** yaz (message yoksa "Spring'in kendi cevabı" yaz).
```
a) {"name": "Ali", "age": 30}
b) {"name": "   ", "age": 30}
c) {"name": "Ali", "age": 0}
d) {"name": "Ali"}
e) {"age": 5}
```
Cevap:
a) 201 Created
b) 400 Bad Request message: "name must not be blank"
c) 400 Bad Request message: "age must be positive"
d) 400 Bad Request message: "age must not be null"
e) 400 Bad Request message: "name must not be null"

**B4.** Çıktı ne? Exception olan satırda exception'ın **adını** yaz.
```java
Optional<String> a = Optional.of("Ali");
Optional<String> b = Optional.empty();

System.out.println(a);                 // satır 1
System.out.println(a.orElse("yok"));   // satır 2
System.out.println(b);                 // satır 3
System.out.println(b.orElse("yok"));   // satır 4
System.out.println(b.orElseThrow());   // satır 5
```
Cevap:
satır 1: Optional[Ali]
satır 2: Ali
satır 3: Optional.empty
satır 4: yok
satır 5: bilmiyorum hangi exception olduğunu

**B5.** Çıktı ne? (3 satır)
```java
// ListNode: int val; ListNode next;
static int middle(ListNode head) {
    ListNode slow = head, fast = head;
    while (fast != null && fast.next != null) {
        slow = slow.next;
        fast = fast.next.next;
    }
    return slow.val;
}

// list5: 1 -> 2 -> 3 -> 4 -> 5 -> null
// list4: 1 -> 2 -> 3 -> 4 -> null
System.out.println(middle(list5));                    // satır 1
System.out.println(middle(list4));                    // satır 2

ListNode head = list4;          // 1 -> 2 -> 3 -> 4
ListNode prev = null, cur = head;
while (cur != null) {
    ListNode next = cur.next; //2
    cur.next = prev; //null
    prev = cur; // 1
    cur = next; //2
}
System.out.println(prev.val + " " + prev.next.val + " " + head.val + " " + (head.next == null));   // satır 3
```
Cevap:
satır 1: 3
satır 2: 3
satır 3: 4 3 4 true

---

## Bölüm C — Sıfırdan kod · 50 puan

Spec `DERS.md`'de. Kod `exam/` projesinde. Burada sadece spec ritüeli (bitince `[x]`):

```
C1 records:    [ ] Product 3 alan        [ ] name kuralı           [ ] stock eksik olamaz   [ ] stock > 0
C2 repo:       [ ] interface 4 metot     [ ] bean                  [ ] id 1'den başlar      [ ] findAll id sırası
               [ ] findById Optional     [ ] existsByName
C3 exceptions: [ ] NotFound mesajı       [ ] Duplicate mesajı
C4 service:    [ ] bean                  [ ] repo dışarıdan        [ ] minStock null → hepsi
               [ ] minStock >= filtresi  [ ] findById → NotFound   [ ] aynı isim → Duplicate
C5 handler:    [ ] 404                   [ ] 409                   [ ] 400 "alan mesaj"
C6 controller: [ ] GET liste + minStock  [ ] GET {id}              [ ] POST @Valid          [ ] 201 + Location
```

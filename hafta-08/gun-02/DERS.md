# Hafta 8 · Gün 2 (Gün 45) — Service katmanı, URL'den/body'den veri, ResponseEntity

**Hedef:** todo-server'da (Gün 41) elle yazdığın 4 endpoint'i Spring'e taşımak:
`GET /todos/{id}`, `GET /todos?userId=2`, `POST /todos`, `DELETE /todos/{id}`.
Gün sonunda: el yapımı router + `parsePositiveInt` + `sendJson` yok, işi Spring yapıyor, sen sadece **kuralı** yazıyorsun.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/todo-api` (dünkü). Paket: `com.eberkayk.todo_api`.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** `@Repository`'yi sınıf yerine **interface'e** koydun. Uygulama açılır mı? Neden?
```java
@Repository
public interface TodoRepository { ... }

public class InMemoryTodoRepository implements TodoRepository { ... }   // etiket yok
```

**S2.** Liste: `1 → 2 → 3`. Ne yazdırır? `head` `null` olsaydı ne olurdu?
```java
ListNode cur = head;
while (cur.next != null) {
    cur = cur.next;
}
System.out.println(cur.val);
```

**S3.** (SQL) `users`: Ali, Veli. `orders`: Veli'nin 2 siparişi var, Ali'nin hiç yok. Ali'nin satırında (a) ve (b) kaç yazar?
```sql
SELECT u.name, COUNT(*) AS a, COUNT(o.id) AS b
FROM users u
LEFT JOIN orders o ON o.user_id = u.id
GROUP BY u.name;
```

**S4.** `repo.findById(99)` boş Optional dönüyor, `findById(2)` ise title'ı `"REST tasarla"` olan todo'yu. İki satır ne yazdırır?
```java
System.out.println(repo.findById(2).map(t -> t.title()).orElse("yok"));
System.out.println(repo.findById(99).map(t -> t.title()).orElse("yok"));
```

---

## 1. Ders

### 1.1 Neden bir katman daha? (Service)

todo-server'daki `handleCreate`'e bak. Tek metodda **iki farklı iş** vardı:
```java
CreateTodoRequest request = readBody(ex, ...);            // HTTP işi: body'yi oku
if (request.title() == null || request.title().isBlank())  // KURAL: başlık boş olamaz
    sendError(ex, 400, "Title is blank");                  // HTTP işi: cevap gönder
```

Benzetme: **restoran.**
- **Garson (Controller):** siparişi alır, tabağı masaya getirir. Yemek yapmaz.
- **Aşçı (Service):** kuralları bilir: "bayat malzemeyle yemek yapılmaz", "başlık boş olamaz".
- **Kiler (Repository):** malzemeyi saklar, ister getir ister koy. Kural bilmez.

Neden ayırıyoruz? Yarın aynı "todo oluştur" işi başka bir yerden de çağrılacak (başka endpoint, zamanlanmış iş, test).
Kural garsondaysa her yere **kopyalarsın**; birini güncellemeyi unutursun. Kural aşçıdaysa **tek yerde** durur.

Yol artık şu: `İstek → Controller → Service → Repository`
Spring etiketi: `@Service` (dünkü `@Repository` gibi, sadece "bean yap" der; isim okuyana "bu iş kuralı katmanı" bilgisini verir).

### 1.2 URL'den veri almak: `@PathVariable` ve `@RequestParam`

İki farklı yerden veri gelir:
```
GET /todos/5          ← 5 YOLUN İÇİNDE     → @PathVariable
GET /todos?userId=2   ← 2 ? işaretinden sonra → @RequestParam
```
todo-server'da bunu elle yapıyordun: `path.split("/")`, `parts[2]`, `queryParam(ex, "userId")`, sonra `parsePositiveInt` ile `"abc"`'yi yakalamak.

Spring'de:
```java
@GetMapping("/todos/{id}")             // {id} = "buraya bir değer gelecek"
... metod(@PathVariable int id)        // Spring "5"'i int 5'e çevirir, sana verir
```
`"abc"` gelirse? Spring çeviremez → **senin metodun hiç çağrılmaz**, kendisi 400 döner.

### 1.3 Body'den veri almak: `@RequestBody`

```java
@PostMapping("/todos")
... metod(@RequestBody CreateTodoRequest req)   // JSON body → record (Jackson, Gün 40)
```
Eskiden `readBody(ex, CreateTodoRequest.class)` + `catch (IOException)` → 400 yazıyordun. Bozuk JSON gelirse Spring yine kendisi 400 döner.

### 1.4 Status kodunu sen seçmek: `ResponseEntity`

Dün `List<Todo>` döndürdün → Spring **hep 200** gönderdi. Ama artık 404, 201, 204 lazım.
Benzetme: **kargo kutusu.** İçindeki ürün = body. Kutunun üstündeki etiket = status + header'lar.
`ResponseEntity<Todo>` = "etiketini benim yazdığım, içinde Todo olan kutu".

```java
ResponseEntity.ok(todo)                          // 200 + body
ResponseEntity.notFound().build()                // 404, body yok
ResponseEntity.noContent().build()               // 204, body yok
ResponseEntity.badRequest().build()              // 400, body yok
ResponseEntity.created(URI.create("/todos/" + id)).body(todo)   // 201 + Location header + body
```
`build()` = "içi boş kutuyu kapat". `body(x)` = "x'i koy ve kapat".

### Kağıda Yaz
```
Controller = garson (HTTP)  · Service = aşçı (kural)  · Repository = kiler (veri)
@Service → kural katmanı bean'i
/todos/5        → @PathVariable int id     ("abc" → Spring 400, metod çağrılmaz)
/todos?userId=2 → @RequestParam
JSON body       → @RequestBody Record
ResponseEntity  = status + header + body (kargo kutusu)
ok(x) 200 · created(uri).body(x) 201 · noContent() 204 · notFound() 404 · badRequest() 400
```

---

## 2. Görev A — TodoService (chat'te, tek tek)

### Sınıf: `TodoService`
- Etiket: `@Service`
- Alan: `private final TodoRepository repo;`
- Constructor: `TodoService(TodoRepository repo)`
- Metod (bugün ilki bu, diğerleri görevlerde eklenecek):
  - `List<Todo> findAll()` → `repo.findAll()`

### Değişiklik: `TodoController`
- Alan artık `TodoRepository repo` **değil** → `private final TodoService service;`
- Constructor da `TodoService` alır.
- `GET /todos` → `service.findAll()`

**A1.** Yukarıdakini yap, çalıştır, `http://localhost:8080/todos`. `A1: kaç todo ___`

**A2.** (düşünme) Spring şimdi 3 bean yapıyor. Hangi sırayla? Neden?
`A2: önce ___ , sonra ___ , en son ___`

---

## 3. Görev B — `GET /todos/{id}`

**Service'e ekle:** `Optional<Todo> findById(int id)` → repo'ya sor.

**Controller'a ekle:**
- `GET /todos/{id}`
- Dönüş tipi: `ResponseEntity<Todo>`
- Koşullar:
  - [ ] todo varsa → **200** + todo
  - [ ] yoksa → **404**, body yok

**B1.** Tarayıcıda `/todos/2` ve `/todos/99`. `B1: 2 → ___ , 99 → ___`

**B2. Deney.** `/todos/abc` → status kaç? Bu kontrolü sen yazdın mı? `B2: ___`

**B3. Deney.** `/todos/-3` → status kaç? Neden 400 değil? `B3: ___`

---

## 4. Görev C — `GET /todos?userId=2`

**Service'e ekle:** `List<Todo> findByUser(int userId)` → repo'ya sor.

**Controller'daki `GET /todos`'u değiştir:**
- Parametre: `@RequestParam(required = false) Integer userId`
  - `required = false` = "bu parametre gelmeyebilir".
  - `int` değil **`Integer`**: gelmezse değeri `null` olur (`int` `null` olamaz).
- Koşullar:
  - [ ] `userId` gelmediyse → hepsi
  - [ ] geldiyse → sadece o kullanıcınınkiler

**C1.** `/todos?userId=2` ve `/todos`. `C1: userId=2 → ___ todo , parametresiz → ___ todo`

**C2. Deney.** `/todos?userId=abc` → `C2: status ___`

---

## 5. Görev D — `POST /todos`

### Record: `CreateTodoRequest`
todo-server'dan kopyala (paketi `com.eberkayk.todo_api` yap): `record CreateTodoRequest(String title, int userId)`

### Service'e ekle: `Todo create(String title, int userId)`
Koşullar (spec ritüeli: kodlamadan önce chat'te say, bitince işaretle):
- [ ] `title` `null` veya boş/sadece boşluk → `throw new IllegalArgumentException("Title is blank")`
- [ ] `userId <= 0` → `throw new IllegalArgumentException("Invalid userId")`
- [ ] ikisi de tamamsa → `repo.create(title, userId)` sonucunu döndür

### Controller'a ekle
- `POST /todos`, parametre `@RequestBody CreateTodoRequest req`
- Dönüş tipi: `ResponseEntity<Todo>`
- Koşullar:
  - [ ] başarılı → **201** + `Location: /todos/{yeni id}` + todo body'de
  - [ ] service `IllegalArgumentException` fırlatırsa → **400** (try/catch)

> try/catch'i controller'a yazmak **geçici**. Birkaç gün sonra bütün hataları tek bir yerde yakalayacağız; o zaman bu catch silinecek.

**D1. Postman** (Gün 42'deki gibi). `POST http://localhost:8080/todos`, Body → raw → JSON. 4 istek:

```
(1) {"title": "Yeni", "userId": 1}
(2) {"title": "   ", "userId": 1}
(3) {"title": "Yeni"}
(4) {"title": "Yeni",
```
`D1: (1) status ___ , Location ___  (2) ___  (3) ___  (4) ___`

**D2.** (düşünme) (2)'deki 400'ü **kim** verdi, (4)'tekini **kim**? `D2: ___`

---

## 6. Görev E — `DELETE /todos/{id}`

**Service'e ekle:** `boolean delete(int id)` → repo'ya sor.

**Controller'a ekle:**
- `DELETE /todos/{id}`, dönüş tipi `ResponseEntity<Void>` (`Void` = "body hiç olmayacak")
- Koşullar:
  - [ ] silindiyse → **204**
  - [ ] yoksa → **404**

**E1. Postman.** Aynı id'yi iki kez sil. `E1: 1. → ___ , 2. → ___`

**E2. Deney.** `PUT /todos` gönder. Status kaç? Response header'larında `Allow` satırı ne diyor? Bunu kim yazdı?
`E2: status ___ , Allow: ___`

**E3.** (düşünme) `TodoHandler` (Gün 41) ile bugünkü `TodoController`'ın satır sayısını kabaca karşılaştır. Hangi işler gitti?
`E3: ___`

---

## 7. Görev F — LeetCode

**F1. LeetCode 206 — Reverse Linked List** (Easy, Java)
`1 → 2 → 3` listesini `3 → 2 → 1` yap. Dünkü `cur = cur.next` yürüyüşü + bir yenilik: okları **ters çevirmek**.
Chat'te önce kağıt üstünde 3 kutuyla oynayacağız (`prev`, `cur`, `next` — 3 değişken).

**F2. LeetCode 1084 — Sales Analysis III** (Easy, SQL)
**Sadece** 2019'un ilk çeyreğinde (2019-01-01 … 2019-03-31) satılmış ürünler. Bu aralığın dışında **bir kez bile** satıldıysa listede olmayacak.
İpucu kelimesi: `GROUP BY` + `HAVING` + `MIN` / `MAX`.

---

## ✅ Gün Sonu
- `projects/todo-api` + bu klasör → commit + push (`feat: day 45 - service layer, path/request params, post/delete, lc 206, sql 1084`)
- ILERLEME.md Gün 45 (taslağı ben çıkarırım)

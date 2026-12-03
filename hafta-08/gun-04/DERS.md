# Hafta 8 · Gün 4 (Gün 47) — Güncelleme (PUT), record'u "değiştirmek", DTO

**Hedef:** todo-api'de eksik kalan son harfi tamamlamak: **C**reate, **R**ead, **U**pdate, **D**elete → CRUD.
Bir de "body'nin şekli `Todo` olmak zorunda değil" fikrini görmek (DTO).
Gün sonunda: `PUT /todos/{id}` ve `GET /todos/stats` çalışıyor, ikisi için de **hiç hata kodu yazmadan** 400/404 geliyor.

**Kurallar:**
- Ders chat'te adım adım ilerler. Bu dosya **referans**.
- Takılırsan "1 ipucu ver" de.
- Proje: `projects/todo-api`. Paket: `com.eberkayk.todo_api`.

---

## 0. Isınma (cevapları chat'e yaz)

**S1.** Dün unchecked exception'ın `throws` istemediğini gördük. Peki bu derlenir mi? (`extends Exception`, `RuntimeException` değil.)
```java
class OutOfStockException extends Exception {
    OutOfStockException(String msg) { super(msg); }
}

void buy() {
    throw new OutOfStockException("stok yok");
}
```

**S2.** Ne yazdırır?
```java
try {
    System.out.println("1");
    throw new IllegalArgumentException("x");
    // System.out.println("2");  (derleyici izin vermez, o yüzden yorum)
} catch (IllegalArgumentException e) {
    System.out.println("3");
}
System.out.println("4");
```

**S3.** `Todo` bir record: `record Todo(int userId, int id, String title, boolean completed)`.
```java
Todo t = new Todo(1, 5, "a", false);
t.completed(true);
```
(a) İkinci satır derlenir mi? (b) Elimizde `t` var. `completed`'ı `true`, gerisi `t` ile aynı olan bir todo'yu **tek satırda** nasıl elde edersin? Satırı yaz.

**S4.** (SQL) Ne döner?
```sql
SELECT COALESCE(NULL, 0), COALESCE(7, 0);
```

---

## 1. Ders

### 1.1 Eksik harf: Update

Bir todo uygulaması düşün. Kullanıcı bir maddenin yanındaki kutucuğu işaretledi ("bitti").
Ekrandaki uygulama sunucuya "2 numaralı todo artık bitti" demek zorunda.
Bugün elimizde:

| Harf | Ne               | Endpoint              |
| ---- | ---------------- | --------------------- |
| C    | oluştur          | `POST /todos`         |
| R    | oku              | `GET /todos`, `/{id}` |
| U    | **güncelle**     | **yok**               |
| D    | sil              | `DELETE /todos/{id}`  |

Bugün U'yu ekliyoruz.

### 1.2 PUT: "bu id'dekini komple şununla değiştir"

Benzetme: bir başvuru formunu düzeltirken formun **tamamını** yeniden doldurup teslim ediyorsun.
Sadece değişen kutuyu değil, hepsini gönderiyorsun. Sunucu eskisini atar, yenisini koyar.

```
PUT /todos/2
{ "title": "REST tasarla v2", "completed": true }
```
- Hangi todo? → URL'den (`{id}` = 2)
- Yeni hali? → body'den

(Kardeşi `PATCH` = sadece değişen alanı gönder. Bugün yapmıyoruz, ismini duy yeter.)

### 1.3 Record değişmez — o zaman nasıl "güncelleriz"?

`Todo` bir record. Alanları `final`, set metodu yok (S3). Yani `todo.setCompleted(true)` diye bir şey **yok**.
Yapacağımız şey: **yeni** bir `Todo` oluşturmak (aynı `id`, yeni `title`/`completed`) ve map'te eskisinin **yerine koymak**.

`Map.put` aynı anahtarla tekrar çağrılınca ne yapıyordu? Eskisinin üstüne yazıyordu:
```java
map.put(2, eski);
map.put(2, yeni);   // artık 2 → yeni. eski kayboldu.
```
Yani güncelleme = "yeni nesne yap + aynı anahtara koy".

### 1.4 Body'de ne olmalı, ne olmamalı?

PUT body'sinde istemci neyi değiştirebilmeli?
- `title` → evet
- `completed` → evet
- `id` → **hayır**, URL'de zaten var
- `userId` → **hayır**, todo'nun sahibini istemci değiştiremez. Eskisinden aynen kalır.

O yüzden PUT için **ayrı** bir record yazıyoruz: `UpdateTodoRequest(title, completed)`.
`CreateTodoRequest`'i kullanamayız: onda `userId` var, `completed` yok.

### 1.5 DTO: "taşıma kutusu"

Fark ettin mi? Şimdiye kadar yazdığın record'ların bir kısmı veritabanındaki/map'teki bir şeyi temsil etmiyor:
- `CreateTodoRequest` → sadece "istemci bana ne gönderdi"
- `ErrorResponse` → sadece "istemciye hatayı nasıl göstereceğim"

Bunlara **DTO (Data Transfer Object)** denir: sadece veriyi bir yerden bir yere **taşımak** için var olan kutu.
`Todo` ise "asıl şey" (ileride JPA'da buna **entity** diyeceğiz).

Kural: **dışarıyla konuşurken DTO**. İstemcinin göndereceği ve göreceği şeyin şeklini sen seçersin, entity'nin şekline mahkûm değilsin.

Bugünkü örnek: istemci "kaç todo var, kaçı bitti?" diye soruyor. Cevap şekli:
```json
{ "total": 3, "completed": 1, "open": 2 }
```
Hiçbir `Todo`'da `total` alanı yok. Bu sadece cevap için tasarlanmış bir DTO: `TodoStats`.

### Kağıda Yaz

```
CRUD = POST / GET / PUT / DELETE
PUT /x/{id} + body = "bu id'dekini komple bununla değiştir"
Record değişmez → güncelleme = yeni nesne + aynı anahtara put
id URL'den gelir, userId eskisinden kalır, istemci sadece izin verileni gönderir
Her işleme kendi request record'u (CreateTodoRequest ≠ UpdateTodoRequest)
DTO = taşıma kutusu (request/response/error). Entity = asıl şey.
```

---

## 2. Görev A — Repository'ye `save`

### `TodoRepository` (interface) — ekle
- `Todo save(Todo todo)`

### `InMemoryTodoRepository` — ekle
- `save(Todo todo)`: map'e `todo.id()` anahtarıyla koyar, `todo`'yu döndürür.

- **A1:** `todos` map'inde 2 numara zaten varken `save(new Todo(1, 2, "yeni", true))` çağrılırsa map'te kaç tane 2 numaralı todo olur? ___

---

## 3. Görev B — Service'e `update`

### `TodoService` — ekle
- `Todo update(int id, String title, boolean completed)`
  - Önce eski todo'yu bul. **Bulunamazsa 404** olmalı → bunun için zaten yazdığın bir metot var, onu kullan.
  - Yeni `Todo` oluştur: `userId` eskisinden, `id` aynı, `title` ve `completed` parametreden.
  - `repo.save(...)` ile kaydet, sonucu döndür.

- **B1:** `update` içinde hiç `throw` yazmadın ama `PUT /todos/99` yine 404 dönecek. Exception hangi satırda doğuyor? ___

---

## 4. Görev C — `PUT /todos/{id}`

### Record: `UpdateTodoRequest` (yeni dosya)
- Alanlar: `String title`, `boolean completed`
- `title` → `@NotBlank`

### `TodoController` — ekle
- `@PutMapping("/todos/{id}")`
- Parametreler: `@PathVariable int id`, `@Valid @RequestBody UpdateTodoRequest req`
- Dönüş tipi: `Todo` (200). `ResponseEntity` gerekmez.

Test (Postman):
- **C1:** `PUT /todos/2` body `{ "title": "REST tasarla v2", "completed": true }` → status ___ , body ___
  Sonra `GET /todos/2` → ___
- **C2:** `PUT /todos/99` body `{ "title": "x", "completed": true }` → status ___ , body ___
- **C3:** `PUT /todos/2` body `{ "title": "   ", "completed": true }` → status ___ , body ___
- **C4:** `PUT /todos/3` body `{ "title": "y", "completed": false, "userId": 9, "id": 50 }` → cevaptaki `userId` ___ , `id` ___ . Neden? ___
- **C5:** C2 ve C3 için `GlobalExceptionHandler`'a kaç satır ekledin? ___

---

## 5. Görev D — `GET /todos/stats` (response DTO)

### Record: `TodoStats` (yeni dosya)
- Alanlar: `int total`, `int completed`, `int open`

### `TodoService` — ekle
- `TodoStats stats()`
  - `total` = tüm todo sayısı
  - `completed` = `completed()` değeri `true` olanların sayısı (stream + filter + count)
  - `open` = total − completed
  - Dikkat: `count()` **`long`** döner, alan `int` → çevirmen gerekecek.

### `TodoController` — ekle
- `@GetMapping("/todos/stats")` → `TodoStats` döner

Test:
- **D1:** C1'den sonra (uygulamayı yeniden başlatmadan) `GET /todos/stats` → body ___
- **D2:** (tahmin sorusu) `/todos/{id}` de `/todos/stats` adresini yakalayabilirdi (`id = "stats"`). Spring neden `stats` metoduna gönderdi? ___

---

## 6. Görev E — LeetCode

- **E1:** LeetCode 83 — Remove Duplicates from Sorted List (linked list, LC 21'in devamı)
- **E2:** LeetCode SQL 627 — Swap Salary (bugünün konusu gibi: **UPDATE** + `CASE`)

---

## ✅ Gün Sonu

- [ ] `PUT /todos/{id}` çalışıyor, 404 ve 400 ekstra kod yazmadan geliyor
- [ ] `GET /todos/stats` doğru sayıları dönüyor
- [ ] LC 83 + SQL 627 accepted
- [ ] Commit + push, ILERLEME.md

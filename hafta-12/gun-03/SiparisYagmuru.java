import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hazir arac: ayni anda cok sayida istek gonderir. (Bunu sen yazmiyorsun, sadece calistiriyorsun.)
 *
 * java SiparisYagmuru.java 1 20         -> 1 numarali urune ayni anda 20 siparis (adet 1)
 * java SiparisYagmuru.java 1 20 karisik -> ayni anda 20 siparis + 20 stok ekleme (adet 1)
 */
public class SiparisYagmuru {
    private static final String BASE = System.getProperty("base", "http://localhost:8081");
    private static final HttpClient CLIENT = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).build();

    public static void main(String[] args) throws Exception {
        int productId = Integer.parseInt(args[0]);
        int count = Integer.parseInt(args[1]);
        boolean mixed = args.length > 2 && args[2].equals("karisik");

        int before = stock(productId);
        List<CompletableFuture<Integer>> orders = new ArrayList<>();
        List<CompletableFuture<Integer>> additions = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            orders.add(send("POST", "/orders", "{\"productId\":" + productId + ",\"quantity\":1}"));
            if (mixed) {
                additions.add(send("PUT", "/products/" + productId + "/stock", "{\"amount\":1}"));
            }
        }
        Map<Integer, Integer> orderStatuses = countStatuses(orders);
        Map<Integer, Integer> additionStatuses = countStatuses(additions);
        int expected = before - orderStatuses.getOrDefault(201, 0) + additionStatuses.getOrDefault(200, 0);

        System.out.println("Siparis cevaplari (status=adet)    : " + orderStatuses);
        if (mixed) {
            System.out.println("Stok ekleme cevaplari (status=adet): " + additionStatuses);
        }
        System.out.println("Onceki stok  : " + before);
        System.out.println("Olmasi gereken: " + expected);
        System.out.println("Gercek stok  : " + stock(productId));
    }

    private static CompletableFuture<Integer> send(String method, String path, String body) {
        HttpRequest request = HttpRequest.newBuilder(URI.create(BASE + path))
                .header("Content-Type", "application/json")
                .method(method, HttpRequest.BodyPublishers.ofString(body))
                .build();
        return CLIENT.sendAsync(request, HttpResponse.BodyHandlers.ofString()).thenApply(HttpResponse::statusCode);
    }

    private static Map<Integer, Integer> countStatuses(List<CompletableFuture<Integer>> responses) {
        Map<Integer, Integer> counts = new TreeMap<>();
        for (CompletableFuture<Integer> response : responses) {
            counts.merge(response.join(), 1, Integer::sum);
        }
        return counts;
    }

    private static int stock(int productId) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(URI.create(BASE + "/products/" + productId)).build();
        String body = CLIENT.send(request, HttpResponse.BodyHandlers.ofString()).body();
        Matcher matcher = Pattern.compile("\"stock\":(\\d+)").matcher(body);
        if (!matcher.find()) {
            throw new IllegalStateException("Urun okunamadi: " + body);
        }
        return Integer.parseInt(matcher.group(1));
    }
}

package com.taskflow.notify;
import java.net.URI; import java.net.http.HttpClient; import java.net.http.HttpRequest; import java.net.http.HttpResponse;
import java.time.Duration; import java.util.concurrent.CompletableFuture;
/** Webhook-style delivery client built on the Java 11 HttpClient (used when a webhook URL is configured). */
public final class WebhookClient {
    private final HttpClient client=HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    public CompletableFuture<Integer> postJson(String url,String json){
        var req=HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(10))
            .header("Content-Type","application/json").POST(HttpRequest.BodyPublishers.ofString(json)).build();
        return client.sendAsync(req,HttpResponse.BodyHandlers.discarding()).thenApply(HttpResponse::statusCode);
    }
}

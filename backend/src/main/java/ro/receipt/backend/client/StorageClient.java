package ro.receipt.backend.client;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

@Component
public class StorageClient {

    private final RestClient client;
    private final String BUCKET_NAME="invoices";
    private final String BASE_URL;

    public StorageClient(RestClient.Builder restClientBuilder, @Value("${app.supabase-project-ref}") String supabaseProjectRef, @Value("${app.supabase-api-key")String supabaseApiKey, @Value("${app.supabase-jwt}")String supabaseJwt) {

        this.BASE_URL = "https://"+supabaseProjectRef+".supabase.co/storage/v1/object";

        String serviceRoleJwt = createServiceRoleJwt(supabaseJwt);

        HttpClient jdk = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).version(HttpClient.Version.HTTP_2).build();
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(jdk);
        factory.setReadTimeout(Duration.ofSeconds(15));
        this.client = restClientBuilder.requestFactory(new BufferingClientHttpRequestFactory(factory)).baseUrl(BASE_URL)
                .defaultHeader("apiKey", supabaseApiKey).defaultHeader("Authorization", "Bearer " + serviceRoleJwt)
                .build();

    }

    public String uploadFile(String fileName, byte[] file){

        String storageFilePath = "/" + BUCKET_NAME + "/" + fileName;
        this.client.post()
                .uri("/{bucket}/{filename}", BUCKET_NAME, fileName)
                .body(file)
                .contentType(MediaType.APPLICATION_PDF)
                .header("x-upsert", "true")
                .retrieve()
                .toBodilessEntity();

        return storageFilePath;
    }

    public byte[] downloadFile(String filePath){

        return this.client.get().uri(filePath).retrieve().body(byte[].class);
    }

    public void deleteFile(String filePath){
        this.client.delete().uri(filePath).retrieve().toBodilessEntity();
    }

    private String createServiceRoleJwt(String jwtSecret) {
        try {
            String header = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString("{\"alg\":\"HS256\",\"typ\":\"JWT\"}".getBytes(StandardCharsets.UTF_8));

            long now = Instant.now().getEpochSecond();
            long exp = now + 315_360_000L; // 10 years
            String payloadJson = String.format(
                    "{\"iss\":\"supabase\",\"role\":\"service_role\",\"iat\":%d,\"exp\":%d}", now, exp);
            String payload = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(payloadJson.getBytes(StandardCharsets.UTF_8));

            String unsignedToken = header + "." + payload;

            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(new SecretKeySpec(jwtSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String signature = Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(hmac.doFinal(unsignedToken.getBytes(StandardCharsets.UTF_8)));

            return unsignedToken + "." + signature;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign Supabase service_role JWT", e);
        }
    }
}

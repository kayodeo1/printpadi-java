package com.printpadi.storage;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/**
 * CDI producer that picks the storage backend the same way Django's settings do:
 * Cloudflare R2 when the {@code R2_*} environment variables are set, otherwise a
 * local directory. Produced application-scoped so the S3 client is built once.
 */
@ApplicationScoped
public class StorageProducer {

    @Produces
    @ApplicationScoped
    public FileStorage fileStorage() {
        String accessKey = env("R2_ACCESS_KEY_ID");
        if (accessKey != null && !accessKey.isBlank()) {
            return new R2FileStorage(
                    accessKey,
                    env("R2_SECRET_ACCESS_KEY"),
                    env("R2_BUCKET_NAME"),
                    env("R2_ENDPOINT_URL"));
        }
        return new LocalFileStorage();
    }

    private static String env(String name) {
        return System.getenv(name);
    }
}

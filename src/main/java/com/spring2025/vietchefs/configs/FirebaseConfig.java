package com.spring2025.vietchefs.configs;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ResourceLoader;

import java.io.IOException;
import java.io.InputStream;

@Configuration
@RequiredArgsConstructor
public class FirebaseConfig {
    private final ResourceLoader resourceLoader;

    @Value("${app.firebase.credentials-location:}")
    private String credentialsLocation;

    @PostConstruct
    public void initFirebase() throws IOException {
        if (credentialsLocation.isBlank() || !FirebaseApp.getApps().isEmpty()) {
            return;
        }
        try (InputStream serviceAccount = resourceLoader.getResource(credentialsLocation).getInputStream()) {
            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();
            FirebaseApp.initializeApp(options);
        }
    }
}

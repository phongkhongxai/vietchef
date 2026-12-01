package com.spring2025.vietchefs.services.impl;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class FileStoragePracticeService {

    private final Path uploadDir = Paths.get("uploads");

    public FileStoragePracticeService() throws IOException {
        Files.createDirectories(uploadDir);
    }

    // 1. Upload file bằng MultipartFile + InputStream
    public String uploadFile(MultipartFile file) throws IOException {
        String fileName = UUID.randomUUID() + "-" + file.getOriginalFilename();
        Path targetPath = uploadDir.resolve(fileName);

        try (
                InputStream inputStream = file.getInputStream();
                OutputStream outputStream = Files.newOutputStream(targetPath)
        ) {
            inputStream.transferTo(outputStream);
        }

        return targetPath.toString();
    }

    // 2. Đọc file text bằng BufferedReader
    public String readTextFile(String fileName) throws IOException {
        Path path = uploadDir.resolve(fileName);
        StringBuilder result = new StringBuilder();

        try (
                BufferedReader reader = Files.newBufferedReader(path)
        ) {
            String line;

            while ((line = reader.readLine()) != null) {
                result.append(line).append(System.lineSeparator());
            }
        }

        return result.toString();
    }



    // 3. Ghi file text bằng BufferedWriter
    public void writeTextFile(String fileName, List<String> lines) throws IOException {
        Path path = uploadDir.resolve(fileName);

        try (
                BufferedWriter writer = Files.newBufferedWriter(path)
        ) {
            for (String line : lines) {
                writer.write(line);
                writer.newLine();
            }
        }
    }

    // 4. Copy file bằng InputStream / OutputStream
    public void copyFile(String sourceFileName, String targetFileName) throws IOException {
        Path source = uploadDir.resolve(sourceFileName);
        Path target = uploadDir.resolve(targetFileName);

        try (
                InputStream inputStream = Files.newInputStream(source);
                OutputStream outputStream = Files.newOutputStream(target)
        ) {
            inputStream.transferTo(outputStream);
        }
    }

    // 5. Đếm số dòng trong file
    public long countLines(String fileName) throws IOException {
        Path path = uploadDir.resolve(fileName);

        try (
                BufferedReader reader = Files.newBufferedReader(path)
        ) {
            return reader.lines().count();
        }
    }

    // 6. Ghi log đơn giản
    public void writeLog(String message) throws IOException {
        Path logPath = uploadDir.resolve("app.log");

        try (
                BufferedWriter writer = Files.newBufferedWriter(
                        logPath,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.APPEND
                )
        ) {
            writer.write(LocalDateTime.now() + " - " + message);
            writer.newLine();
        }
    }
}
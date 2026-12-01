package com.spring2025.vietchefs.controllers.test;

import com.spring2025.vietchefs.services.impl.FileStoragePracticeService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/v2/io")
@RequiredArgsConstructor
public class FileStoragePracticeController {

    private final FileStoragePracticeService fileService;

    @PostMapping("/upload")
    public String upload(@RequestParam("file") MultipartFile file) throws IOException {
        return fileService.uploadFile(file);
    }

    @GetMapping("/read/{fileName}")
    public String read(@PathVariable String fileName) throws IOException {
        return fileService.readTextFile(fileName);
    }

    @PostMapping("/write/{fileName}")
    public String write(@PathVariable String fileName,
                        @RequestBody List<String> lines) throws IOException {
        fileService.writeTextFile(fileName, lines);
        return "Write success";
    }

    @PostMapping("/copy")
    public String copy(@RequestParam String source,
                       @RequestParam String target) throws IOException {
        fileService.copyFile(source, target);
        return "Copy success";
    }

    @GetMapping("/count-lines/{fileName}")
    public long countLines(@PathVariable String fileName) throws IOException {
        return fileService.countLines(fileName);
    }

    @PostMapping("/log")
    public String log(@RequestParam String message) throws IOException {
        fileService.writeLog(message);
        return "Log success";
    }
}
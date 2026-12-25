package com.tcmmall.controller;

import com.tcmmall.vo.Result;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import static com.tcmmall.exception.BusinessException.require;

@RestController
@RequestMapping("/api/upload")
public class UploadController {
    private static final Set<String> EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp", "gif");
    private final Path uploadDir;

    public UploadController(@Value("${tcm.upload-dir}") Path uploadDir) {
        this.uploadDir = uploadDir.toAbsolutePath().normalize();
    }

    public record UploadedImage(String url) {}

    @PostMapping(value = "/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<UploadedImage> image(@RequestParam("file") MultipartFile file) throws IOException {
        String original = file.getOriginalFilename();
        require(!file.isEmpty() && original != null && original.lastIndexOf('.') > 0, 400, "请选择有效图片");
        require(file.getSize() <= 5L * 1024 * 1024, 413, "图片不能超过5MB");
        String ext = original.substring(original.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
        require(EXTENSIONS.contains(ext), 400, "图片格式不支持");
        try (InputStream input = file.getInputStream()) {
            require(matches(ext, input.readNBytes(12)), 400, "文件内容与图片格式不符");
        }

        Files.createDirectories(uploadDir);
        String name = UUID.randomUUID() + "." + ext;
        Path filePath = uploadDir.resolve(name);
        try (InputStream input = file.getInputStream()) {
            Files.copy(input, filePath);
        }
        return Result.success(new UploadedImage("/uploads/" + name));
    }

    private boolean matches(String extension, byte[] bytes) {
        String header = HexFormat.of().formatHex(bytes);
        return switch (extension) {
            case "jpg", "jpeg" -> header.startsWith("ffd8ff");
            case "png" -> header.startsWith("89504e470d0a1a0a");
            case "gif" -> header.startsWith("474946383761") || header.startsWith("474946383961");
            case "webp" -> header.startsWith("52494646") && bytes.length == 12
                    && "WEBP".equals(new String(bytes, 8, 4, StandardCharsets.US_ASCII));
            default -> false;
        };
    }
}

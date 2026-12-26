package com.beautystudio.service;

import com.beautystudio.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

@Service
public class FileStorageService {
    private static final Map<String, String> TYPES =
            Map.of("image/jpeg", ".jpg", "image/png", ".png", "image/webp", ".webp");
    private final Path root;

    public FileStorageService(@Value("${app.upload-dir}") String dir) throws IOException {
        this.root = Path.of(dir).toAbsolutePath().normalize();
        Files.createDirectories(root);
    }

    public Path getRoot() { return root; }

    /** Stores an image (type checked by header and magic bytes, random filename) and returns its public URL. */
    public String storeImage(MultipartFile file) {
        if (file == null || file.isEmpty()) throw ApiException.badRequest("File is required");
        String ext = TYPES.get(file.getContentType());
        if (ext == null) throw ApiException.badRequest("Only JPEG, PNG or WEBP images are allowed");
        String name = UUID.randomUUID() + ext;
        try {
            byte[] head = new byte[12];
            try (InputStream in = file.getInputStream()) {
                if (in.readNBytes(head, 0, 12) < 12 || !looksLikeImage(head))
                    throw ApiException.badRequest("File content is not a valid image");
            }
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, root.resolve(name));
            }
        } catch (IOException e) {
            throw ApiException.internal("Could not store file");
        }
        return "/uploads/" + name;
    }

    public void delete(String url) {
        if (url == null || !url.startsWith("/uploads/")) return;
        Path p = root.resolve(url.substring("/uploads/".length())).normalize();
        if (!p.startsWith(root)) return;
        try { Files.deleteIfExists(p); } catch (IOException ignored) { }
    }

    private boolean looksLikeImage(byte[] b) {
        boolean jpeg = (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
        boolean png = (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G';
        boolean webp = b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P';
        return jpeg || png || webp;
    }
}

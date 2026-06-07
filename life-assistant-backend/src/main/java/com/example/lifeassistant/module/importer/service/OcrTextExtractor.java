package com.example.lifeassistant.module.importer.service;

import com.example.lifeassistant.common.BusinessException;
import com.example.lifeassistant.common.ErrorCode;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Component
public class OcrTextExtractor {

    private static final String OCR_LANGUAGE = "chi_sim+eng";
    private static final int OCR_DPI = 200;
    private static final int MAX_PDF_OCR_PAGES = 8;
    private static final long OCR_TIMEOUT_SECONDS = 120;

    public boolean isImage(MultipartFile file) {
        String contentType = file.getContentType();
        if (contentType != null && contentType.toLowerCase(Locale.ROOT).startsWith("image/")) {
            return true;
        }
        String filename = file.getOriginalFilename();
        return hasExtension(filename, ".png", ".jpg", ".jpeg", ".bmp", ".tif", ".tiff", ".webp");
    }

    public boolean isPdf(MultipartFile file) {
        String contentType = file.getContentType();
        if ("application/pdf".equalsIgnoreCase(contentType)) {
            return true;
        }
        return hasExtension(file.getOriginalFilename(), ".pdf");
    }

    public String extractImageText(MultipartFile file) {
        Path workDir = createWorkDir();
        try {
            Path image = workDir.resolve("upload" + suffixFor(file.getOriginalFilename(), ".png"));
            file.transferTo(image);
            return normalize(runTesseract(image));
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "图片 OCR 读取失败：" + ex.getMessage());
        } finally {
            deleteQuietly(workDir);
        }
    }

    public String extractPdfText(MultipartFile file) {
        Path workDir = createWorkDir();
        try (InputStream inputStream = file.getInputStream(); PDDocument document = PDDocument.load(inputStream)) {
            PDFRenderer renderer = new PDFRenderer(document);
            int pages = Math.min(document.getNumberOfPages(), MAX_PDF_OCR_PAGES);
            StringBuilder text = new StringBuilder();
            for (int pageIndex = 0; pageIndex < pages; pageIndex++) {
                BufferedImage image = renderer.renderImageWithDPI(pageIndex, OCR_DPI, ImageType.RGB);
                Path pageImage = workDir.resolve("page-" + (pageIndex + 1) + ".png");
                ImageIO.write(image, "png", pageImage.toFile());
                String pageText = normalize(runTesseract(pageImage));
                if (StringUtils.hasText(pageText)) {
                    text.append("\n\n[PDF OCR 第 ").append(pageIndex + 1).append(" 页]\n").append(pageText);
                }
            }
            return text.toString().trim();
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "PDF OCR 读取失败：" + ex.getMessage());
        } finally {
            deleteQuietly(workDir);
        }
    }

    private String runTesseract(Path image) {
        ProcessBuilder builder = new ProcessBuilder(
                "tesseract",
                image.toString(),
                "stdout",
                "-l",
                OCR_LANGUAGE,
                "--psm",
                "6"
        );
        try {
            Process process = builder.start();
            CompletableFuture<String> stdout = CompletableFuture.supplyAsync(() -> readAll(process.getInputStream()));
            CompletableFuture<String> stderr = CompletableFuture.supplyAsync(() -> readAll(process.getErrorStream()));
            boolean finished = process.waitFor(OCR_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "OCR 识别超时，请换较小的文件重试");
            }
            String output = stdout.join();
            String error = stderr.join();
            if (process.exitValue() != 0) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "OCR 识别失败：" + limit(error, 300));
            }
            return output;
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "OCR 程序不可用，请确认已安装 Tesseract：" + ex.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "OCR 识别被中断");
        }
    }

    private String readAll(InputStream inputStream) {
        try (inputStream) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            return "";
        }
    }

    private Path createWorkDir() {
        try {
            return Files.createTempDirectory("life-assistant-ocr-");
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "创建 OCR 临时目录失败");
        }
    }

    private void deleteQuietly(Path path) {
        if (path == null || !Files.exists(path)) {
            return;
        }
        try {
            Files.walk(path)
                    .sorted(Comparator.reverseOrder())
                    .forEach(item -> {
                        try {
                            Files.deleteIfExists(item);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ignored) {
        }
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\r\n", "\n").trim();
    }

    private String suffixFor(String filename, String fallback) {
        if (!StringUtils.hasText(filename)) {
            return fallback;
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return fallback;
        }
        String suffix = filename.substring(dot).toLowerCase(Locale.ROOT);
        if (suffix.length() > 8 || !suffix.matches("\\.[a-z0-9]+")) {
            return fallback;
        }
        return suffix;
    }

    private boolean hasExtension(String filename, String... extensions) {
        if (!StringUtils.hasText(filename)) {
            return false;
        }
        String lower = filename.toLowerCase(Locale.ROOT);
        for (String extension : extensions) {
            if (lower.endsWith(extension)) {
                return true;
            }
        }
        return false;
    }

    private String limit(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}

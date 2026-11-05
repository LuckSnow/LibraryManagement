package com.example.librarymanagement.domain;

import com.example.librarymanagement.data.local.model.Book;

import java.net.URI;
import java.util.Locale;

public final class ReaderEligibility {
    public static final String FORMAT_EPUB = "EPUB";

    private ReaderEligibility() {
    }

    public static DenialReason check(Book book) {
        if (book == null || !book.published) return DenialReason.NOT_PUBLISHED;
        if (!book.hasEbook || !book.readable) return DenialReason.NOT_ENABLED;
        if (!"APPROVED".equals(book.rightsStatus)) return DenialReason.RIGHTS_NOT_APPROVED;
        if (!isSupportedFormat(book.readFormat)) return DenialReason.UNSUPPORTED_FORMAT;
        if (!isSupportedMimeType(book.readMimeType)) return DenialReason.UNSUPPORTED_FORMAT;
        if (!isSafeHttpsUrl(book.readUrl)) return DenialReason.INVALID_URL;
        return null;
    }

    public static boolean isEligible(Book book) {
        return check(book) == null;
    }

    public static boolean isSupportedFormat(String format) {
        if (format == null) return false;
        String normalized = format.trim().toUpperCase(Locale.ROOT);
        return FORMAT_EPUB.equals(normalized);
    }

    public static boolean isSafeHttpsUrl(String value) {
        if (value == null || value.trim().isEmpty()) return false;
        try {
            URI uri = URI.create(value.trim());
            if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getUserInfo() != null
                    || uri.getHost() == null || uri.getHost().trim().isEmpty()) {
                return false;
            }
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            if (host.equals("localhost") || host.endsWith(".localhost")
                    || host.endsWith(".local") || host.endsWith(".internal")
                    || host.equals("gutendex.com") || host.endsWith(".gutendex.com")
                    || host.equals("openlibrary.org") || host.endsWith(".openlibrary.org")
                    || host.equals("covers.openlibrary.org") || isPrivateAddress(host)) {
                return false;
            }
            String path = uri.getPath() == null ? "" : uri.getPath().toLowerCase(Locale.ROOT);
            return !path.contains("/borrow") && !path.contains("/preview")
                    && !path.contains("/loan");
        } catch (IllegalArgumentException invalidUrl) {
            return false;
        }
    }

    public static boolean isSupportedMimeType(String value) {
        return value != null && value.trim().toLowerCase(Locale.ROOT)
                .equals("application/epub+zip");
    }

    private static boolean isPrivateAddress(String host) {
        return host.contains(":") || host.equals("0.0.0.0") || host.equals("127.0.0.1")
                || host.startsWith("10.") || host.startsWith("192.168.")
                || host.matches("172\\.(1[6-9]|2[0-9]|3[01])\\..*")
                || host.startsWith("169.254.");
    }

    public enum DenialReason {
        NOT_PUBLISHED,
        NOT_ENABLED,
        RIGHTS_NOT_APPROVED,
        UNSUPPORTED_FORMAT,
        INVALID_URL
    }
}

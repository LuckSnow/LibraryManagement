package com.example.librarymanagement.data.repository;

import android.util.Log;

import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.domain.ReaderEligibility;
import com.example.librarymanagement.util.AppExecutors;
import com.example.librarymanagement.util.Result;
import com.example.librarymanagement.util.ResultCallback;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.ConnectException;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.net.ssl.SSLException;

public final class ReaderContentRepository {
    public static final String LOG_TAG = "BOOKNEST_READER";
    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 30_000;
    private static final int MAX_CONTENT_BYTES = 3 * 1024 * 1024;
    private static final int MAX_REDIRECTS = 5;

    private final AppExecutors executors;

    public ReaderContentRepository(AppExecutors executors) {
        this.executors = executors;
    }

    public void load(Book book, ResultCallback<ContentDocument, ContentError> callback) {
        executors.networkIo().execute(() -> {
            Result<ContentDocument, ContentError> result;
            try {
                result = Result.success(download(book));
            } catch (ReaderContentException failure) {
                result = Result.failure(failure.error);
            } catch (UnknownHostException dnsFailure) {
                logFailure(ContentError.DNS, dnsFailure);
                result = Result.failure(ContentError.DNS);
            } catch (SSLException sslFailure) {
                logFailure(ContentError.SSL, sslFailure);
                result = Result.failure(ContentError.SSL);
            } catch (ConnectException connectionFailure) {
                logFailure(ContentError.CONNECTION, connectionFailure);
                result = Result.failure(ContentError.CONNECTION);
            } catch (SocketTimeoutException timeout) {
                logFailure(ContentError.READ_TIMEOUT, timeout);
                result = Result.failure(ContentError.READ_TIMEOUT);
            } catch (IOException networkFailure) {
                logFailure(ContentError.NETWORK, networkFailure);
                result = Result.failure(ContentError.NETWORK);
            } catch (RuntimeException invalidResponse) {
                logFailure(ContentError.INVALID_RESPONSE, invalidResponse);
                result = Result.failure(ContentError.INVALID_RESPONSE);
            }
            Result<ContentDocument, ContentError> delivered = result;
            executors.mainThread().execute(() -> callback.onResult(delivered));
        });
    }

    private static ContentDocument download(Book book)
            throws IOException, ReaderContentException {
        if (book == null || !ReaderEligibility.isSafeHttpsUrl(book.readUrl)
                || !ReaderEligibility.isSupportedFormat(book.readFormat)) {
            ReaderContentException failure = new ReaderContentException(ContentError.INVALID_URL);
            logFailure(failure.error, failure);
            throw failure;
        }
        List<SourceCandidate> candidates = sourceCandidates(book);
        ReaderContentException lastContentFailure = null;
        for (int index = 0; index < candidates.size(); index++) {
            SourceCandidate candidate = candidates.get(index);
            try {
                return downloadCandidate(candidate, book.gutendexId);
            } catch (ReaderContentException failure) {
                lastContentFailure = failure;
                logFailure(failure.error, failure);
                if (index + 1 >= candidates.size() || !allowsTextFallback(failure.error)) {
                    throw failure;
                }
                Log.w(LOG_TAG, "fallback format=TXT gutenbergId=" + book.gutendexId);
            }
        }
        throw lastContentFailure == null
                ? new ReaderContentException(ContentError.INVALID_RESPONSE)
                : lastContentFailure;
    }

    private static List<SourceCandidate> sourceCandidates(Book book) {
        List<SourceCandidate> candidates = new ArrayList<>();
        candidates.add(new SourceCandidate(book.readUrl, book.readFormat, book.readMimeType));
        if (book.gutendexId != null && book.gutendexId > 0L
                && !ReaderEligibility.FORMAT_TEXT.equalsIgnoreCase(book.readFormat)) {
            String textUrl = "https://www.gutenberg.org/ebooks/"
                    + book.gutendexId + ".txt.utf-8";
            candidates.add(new SourceCandidate(textUrl, ReaderEligibility.FORMAT_TEXT,
                    "text/plain; charset=utf-8"));
        }
        return candidates;
    }

    private static ContentDocument downloadCandidate(SourceCandidate source, Long gutenbergId)
            throws IOException, ReaderContentException {
        if (!ReaderEligibility.isSafeHttpsUrl(source.url)
                || !ReaderEligibility.isSupportedFormat(source.format)) {
            throw new ReaderContentException(ContentError.INVALID_URL);
        }
        URI current = URI.create(source.url);
        Set<String> visitedUrls = new HashSet<>();
        visitedUrls.add(redirectKey(current));
        int redirectCount = 0;
        Log.i(LOG_TAG, "load format=" + source.format + " mime=" + safeMime(source.mimeType)
                + " host=" + current.getHost());
        while (true) {
            validateResolvedHost(current.getHost());
            HttpURLConnection connection = (HttpURLConnection) new URL(current.toString())
                    .openConnection();
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept-Encoding", "identity");
            connection.setRequestProperty("Accept", acceptedContentType(source.format));
            connection.setRequestProperty("User-Agent",
                    "BookNest/1.0 (Android; com.example.librarymanagement)");
            if (gutenbergId != null && isGutenbergHost(current.getHost())) {
                connection.setRequestProperty("Referer",
                        "https://www.gutenberg.org/ebooks/" + gutenbergId);
            }
            try {
                int status;
                try {
                    status = connection.getResponseCode();
                } catch (SocketTimeoutException timeout) {
                    throw new ReaderContentException(ContentError.CONNECT_TIMEOUT, timeout);
                }
                Log.i(LOG_TAG, "http status=" + status + " host=" + current.getHost()
                        + " redirect=" + redirectCount);
                if (isRedirect(status)) {
                    String location = connection.getHeaderField("Location");
                    if (location == null || location.trim().isEmpty()) {
                        throw new ReaderContentException(ContentError.INVALID_REDIRECT);
                    }
                    if (redirectCount >= MAX_REDIRECTS) {
                        throw new ReaderContentException(ContentError.TOO_MANY_REDIRECTS);
                    }
                    URI redirected = resolveRedirect(current, location);
                    if (!visitedUrls.add(redirectKey(redirected))) {
                        throw new ReaderContentException(ContentError.REDIRECT_LOOP);
                    }
                    redirectCount++;
                    Log.i(LOG_TAG, "redirect host=" + current.getHost()
                            + " -> " + redirected.getHost()
                            + " count=" + redirectCount);
                    current = redirected;
                    continue;
                }
                if (status < 200 || status >= 300) {
                    throw new ReaderContentException(httpError(status));
                }
                int declaredLength = connection.getContentLength();
                if (declaredLength > MAX_CONTENT_BYTES) {
                    throw new ReaderContentException(ContentError.TOO_LARGE);
                }
                String contentType = connection.getContentType();
                Log.i(LOG_TAG, "content format=" + source.format
                        + " mime=" + safeMime(contentType)
                        + " declaredBytes=" + declaredLength);
                validateContentType(contentType, source.format);
                byte[] bytes = readBody(connection, declaredLength);
                String content = decodeUtf8(bytes);
                Log.i(LOG_TAG, "success format=" + source.format + " bytes=" + bytes.length);
                return new ContentDocument(content, source.format, contentType);
            } finally {
                connection.disconnect();
            }
        }
    }

    private static byte[] readBody(HttpURLConnection connection, int declaredLength)
            throws IOException, ReaderContentException {
        try (InputStream input = connection.getInputStream();
             ByteArrayOutputStream output = new ByteArrayOutputStream(
                     Math.max(1024, Math.min(declaredLength, 64 * 1024)))) {
            byte[] buffer = new byte[8192];
            int count;
            int total = 0;
            try {
                while ((count = input.read(buffer)) != -1) {
                    total += count;
                    if (total > MAX_CONTENT_BYTES) {
                        throw new ReaderContentException(ContentError.TOO_LARGE);
                    }
                    output.write(buffer, 0, count);
                }
            } catch (SocketTimeoutException timeout) {
                throw new ReaderContentException(ContentError.READ_TIMEOUT, timeout);
            }
            if (total == 0) {
                throw new ReaderContentException(ContentError.INVALID_RESPONSE);
            }
            return output.toByteArray();
        }
    }

    private static String decodeUtf8(byte[] bytes) throws ReaderContentException {
        StringBuilder content;
        try {
            content = new StringBuilder(StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes)).toString());
        } catch (CharacterCodingException invalidUtf8) {
            throw new ReaderContentException(ContentError.UNSUPPORTED_ENCODING, invalidUtf8);
        }
        if (content.length() == 0) {
            throw new ReaderContentException(ContentError.INVALID_RESPONSE);
        }
        if (content.charAt(0) == '\uFEFF') content.deleteCharAt(0);
        return content.toString();
    }

    private static void validateContentType(String value, String format)
            throws ReaderContentException {
        String normalized = value == null ? "" : value.toLowerCase(Locale.ROOT);
        boolean validType = ReaderEligibility.FORMAT_TEXT.equalsIgnoreCase(format)
                ? normalized.startsWith("text/plain")
                : normalized.startsWith("text/html")
                || normalized.startsWith("application/xhtml+xml");
        if (!validType) throw new ReaderContentException(ContentError.INVALID_CONTENT_TYPE);
        int charsetIndex = normalized.indexOf("charset=");
        if (charsetIndex >= 0) {
            String charset = normalized.substring(charsetIndex + 8)
                    .replace("\"", "").trim();
            int separator = charset.indexOf(';');
            if (separator >= 0) charset = charset.substring(0, separator).trim();
            if (!("utf-8".equals(charset) || "utf8".equals(charset)
                    || "us-ascii".equals(charset) || "ascii".equals(charset))) {
                throw new ReaderContentException(ContentError.UNSUPPORTED_ENCODING);
            }
        }
    }

    private static String acceptedContentType(String format) {
        return ReaderEligibility.FORMAT_TEXT.equalsIgnoreCase(format)
                ? "text/plain;charset=utf-8" : "text/html,application/xhtml+xml";
    }

    private static boolean isRedirect(int status) {
        return status == 301 || status == 302 || status == 303
                || status == 307 || status == 308;
    }

    private static URI resolveRedirect(URI current, String location)
            throws ReaderContentException {
        try {
            URI redirected = current.resolve(new URI(location.trim())).normalize();
            String targetHost = redirected.getHost();
            if (targetHost == null || redirected.getUserInfo() != null
                    || !isTrustedRedirectHost(current.getHost(), targetHost)) {
                throw new ReaderContentException(ContentError.UNSAFE_REDIRECT);
            }
            String scheme = redirected.getScheme();
            if ("http".equalsIgnoreCase(scheme) && isGutenbergHost(targetHost)) {
                if (redirected.getPort() != -1 && redirected.getPort() != 80) {
                    throw new ReaderContentException(ContentError.UNSAFE_REDIRECT);
                }
                redirected = new URI("https", null, targetHost, -1,
                        redirected.getPath(), redirected.getQuery(), redirected.getFragment());
            }
            if (!"https".equalsIgnoreCase(redirected.getScheme())
                    || !ReaderEligibility.isSafeHttpsUrl(redirected.toString())) {
                throw new ReaderContentException(ContentError.UNSAFE_REDIRECT);
            }
            return redirected;
        } catch (URISyntaxException | IllegalArgumentException invalidLocation) {
            throw new ReaderContentException(ContentError.INVALID_REDIRECT, invalidLocation);
        }
    }

    private static boolean isTrustedRedirectHost(String sourceHost, String targetHost) {
        if (sourceHost == null || targetHost == null) return false;
        if (sourceHost.equalsIgnoreCase(targetHost)) return true;
        return isGutenbergHost(sourceHost) && isGutenbergHost(targetHost);
    }

    private static String redirectKey(URI uri) {
        return uri.normalize().toString();
    }

    private static boolean isGutenbergHost(String host) {
        if (host == null) return false;
        String normalized = host.toLowerCase(Locale.ROOT);
        return normalized.equals("gutenberg.org") || normalized.endsWith(".gutenberg.org");
    }

    private static ContentError httpError(int status) {
        if (status == 403) return ContentError.HTTP_FORBIDDEN;
        if (status == 429) return ContentError.HTTP_RATE_LIMIT;
        if (status >= 500 && status <= 599) return ContentError.HTTP_SERVER_ERROR;
        return ContentError.HTTP_ERROR;
    }

    private static boolean allowsTextFallback(ContentError error) {
        return error == ContentError.HTTP_FORBIDDEN || error == ContentError.HTTP_ERROR
                || error == ContentError.HTTP_SERVER_ERROR
                || error == ContentError.INVALID_REDIRECT
                || error == ContentError.UNSAFE_REDIRECT
                || error == ContentError.TOO_MANY_REDIRECTS
                || error == ContentError.REDIRECT_LOOP
                || error == ContentError.TOO_LARGE
                || error == ContentError.INVALID_CONTENT_TYPE
                || error == ContentError.UNSUPPORTED_ENCODING
                || error == ContentError.INVALID_RESPONSE;
    }

    private static void validateResolvedHost(String host)
            throws IOException, ReaderContentException {
        if (host == null || host.trim().isEmpty()) {
            throw new ReaderContentException(ContentError.INVALID_URL);
        }
        for (InetAddress address : InetAddress.getAllByName(host)) {
            if (address.isAnyLocalAddress() || address.isLoopbackAddress()
                    || address.isLinkLocalAddress() || address.isSiteLocalAddress()) {
                throw new ReaderContentException(ContentError.INVALID_URL);
            }
        }
    }

    private static String safeMime(String value) {
        if (value == null || value.trim().isEmpty()) return "unknown";
        return value.replace('\n', ' ').replace('\r', ' ').trim();
    }

    private static void logFailure(ContentError error, Throwable failure) {
        Log.w(LOG_TAG, "failure error=" + error
                + " exception=" + failure.getClass().getSimpleName());
    }

    public enum ContentError {
        INVALID_URL,
        DNS,
        CONNECTION,
        CONNECT_TIMEOUT,
        READ_TIMEOUT,
        SSL,
        NETWORK,
        HTTP_FORBIDDEN,
        HTTP_RATE_LIMIT,
        HTTP_SERVER_ERROR,
        HTTP_ERROR,
        INVALID_REDIRECT,
        UNSAFE_REDIRECT,
        TOO_MANY_REDIRECTS,
        REDIRECT_LOOP,
        TOO_LARGE,
        INVALID_CONTENT_TYPE,
        UNSUPPORTED_ENCODING,
        INVALID_RESPONSE
    }

    public static final class ContentDocument {
        public final String content;
        public final String format;
        public final String mimeType;

        ContentDocument(String content, String format, String mimeType) {
            this.content = content;
            this.format = format;
            this.mimeType = mimeType;
        }
    }

    private static final class SourceCandidate {
        final String url;
        final String format;
        final String mimeType;

        SourceCandidate(String url, String format, String mimeType) {
            this.url = url;
            this.format = format;
            this.mimeType = mimeType;
        }
    }

    private static final class ReaderContentException extends Exception {
        final ContentError error;

        ReaderContentException(ContentError error) {
            this(error, null);
        }

        ReaderContentException(ContentError error, Throwable cause) {
            super(cause);
            this.error = error;
        }
    }
}

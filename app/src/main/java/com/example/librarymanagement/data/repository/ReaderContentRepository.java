package com.example.librarymanagement.data.repository;

import android.content.Context;
import android.net.Uri;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import android.util.Log;

import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.domain.ReaderEligibility;
import com.example.librarymanagement.domain.AppPreferences;
import com.example.librarymanagement.util.AppExecutors;
import com.example.librarymanagement.util.Result;
import com.example.librarymanagement.util.ResultCallback;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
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
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import javax.net.ssl.SSLException;

import io.documentnode.epub4j.domain.Resource;
import io.documentnode.epub4j.domain.TOCReference;
import io.documentnode.epub4j.epub.EpubReader;

public final class ReaderContentRepository {
    public static final String LOG_TAG = "BOOKNEST_READER";
    private static final int CONNECT_TIMEOUT_MS = 15_000;
    private static final int READ_TIMEOUT_MS = 30_000;
    private static final long MAX_EPUB_BYTES = 64L * 1024L * 1024L;
    private static final long MAX_UNCOMPRESSED_BYTES = 128L * 1024L * 1024L;
    private static final long MAX_ENTRY_BYTES = 32L * 1024L * 1024L;
    private static final int MAX_REDIRECTS = 5;

    private final File cacheDirectory;
    private final Context context;
    private final AppExecutors executors;

    public ReaderContentRepository(Context context, AppExecutors executors) {
        this.context = context.getApplicationContext();
        cacheDirectory = new File(this.context.getCacheDir(), "epub");
        this.executors = executors;
    }

    public void load(Book book, ResultCallback<EpubDocument, ContentError> callback) {
        executors.networkIo().execute(() -> {
            Result<EpubDocument, ContentError> result;
            try {
                result = Result.success(loadEpub(book));
            } catch (ReaderContentException failure) {
                logFailure(failure.error, failure);
                result = Result.failure(failure.error);
            } catch (UnknownHostException failure) {
                logFailure(ContentError.DNS, failure);
                result = Result.failure(ContentError.DNS);
            } catch (SSLException failure) {
                logFailure(ContentError.SSL, failure);
                result = Result.failure(ContentError.SSL);
            } catch (ConnectException failure) {
                logFailure(ContentError.CONNECTION, failure);
                result = Result.failure(ContentError.CONNECTION);
            } catch (SocketTimeoutException failure) {
                logFailure(ContentError.READ_TIMEOUT, failure);
                result = Result.failure(ContentError.READ_TIMEOUT);
            } catch (IOException failure) {
                logFailure(ContentError.NETWORK, failure);
                result = Result.failure(ContentError.NETWORK);
            } catch (RuntimeException failure) {
                logFailure(ContentError.INVALID_EPUB, failure);
                result = Result.failure(ContentError.INVALID_EPUB);
            }
            Result<EpubDocument, ContentError> delivered = result;
            executors.mainThread().execute(() -> callback.onResult(delivered));
        });
    }

    private EpubDocument loadEpub(Book book) throws IOException, ReaderContentException {
        if (book == null || !ReaderEligibility.FORMAT_EPUB.equalsIgnoreCase(book.readFormat)
                || !ReaderEligibility.isSupportedMimeType(book.readMimeType)
                || !ReaderEligibility.isSafeHttpsUrl(book.readUrl)
                || (book.gutendexId != null && !hasGutenbergHost(book.readUrl))) {
            throw new ReaderContentException(ContentError.INVALID_URL);
        }
        if (!cacheDirectory.exists() && !cacheDirectory.mkdirs()) {
            throw new ReaderContentException(ContentError.CACHE_ERROR);
        }
        File cached = new File(cacheDirectory, "book-" + book.id + ".epub");
        if (cached.isFile()) {
            try {
                validateEpub(cached);
                return parseEpub(cached);
            } catch (IOException | ReaderContentException invalidCache) {
                if (!cached.delete()) Log.w(LOG_TAG, "cache delete failed bookId=" + book.id);
            }
        }
        if (new AppPreferences(context).wifiOnly() && !isOnWifi()) {
            throw new ReaderContentException(ContentError.WIFI_REQUIRED);
        }
        File partial = new File(cacheDirectory, "book-" + book.id + ".epub.part");
        if (partial.exists() && !partial.delete()) {
            throw new ReaderContentException(ContentError.CACHE_ERROR);
        }
        try {
            download(book.readUrl, book.gutendexId, partial);
            validateEpub(partial);
            if (cached.exists() && !cached.delete()) {
                throw new ReaderContentException(ContentError.CACHE_ERROR);
            }
            if (!partial.renameTo(cached)) {
                throw new ReaderContentException(ContentError.CACHE_ERROR);
            }
            try {
                return parseEpub(cached);
            } catch (IOException | ReaderContentException invalidEpub) {
                if (!cached.delete()) Log.w(LOG_TAG, "invalid cache delete failed bookId=" + book.id);
                throw invalidEpub;
            }
        } finally {
            if (partial.exists() && !partial.delete()) {
                Log.w(LOG_TAG, "partial cache delete failed bookId=" + book.id);
            }
        }
    }

    private boolean isOnWifi() {
        ConnectivityManager manager = context.getSystemService(ConnectivityManager.class);
        if (manager == null) return false;
        Network active = manager.getActiveNetwork();
        NetworkCapabilities capabilities = active == null
                ? null : manager.getNetworkCapabilities(active);
        return capabilities != null && (capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                || capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET));
    }

    private static void download(String sourceUrl, Long gutenbergId, File destination)
            throws IOException, ReaderContentException {
        URI current;
        try {
            current = URI.create(sourceUrl);
        } catch (IllegalArgumentException invalid) {
            throw new ReaderContentException(ContentError.INVALID_URL, invalid);
        }
        Set<String> visited = new HashSet<>();
        visited.add(current.normalize().toString());
        int redirects = 0;
        Log.i(LOG_TAG, "load format=EPUB mime=application/epub+zip host=" + current.getHost());
        while (true) {
            validateResolvedHost(current.getHost());
            HttpURLConnection connection = (HttpURLConnection) new URL(current.toString())
                    .openConnection();
            connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
            connection.setReadTimeout(READ_TIMEOUT_MS);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept-Encoding", "identity");
            connection.setRequestProperty("Accept", "application/epub+zip");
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
                        + " redirect=" + redirects);
                if (isRedirect(status)) {
                    String location = connection.getHeaderField("Location");
                    if (location == null || location.trim().isEmpty()) {
                        throw new ReaderContentException(ContentError.INVALID_REDIRECT);
                    }
                    if (redirects >= MAX_REDIRECTS) {
                        throw new ReaderContentException(ContentError.TOO_MANY_REDIRECTS);
                    }
                    URI redirected = resolveRedirect(current, location);
                    if (!visited.add(redirected.normalize().toString())) {
                        throw new ReaderContentException(ContentError.REDIRECT_LOOP);
                    }
                    redirects++;
                    Log.i(LOG_TAG, "redirect host=" + current.getHost() + " -> "
                            + redirected.getHost() + " count=" + redirects);
                    current = redirected;
                    continue;
                }
                if (status < 200 || status >= 300) {
                    throw new ReaderContentException(httpError(status));
                }
                long declaredLength = connection.getContentLengthLong();
                if (declaredLength > MAX_EPUB_BYTES) {
                    throw new ReaderContentException(ContentError.TOO_LARGE);
                }
                String responseMime = connection.getContentType();
                if (!isEpubMime(responseMime) && !isBinaryMime(responseMime)) {
                    throw new ReaderContentException(ContentError.INVALID_CONTENT_TYPE);
                }
                copyBody(connection, destination);
                Log.i(LOG_TAG, "downloaded format=EPUB bytes=" + destination.length()
                        + " host=" + current.getHost());
                return;
            } finally {
                connection.disconnect();
            }
        }
    }

    private static void copyBody(HttpURLConnection connection, File destination)
            throws IOException, ReaderContentException {
        long total = 0L;
        try (InputStream input = connection.getInputStream();
             FileOutputStream output = new FileOutputStream(destination)) {
            byte[] buffer = new byte[16 * 1024];
            int count;
            try {
                while ((count = input.read(buffer)) != -1) {
                    total += count;
                    if (total > MAX_EPUB_BYTES) {
                        throw new ReaderContentException(ContentError.TOO_LARGE);
                    }
                    output.write(buffer, 0, count);
                }
            } catch (SocketTimeoutException timeout) {
                throw new ReaderContentException(ContentError.READ_TIMEOUT, timeout);
            }
        }
        if (total == 0L) throw new ReaderContentException(ContentError.INVALID_EPUB);
    }

    private static void validateEpub(File file) throws IOException, ReaderContentException {
        if (!file.isFile() || file.length() <= 0L || file.length() > MAX_EPUB_BYTES) {
            throw new ReaderContentException(ContentError.INVALID_EPUB);
        }
        boolean mimetypeFound = false;
        boolean containerFound = false;
        long total = 0L;
        int entryIndex = 0;
        try (ZipInputStream zip = new ZipInputStream(new FileInputStream(file))) {
            ZipEntry entry;
            byte[] buffer = new byte[8192];
            while ((entry = zip.getNextEntry()) != null) {
                String name = entry.getName();
                if (name == null || name.startsWith("/") || name.contains("../")
                        || name.contains("..\\")) {
                    throw new ReaderContentException(ContentError.INVALID_EPUB);
                }
                long entryBytes = 0L;
                ByteArrayOutputStream mimetype = "mimetype".equals(name)
                        ? new ByteArrayOutputStream(32) : null;
                int count;
                while ((count = zip.read(buffer)) != -1) {
                    entryBytes += count;
                    total += count;
                    if (entryBytes > MAX_ENTRY_BYTES || total > MAX_UNCOMPRESSED_BYTES) {
                        throw new ReaderContentException(ContentError.TOO_LARGE);
                    }
                    if (mimetype != null) mimetype.write(buffer, 0, count);
                }
                if ("mimetype".equals(name)) {
                    mimetypeFound = entryIndex == 0 && mimetype != null
                            && "application/epub+zip".equals(new String(
                            mimetype.toByteArray(), StandardCharsets.US_ASCII).trim());
                } else if ("META-INF/container.xml".equals(name)) {
                    containerFound = true;
                }
                zip.closeEntry();
                entryIndex++;
            }
        }
        if (!mimetypeFound || !containerFound) {
            throw new ReaderContentException(ContentError.INVALID_EPUB);
        }
    }

    private static EpubDocument parseEpub(File file)
            throws IOException, ReaderContentException {
        try (InputStream input = new FileInputStream(file)) {
            io.documentnode.epub4j.domain.Book parsed = new EpubReader().readEpub(input);
            if (parsed == null || parsed.getSpine() == null || parsed.getSpine().size() == 0) {
                throw new ReaderContentException(ContentError.INVALID_EPUB);
            }
            return new EpubDocument(parsed);
        } catch (ReaderContentException failure) {
            throw failure;
        } catch (RuntimeException parseFailure) {
            throw new ReaderContentException(ContentError.INVALID_EPUB, parseFailure);
        }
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
                    || !isTrustedRedirectHost(current.getHost(), targetHost)
                    || !"https".equalsIgnoreCase(redirected.getScheme())
                    || !ReaderEligibility.isSafeHttpsUrl(redirected.toString())) {
                throw new ReaderContentException(ContentError.UNSAFE_REDIRECT);
            }
            return redirected;
        } catch (URISyntaxException | IllegalArgumentException invalid) {
            throw new ReaderContentException(ContentError.INVALID_REDIRECT, invalid);
        }
    }

    private static boolean isTrustedRedirectHost(String source, String target) {
        if (source == null || target == null) return false;
        return source.equalsIgnoreCase(target)
                || (isGutenbergHost(source) && isGutenbergHost(target));
    }

    private static boolean isGutenbergHost(String host) {
        if (host == null) return false;
        String value = host.toLowerCase(Locale.ROOT);
        return value.equals("gutenberg.org") || value.endsWith(".gutenberg.org");
    }

    private static boolean hasGutenbergHost(String value) {
        try {
            return isGutenbergHost(URI.create(value).getHost());
        } catch (IllegalArgumentException invalid) {
            return false;
        }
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

    private static boolean isEpubMime(String value) {
        return value != null && value.trim().toLowerCase(Locale.ROOT)
                .startsWith("application/epub+zip");
    }

    private static boolean isBinaryMime(String value) {
        if (value == null) return true;
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return normalized.isEmpty() || normalized.startsWith("application/octet-stream");
    }

    private static ContentError httpError(int status) {
        if (status == 403) return ContentError.HTTP_FORBIDDEN;
        if (status == 429) return ContentError.HTTP_RATE_LIMIT;
        if (status >= 500 && status <= 599) return ContentError.HTTP_SERVER_ERROR;
        return ContentError.HTTP_ERROR;
    }

    private static void logFailure(ContentError error, Throwable failure) {
        Log.w(LOG_TAG, "failure error=" + error
                + " exception=" + failure.getClass().getSimpleName());
    }

    public enum ContentError {
        INVALID_URL, DNS, CONNECTION, CONNECT_TIMEOUT, READ_TIMEOUT, SSL, NETWORK,
        HTTP_FORBIDDEN, HTTP_RATE_LIMIT, HTTP_SERVER_ERROR, HTTP_ERROR,
        INVALID_REDIRECT, UNSAFE_REDIRECT, TOO_MANY_REDIRECTS, REDIRECT_LOOP,
        TOO_LARGE, INVALID_CONTENT_TYPE, INVALID_EPUB, CACHE_ERROR, WIFI_REQUIRED
    }

    public static final class EpubDocument {
        private final io.documentnode.epub4j.domain.Book book;

        EpubDocument(io.documentnode.epub4j.domain.Book book) {
            this.book = book;
        }

        public int chapterCount() {
            return book.getSpine().size();
        }

        public Chapter chapter(int index) throws IOException {
            int safeIndex = Math.max(0, Math.min(chapterCount() - 1, index));
            Resource resource = book.getSpine().getResource(safeIndex);
            if (resource == null) throw new IOException("Missing EPUB spine resource");
            String encoding = resource.getInputEncoding();
            Charset charset;
            try {
                charset = encoding == null ? StandardCharsets.UTF_8 : Charset.forName(encoding);
            } catch (RuntimeException unsupported) {
                charset = StandardCharsets.UTF_8;
            }
            return new Chapter(resource.getHref(), new String(resource.getData(), charset));
        }

        public ResourcePayload resource(String requestPath) {
            if (requestPath == null) return null;
            String path = Uri.decode(requestPath);
            while (path.startsWith("/")) path = path.substring(1);
            Resource resource = book.getResources().getByHref(path);
            if (resource == null) return null;
            try {
                String mime = resource.getMediaType() == null
                        ? "application/octet-stream" : resource.getMediaType().getName();
                return new ResourcePayload(mime, resource.getInputEncoding(), resource.getData());
            } catch (IOException failure) {
                Log.w(LOG_TAG, "resource read failed href=" + path);
                return null;
            }
        }

        public List<TocItem> toc() {
            List<TocItem> output = new ArrayList<>();
            if (book.getTableOfContents() == null) return output;
            appendToc(book.getTableOfContents().getTocReferences(), 0, output);
            return output;
        }

        private void appendToc(List<TOCReference> references, int depth,
                               List<TocItem> output) {
            if (references == null) return;
            if (depth > 16) return;
            for (TOCReference reference : references) {
                if (reference == null) continue;
                Resource resource = reference.getResource();
                int chapter = resource == null ? -1
                        : book.getSpine().getResourceIndex(resource.getHref());
                if (chapter >= 0) {
                    String title = reference.getTitle();
                    output.add(new TocItem(title == null ? "" : title.trim(), chapter,
                            depth, reference.getFragmentId()));
                }
                appendToc(reference.getChildren(), depth + 1, output);
            }
        }
    }

    public static final class Chapter {
        public final String href;
        public final String xhtml;

        Chapter(String href, String xhtml) {
            this.href = href;
            this.xhtml = xhtml;
        }
    }

    public static final class ResourcePayload {
        public final String mimeType;
        public final String encoding;
        public final byte[] data;

        ResourcePayload(String mimeType, String encoding, byte[] data) {
            this.mimeType = mimeType;
            this.encoding = encoding;
            this.data = data;
        }
    }

    public static final class TocItem {
        public final String title;
        public final int chapterIndex;
        public final int depth;
        public final String fragmentId;

        TocItem(String title, int chapterIndex, int depth, String fragmentId) {
            this.title = title;
            this.chapterIndex = chapterIndex;
            this.depth = depth;
            this.fragmentId = fragmentId;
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

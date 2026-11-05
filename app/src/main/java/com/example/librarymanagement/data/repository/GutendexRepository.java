package com.example.librarymanagement.data.repository;

import android.database.sqlite.SQLiteConstraintException;
import android.util.Log;

import com.example.librarymanagement.data.local.dao.BookDao;
import com.example.librarymanagement.data.local.model.Book;
import com.example.librarymanagement.data.remote.GutendexApi;
import com.example.librarymanagement.data.remote.dto.GutendexBookDto;
import com.example.librarymanagement.data.remote.dto.GutendexSearchResponse;
import com.example.librarymanagement.domain.AuthorizationGuard;
import com.example.librarymanagement.domain.ReaderEligibility;
import com.example.librarymanagement.util.AppExecutors;
import com.example.librarymanagement.util.Result;
import com.example.librarymanagement.util.ResultCallback;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.HashSet;
import java.util.Set;

import com.google.gson.JsonParseException;
import com.google.gson.stream.MalformedJsonException;

import javax.net.ssl.SSLException;

import okhttp3.ResponseBody;
import retrofit2.Response;

import static com.example.librarymanagement.data.remote.GutendexHttpInterceptor.LOG_TAG;

public final class GutendexRepository {
    public static final String BASE_URL = "https://gutendex.com/";
    private static final int MAX_QUERY_LENGTH = 200;
    private static final int MAX_DESCRIPTION_LENGTH = 5000;
    private static final String EPUB_MIME_TYPE = "application/epub+zip";

    private final GutendexApi api;
    private final BookDao books;
    private final AuthorizationGuard authorizationGuard;
    private final AppExecutors executors;
    private final GutendexRecommendationCache recommendationCache;

    public GutendexRepository(GutendexApi api, BookDao books,
                              AuthorizationGuard authorizationGuard,
                              AppExecutors executors,
                              GutendexRecommendationCache recommendationCache) {
        this.api = api;
        this.books = books;
        this.authorizationGuard = authorizationGuard;
        this.executors = executors;
        this.recommendationCache = recommendationCache;
    }

    public void loadRecommendations(
            ResultCallback<RecommendationSet, GutendexError> callback) {
        requireAdmin(() -> executors.diskIo().execute(() -> {
            List<GutendexBookDto> cached;
            try {
                cached = recommendationCache.load();
            } catch (IOException cacheFailure) {
                Log.w(LOG_TAG, "recommendation cache read failed exception="
                        + cacheFailure.getClass().getSimpleName());
                cached = Collections.emptyList();
            }
            deliver(Result.success(new RecommendationSet(
                    cached, importedIdsFor(cached))), callback);
        }), callback);
    }

    public void refreshRecommendations(
            ResultCallback<RecommendationSet, GutendexError> callback) {
        search("", 1, result -> {
            if (!result.isSuccess()) {
                callback.onResult(Result.failure(result.error));
                return;
            }
            List<GutendexBookDto> recommendations =
                    GutendexRecommendationCache.sanitize(result.value.books);
            executors.diskIo().execute(() -> {
                try {
                    recommendationCache.save(recommendations);
                } catch (IOException cacheFailure) {
                    Log.w(LOG_TAG, "recommendation cache write failed exception="
                            + cacheFailure.getClass().getSimpleName());
                }
                Set<Long> imported = new HashSet<>();
                for (GutendexBookDto book : recommendations) {
                    if (result.value.importedIds.contains(book.id)) imported.add(book.id);
                }
                deliver(Result.success(new RecommendationSet(
                        recommendations, imported)), callback);
            });
        });
    }

    public void search(String query, int page,
                       ResultCallback<SearchPage, GutendexError> callback) {
        String normalizedQuery = normalize(query);
        requireAdmin(() -> {
            if (normalizedQuery.length() > MAX_QUERY_LENGTH) {
                callback.onResult(Result.failure(GutendexError.INVALID_QUERY));
                return;
            }
            int requestedPage = Math.max(1, page);
            executors.networkIo().execute(() -> {
                Result<SearchPage, GutendexError> result;
                try {
                    boolean idQuery = normalizedQuery.matches("[0-9]+");
                    Response<GutendexSearchResponse> response = api.searchBooks(
                            idQuery || normalizedQuery.isEmpty() ? null : normalizedQuery,
                            idQuery ? normalizedQuery : null,
                            EPUB_MIME_TYPE,
                            requestedPage).execute();
                    if (!response.isSuccessful()) {
                        GutendexError httpError = classifyHttpError(response.code());
                        closeErrorBody(response.errorBody());
                        result = Result.failure(httpError);
                    } else if (response.body() == null || response.body().results == null) {
                        result = Result.failure(GutendexError.INVALID_RESPONSE);
                    } else {
                        GutendexSearchResponse body = response.body();
                        Set<Long> importedIds = new HashSet<>();
                        for (GutendexBookDto book : body.results) {
                            if (book != null && book.id > 0L) {
                                Book existing = books.findByGutendexId(book.id);
                                migrateLegacySourceIfEligible(existing, book);
                                if (existing != null) importedIds.add(book.id);
                            }
                        }
                        result = Result.success(new SearchPage(
                                body.results, requestedPage, body.count,
                                body.previous != null, body.next != null,
                                body.next, nextPageNumber(body.next), importedIds));
                    }
                } catch (MalformedJsonException malformedJson) {
                    logFailure("search", malformedJson, GutendexError.PARSE_ERROR);
                    result = Result.failure(GutendexError.PARSE_ERROR);
                } catch (JsonParseException malformedJson) {
                    logFailure("search", malformedJson, GutendexError.PARSE_ERROR);
                    result = Result.failure(GutendexError.PARSE_ERROR);
                } catch (IOException networkFailure) {
                    GutendexError error = classifyNetworkFailure(networkFailure);
                    logFailure("search", networkFailure, error);
                    result = Result.failure(error);
                } catch (RuntimeException malformedResponse) {
                    logFailure("search", malformedResponse, GutendexError.INVALID_RESPONSE);
                    result = Result.failure(GutendexError.INVALID_RESPONSE);
                }
                deliver(result, callback);
            });
        }, callback);
    }

    public void getPreview(GutendexBookDto source,
                           ResultCallback<PreviewData, GutendexError> callback) {
        requireAdmin(() -> {
            if (source == null || source.id <= 0L) {
                callback.onResult(Result.failure(GutendexError.INVALID_BOOK));
                return;
            }
            executors.networkIo().execute(() -> {
                Result<PreviewData, GutendexError> result;
                try {
                    Response<GutendexBookDto> response = api.getBook(source.id).execute();
                    if (!response.isSuccessful()) {
                        GutendexError httpError = classifyHttpError(response.code());
                        closeErrorBody(response.errorBody());
                        result = Result.failure(httpError);
                    } else if (response.body() == null) {
                        result = Result.failure(GutendexError.INVALID_RESPONSE);
                    } else {
                        GutendexBookDto book = response.body();
                        Book existing = books.findByGutendexId(book.id);
                        migrateLegacySourceIfEligible(existing, book);
                        result = Result.success(new PreviewData(
                                book, existing != null));
                    }
                } catch (MalformedJsonException malformedJson) {
                    logFailure("preview", malformedJson, GutendexError.PARSE_ERROR);
                    result = Result.failure(GutendexError.PARSE_ERROR);
                } catch (JsonParseException malformedJson) {
                    logFailure("preview", malformedJson, GutendexError.PARSE_ERROR);
                    result = Result.failure(GutendexError.PARSE_ERROR);
                } catch (IOException networkFailure) {
                    GutendexError error = classifyNetworkFailure(networkFailure);
                    logFailure("preview", networkFailure, error);
                    result = Result.failure(error);
                } catch (RuntimeException malformedResponse) {
                    logFailure("preview", malformedResponse, GutendexError.INVALID_RESPONSE);
                    result = Result.failure(GutendexError.INVALID_RESPONSE);
                }
                deliver(result, callback);
            });
        }, callback);
    }

    public void importDraft(PreviewData preview, boolean rightsConfirmed,
                            ResultCallback<Book, GutendexError> callback) {
        requireAdmin(() -> {
            if (preview == null || !preview.importable || !rightsConfirmed
                    || preview.book.id <= 0L || normalize(preview.book.title).isEmpty()) {
                callback.onResult(Result.failure(GutendexError.INVALID_BOOK));
                return;
            }
            executors.diskIo().execute(() -> {
                Result<Book, GutendexError> result;
                try {
                    if (books.findByGutendexId(preview.book.id) != null) {
                        result = Result.failure(GutendexError.DUPLICATE_BOOK);
                    } else {
                        long now = System.currentTimeMillis();
                        Book draft = new Book(
                                0L,
                                preview.book.id,
                                null,
                                null,
                                true,
                                false,
                                normalize(preview.book.title),
                                joinAuthors(preview.book.authors),
                                firstSummary(preview.book.summaries),
                                coverUrl(preview.book),
                                firstValue(preview.book.languages),
                                Math.max(0, preview.book.downloadCount),
                                preview.ebookSource.format,
                                preview.ebookSource.url,
                                preview.ebookSource.mimeType,
                                "APPROVED",
                                true,
                                false,
                                now,
                                now);
                        long bookId = books.insertGutendexDraft(draft);
                        result = Result.success(books.findById(bookId));
                    }
                } catch (SQLiteConstraintException duplicate) {
                    result = Result.failure(GutendexError.DUPLICATE_BOOK);
                } catch (RuntimeException databaseFailure) {
                    result = Result.failure(GutendexError.DATABASE_ERROR);
                }
                deliver(result, callback);
            });
        }, callback);
    }

    public static EbookSource selectReadableSource(GutendexBookDto book) {
        if (book == null || book.formats == null) return null;
        for (Map.Entry<String, String> entry : book.formats.entrySet()) {
            if (normalizedMime(entry.getKey()).equals("application/epub+zip")
                    && isTrustedGutenbergUrl(entry.getValue())) {
                return new EbookSource(ReaderEligibility.FORMAT_EPUB,
                        entry.getKey(), entry.getValue());
            }
        }
        return null;
    }

    public static boolean hasEpub(GutendexBookDto book) {
        if (book == null || book.formats == null) return false;
        for (Map.Entry<String, String> entry : book.formats.entrySet()) {
            if (normalizedMime(entry.getKey()).equals("application/epub+zip")
                    && entry.getValue() != null && !entry.getValue().trim().isEmpty()) return true;
        }
        return false;
    }

    public static String coverUrl(GutendexBookDto book) {
        if (book == null || book.formats == null) return null;
        for (Map.Entry<String, String> entry : book.formats.entrySet()) {
            if (normalizedMime(entry.getKey()).startsWith("image/")
                    && isUsableUrl(entry.getValue())) return entry.getValue();
        }
        return null;
    }

    public static String joinAuthors(List<GutendexBookDto.Person> authors) {
        if (authors == null) return "Unknown";
        StringBuilder output = new StringBuilder();
        for (GutendexBookDto.Person author : authors) {
            String name = author == null ? "" : normalize(author.name);
            if (name.isEmpty()) continue;
            if (output.length() > 0) output.append(", ");
            output.append(name);
        }
        return output.length() == 0 ? "Unknown" : output.toString();
    }

    public static String joinValues(List<String> values, String separator) {
        if (values == null) return "";
        StringBuilder output = new StringBuilder();
        for (String value : values) {
            String normalized = normalize(value);
            if (normalized.isEmpty()) continue;
            if (output.length() > 0) output.append(separator);
            output.append(normalized);
        }
        return output.toString();
    }

    private static boolean isUsableUrl(String value) {
        return ReaderEligibility.isSafeHttpsUrl(value);
    }

    private static boolean isTrustedGutenbergUrl(String value) {
        if (!ReaderEligibility.isSafeHttpsUrl(value)) return false;
        try {
            String host = URI.create(value.trim()).getHost();
            if (host == null) return false;
            String normalized = host.toLowerCase(Locale.ROOT);
            return normalized.equals("gutenberg.org")
                    || normalized.endsWith(".gutenberg.org");
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static String normalizedMime(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private Set<Long> importedIdsFor(List<GutendexBookDto> source) {
        Set<Long> imported = new HashSet<>();
        for (GutendexBookDto book : source) {
            if (book != null && book.id > 0L && books.findByGutendexId(book.id) != null) {
                imported.add(book.id);
            }
        }
        return imported;
    }

    private static int nextPageNumber(String nextUrl) {
        if (nextUrl == null || nextUrl.trim().isEmpty()) return -1;
        try {
            String query = URI.create(nextUrl.trim()).getRawQuery();
            if (query == null) return -1;
            for (String parameter : query.split("&")) {
                String[] parts = parameter.split("=", 2);
                if (parts.length == 2 && "page".equals(parts[0])) {
                    int page = Integer.parseInt(parts[1]);
                    return page > 0 ? page : -1;
                }
            }
        } catch (IllegalArgumentException ignored) {
            return -1;
        }
        return -1;
    }

    private void migrateLegacySourceIfEligible(Book existing, GutendexBookDto source) {
        if (existing == null || existing.gutendexId == null
                || existing.gutendexId != source.id
                || ReaderEligibility.FORMAT_EPUB.equalsIgnoreCase(existing.readFormat)
                || !Boolean.FALSE.equals(source.copyright)) {
            return;
        }
        EbookSource epub = selectReadableSource(source);
        if (epub == null) return;
        books.updateLegacyGutendexEpubSource(existing.id, source.id,
                epub.url, epub.mimeType, System.currentTimeMillis());
    }

    private <T> void requireAdmin(Runnable authorized,
                                  ResultCallback<T, GutendexError> callback) {
        authorizationGuard.requireRole(AuthRepository.ROLE_ADMIN, result -> {
            if (!result.isSuccess()) {
                callback.onResult(Result.failure(GutendexError.UNAUTHORIZED));
            } else {
                authorized.run();
            }
        });
    }

    private <T> void deliver(Result<T, GutendexError> result,
                             ResultCallback<T, GutendexError> callback) {
        executors.mainThread().execute(() -> callback.onResult(result));
    }

    private static String firstSummary(List<String> summaries) {
        String value = firstValue(summaries);
        if (value == null) return null;
        return value.length() <= MAX_DESCRIPTION_LENGTH
                ? value : value.substring(0, MAX_DESCRIPTION_LENGTH);
    }

    private static String firstValue(List<String> values) {
        if (values == null) return null;
        for (String value : values) {
            String normalized = normalize(value);
            if (!normalized.isEmpty()) return normalized;
        }
        return null;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().replaceAll("\\s+", " ");
    }

    private static void closeErrorBody(ResponseBody errorBody) {
        if (errorBody != null) errorBody.close();
    }

    private static GutendexError classifyHttpError(int status) {
        if (status == 429) return GutendexError.HTTP_RATE_LIMIT;
        if (status >= 500 && status <= 599) return GutendexError.HTTP_SERVER_ERROR;
        return GutendexError.HTTP_ERROR;
    }

    private static GutendexError classifyNetworkFailure(IOException failure) {
        if (hasCause(failure, UnknownHostException.class)) return GutendexError.DNS_ERROR;
        if (hasCause(failure, SSLException.class)) return GutendexError.SSL_ERROR;
        boolean connectFailure = hasCause(failure, ConnectException.class);
        boolean socketTimeout = hasCause(failure, SocketTimeoutException.class);
        if (connectFailure && socketTimeout) return GutendexError.CONNECT_TIMEOUT;
        if (connectFailure) return GutendexError.CONNECTION_ERROR;
        if (socketTimeout) return GutendexError.READ_TIMEOUT;
        if (hasCause(failure, InterruptedIOException.class)) {
            return GutendexError.CALL_TIMEOUT;
        }
        return GutendexError.NETWORK_ERROR;
    }

    private static boolean hasCause(Throwable failure,
                                    Class<? extends Throwable> causeType) {
        Throwable current = failure;
        while (current != null) {
            if (causeType.isInstance(current)) return true;
            if (current == current.getCause()) break;
            current = current.getCause();
        }
        return false;
    }

    private static void logFailure(String operation, Throwable failure,
                                   GutendexError error) {
        Log.w(LOG_TAG, operation + " classified=" + error
                + " exception=" + failure.getClass().getSimpleName());
    }

    public enum GutendexError {
        UNAUTHORIZED,
        INVALID_QUERY,
        NETWORK_ERROR,
        CONNECTION_ERROR,
        DNS_ERROR,
        CONNECT_TIMEOUT,
        READ_TIMEOUT,
        CALL_TIMEOUT,
        SSL_ERROR,
        HTTP_ERROR,
        HTTP_RATE_LIMIT,
        HTTP_SERVER_ERROR,
        PARSE_ERROR,
        INVALID_RESPONSE,
        INVALID_BOOK,
        DUPLICATE_BOOK,
        DATABASE_ERROR
    }

    public static final class SearchPage {
        public final List<GutendexBookDto> books;
        public final int page;
        public final int totalCount;
        public final boolean hasPrevious;
        public final boolean hasNext;
        public final String nextPageUrl;
        public final int nextPageNumber;
        public final Set<Long> importedIds;

        SearchPage(List<GutendexBookDto> books, int page, int totalCount,
                   boolean hasPrevious, boolean hasNext, String nextPageUrl,
                   int nextPageNumber, Set<Long> importedIds) {
            this.books = Collections.unmodifiableList(new ArrayList<>(books));
            this.page = page;
            this.totalCount = totalCount;
            this.hasPrevious = hasPrevious;
            this.hasNext = hasNext;
            this.nextPageUrl = nextPageUrl;
            this.nextPageNumber = nextPageNumber;
            this.importedIds = Collections.unmodifiableSet(new HashSet<>(importedIds));
        }
    }

    public static final class RecommendationSet {
        public final List<GutendexBookDto> books;
        public final Set<Long> importedIds;

        RecommendationSet(List<GutendexBookDto> books, Set<Long> importedIds) {
            this.books = Collections.unmodifiableList(new ArrayList<>(books));
            this.importedIds = Collections.unmodifiableSet(new HashSet<>(importedIds));
        }
    }

    public static final class EbookSource {
        public final String format;
        public final String mimeType;
        public final String url;

        EbookSource(String format, String mimeType, String url) {
            this.format = format;
            this.mimeType = mimeType;
            this.url = url;
        }
    }

    public static final class PreviewData {
        public final GutendexBookDto book;
        public final EbookSource ebookSource;
        public final boolean publicDomainInUsa;
        public final boolean alreadyImported;
        public final PreviewBlockReason blockReason;
        public final boolean importable;

        PreviewData(GutendexBookDto book, boolean alreadyImported) {
            this.book = book;
            ebookSource = selectReadableSource(book);
            publicDomainInUsa = Boolean.FALSE.equals(book.copyright);
            this.alreadyImported = alreadyImported;
            if (alreadyImported) {
                blockReason = PreviewBlockReason.ALREADY_IMPORTED;
            } else if (ebookSource == null && hasEpub(book)) {
                blockReason = PreviewBlockReason.UNSUPPORTED_FORMAT;
            } else if (ebookSource == null) {
                blockReason = PreviewBlockReason.MISSING_EBOOK;
            } else if (!publicDomainInUsa) {
                blockReason = PreviewBlockReason.RIGHTS_UNAVAILABLE;
            } else {
                blockReason = null;
            }
            importable = blockReason == null;
        }
    }

    public enum PreviewBlockReason {
        ALREADY_IMPORTED,
        MISSING_EBOOK,
        UNSUPPORTED_FORMAT,
        RIGHTS_UNAVAILABLE
    }
}

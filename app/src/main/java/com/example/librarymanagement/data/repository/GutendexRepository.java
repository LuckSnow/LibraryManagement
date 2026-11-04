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
import java.net.SocketTimeoutException;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;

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

    private final GutendexApi api;
    private final BookDao books;
    private final AuthorizationGuard authorizationGuard;
    private final AppExecutors executors;

    public GutendexRepository(GutendexApi api, BookDao books,
                              AuthorizationGuard authorizationGuard,
                              AppExecutors executors) {
        this.api = api;
        this.books = books;
        this.authorizationGuard = authorizationGuard;
        this.executors = executors;
    }

    public void search(String query, int page,
                       ResultCallback<SearchPage, GutendexError> callback) {
        String normalizedQuery = normalize(query);
        requireAdmin(() -> {
            if (normalizedQuery.isEmpty() || normalizedQuery.length() > MAX_QUERY_LENGTH) {
                callback.onResult(Result.failure(GutendexError.INVALID_QUERY));
                return;
            }
            int requestedPage = Math.max(1, page);
            executors.networkIo().execute(() -> {
                Result<SearchPage, GutendexError> result;
                try {
                    boolean idQuery = normalizedQuery.matches("[0-9]+");
                    Response<GutendexSearchResponse> response = api.searchBooks(
                            idQuery ? null : normalizedQuery,
                            idQuery ? normalizedQuery : null,
                            requestedPage).execute();
                    if (!response.isSuccessful()) {
                        GutendexError httpError = classifyHttpError(response.code());
                        closeErrorBody(response.errorBody());
                        result = Result.failure(httpError);
                    } else if (response.body() == null || response.body().results == null) {
                        result = Result.failure(GutendexError.INVALID_RESPONSE);
                    } else {
                        GutendexSearchResponse body = response.body();
                        result = Result.success(new SearchPage(
                                body.results, requestedPage, body.count,
                                body.previous != null, body.next != null));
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
                        result = Result.success(new PreviewData(
                                book, books.findByGutendexId(book.id) != null));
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
        EbookSource text = firstMatching(book.formats, "text/plain",
                ReaderEligibility.FORMAT_TEXT);
        if (text != null) return text;
        return firstMatching(book.formats, "text/html", ReaderEligibility.FORMAT_HTML);
    }

    public static boolean hasEpub(GutendexBookDto book) {
        if (book == null || book.formats == null) return false;
        for (Map.Entry<String, String> entry : book.formats.entrySet()) {
            if (normalizedMime(entry.getKey()).startsWith("application/epub+zip")
                    && isUsableUrl(entry.getValue(), false)) return true;
        }
        return false;
    }

    public static String coverUrl(GutendexBookDto book) {
        if (book == null || book.formats == null) return null;
        for (Map.Entry<String, String> entry : book.formats.entrySet()) {
            if (normalizedMime(entry.getKey()).startsWith("image/")
                    && isUsableUrl(entry.getValue(), false)) return entry.getValue();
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

    private static EbookSource firstMatching(Map<String, String> formats,
                                              String mimePrefix, String format) {
        List<Map.Entry<String, String>> candidates = new ArrayList<>(formats.entrySet());
        candidates.sort((left, right) -> scoreMime(right.getKey()) - scoreMime(left.getKey()));
        for (Map.Entry<String, String> entry : candidates) {
            String mime = normalizedMime(entry.getKey());
            if (mime.startsWith(mimePrefix) && hasSupportedCharset(mime)
                    && isUsableUrl(entry.getValue(), true)) {
                return new EbookSource(format, entry.getKey(), entry.getValue());
            }
        }
        return null;
    }

    private static int scoreMime(String value) {
        String mime = normalizedMime(value);
        if (mime.contains("charset=utf-8") || mime.contains("charset=utf8")) return 2;
        if (!mime.contains("charset=")) return 1;
        return 0;
    }

    private static boolean hasSupportedCharset(String mime) {
        int marker = mime.indexOf("charset=");
        if (marker < 0) return true;
        String charset = mime.substring(marker + 8).replace("\"", "").trim();
        int separator = charset.indexOf(';');
        if (separator >= 0) charset = charset.substring(0, separator).trim();
        return "utf-8".equals(charset) || "utf8".equals(charset)
                || "us-ascii".equals(charset) || "ascii".equals(charset);
    }

    private static boolean isUsableUrl(String value, boolean rejectZip) {
        if (!ReaderEligibility.isSafeHttpsUrl(value)) return false;
        String normalized = value.toLowerCase(Locale.ROOT);
        return !rejectZip || !(normalized.endsWith(".zip") || normalized.contains(".zip?"));
    }

    private static String normalizedMime(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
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

        SearchPage(List<GutendexBookDto> books, int page, int totalCount,
                   boolean hasPrevious, boolean hasNext) {
            this.books = Collections.unmodifiableList(new ArrayList<>(books));
            this.page = page;
            this.totalCount = totalCount;
            this.hasPrevious = hasPrevious;
            this.hasNext = hasNext;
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
            } else if (ebookSource == null && hasRecognizedEbook(book)) {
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

    private static boolean hasRecognizedEbook(GutendexBookDto book) {
        if (book == null || book.formats == null) return false;
        for (Map.Entry<String, String> entry : book.formats.entrySet()) {
            String mime = normalizedMime(entry.getKey());
            if ((mime.startsWith("text/html") || mime.startsWith("text/plain")
                    || mime.startsWith("application/epub+zip")
                    || mime.startsWith("application/pdf"))
                    && entry.getValue() != null && !entry.getValue().trim().isEmpty()) {
                return true;
            }
        }
        return false;
    }

    public enum PreviewBlockReason {
        ALREADY_IMPORTED,
        MISSING_EBOOK,
        UNSUPPORTED_FORMAT,
        RIGHTS_UNAVAILABLE
    }
}

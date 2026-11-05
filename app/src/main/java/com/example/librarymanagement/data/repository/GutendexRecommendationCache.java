package com.example.librarymanagement.data.repository;

import android.content.Context;

import com.example.librarymanagement.data.remote.dto.GutendexBookDto;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Stores only lightweight Gutendex recommendation metadata in app-private cache. */
public final class GutendexRecommendationCache {
    private static final String FILE_NAME = "gutendex_recommendations_v1.json";
    private static final int MAX_BOOKS = 20;
    private static final Type BOOK_LIST_TYPE = new TypeToken<List<GutendexBookDto>>() { }.getType();

    private final File cacheFile;
    private final Gson gson = new Gson();

    public GutendexRecommendationCache(Context context) {
        cacheFile = new File(context.getApplicationContext().getCacheDir(), FILE_NAME);
    }

    List<GutendexBookDto> load() throws IOException {
        if (!cacheFile.isFile()) return new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(cacheFile), StandardCharsets.UTF_8))) {
            List<GutendexBookDto> decoded = gson.fromJson(reader, BOOK_LIST_TYPE);
            return sanitize(decoded);
        } catch (RuntimeException malformedCache) {
            throw new IOException("Invalid Gutendex recommendation cache", malformedCache);
        }
    }

    void save(List<GutendexBookDto> books) throws IOException {
        List<GutendexBookDto> safeBooks = sanitize(books);
        try (BufferedWriter writer = new BufferedWriter(new OutputStreamWriter(
                new FileOutputStream(cacheFile, false), StandardCharsets.UTF_8))) {
            gson.toJson(safeBooks, BOOK_LIST_TYPE, writer);
        }
    }

    static List<GutendexBookDto> sanitize(List<GutendexBookDto> source) {
        List<GutendexBookDto> output = new ArrayList<>();
        Set<Long> ids = new HashSet<>();
        if (source == null) return output;
        for (GutendexBookDto book : source) {
            if (output.size() >= MAX_BOOKS) break;
            if (book == null || book.id <= 0L || !ids.add(book.id)) continue;
            GutendexRepository.EbookSource epub = GutendexRepository.selectReadableSource(book);
            if (epub == null) {
                ids.remove(book.id);
                continue;
            }
            output.add(lightweightCopy(book, epub));
        }
        return output;
    }

    private static GutendexBookDto lightweightCopy(
            GutendexBookDto source, GutendexRepository.EbookSource epub) {
        GutendexBookDto copy = new GutendexBookDto();
        copy.id = source.id;
        copy.title = source.title;
        copy.copyright = source.copyright;
        copy.downloadCount = source.downloadCount;
        copy.mediaType = source.mediaType;
        copy.authors = copyPeople(source.authors);
        copy.languages = source.languages == null
                ? new ArrayList<>() : new ArrayList<>(source.languages);
        Map<String, String> formats = new LinkedHashMap<>();
        formats.put(epub.mimeType, epub.url);
        String cover = GutendexRepository.coverUrl(source);
        if (cover != null && source.formats != null) {
            for (Map.Entry<String, String> entry : source.formats.entrySet()) {
                if (cover.equals(entry.getValue())) {
                    formats.put(entry.getKey(), cover);
                    break;
                }
            }
        }
        copy.formats = formats;
        return copy;
    }

    private static List<GutendexBookDto.Person> copyPeople(
            List<GutendexBookDto.Person> people) {
        List<GutendexBookDto.Person> output = new ArrayList<>();
        if (people == null) return output;
        for (GutendexBookDto.Person person : people) {
            if (person == null) continue;
            GutendexBookDto.Person copy = new GutendexBookDto.Person();
            copy.name = person.name;
            copy.birthYear = person.birthYear;
            copy.deathYear = person.deathYear;
            output.add(copy);
        }
        return output;
    }
}

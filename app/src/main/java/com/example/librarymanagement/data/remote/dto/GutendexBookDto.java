package com.example.librarymanagement.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class GutendexBookDto {
    public long id;
    public String title;
    public List<String> subjects = Collections.emptyList();
    public List<Person> authors = Collections.emptyList();
    public List<String> summaries = Collections.emptyList();
    public List<Person> translators = Collections.emptyList();
    public List<String> bookshelves = Collections.emptyList();
    public List<String> languages = Collections.emptyList();
    public Boolean copyright;

    @SerializedName("media_type")
    public String mediaType;

    public Map<String, String> formats = Collections.emptyMap();

    @SerializedName("download_count")
    public int downloadCount;

    public static final class Person {
        public String name;

        @SerializedName("birth_year")
        public Integer birthYear;

        @SerializedName("death_year")
        public Integer deathYear;
    }
}

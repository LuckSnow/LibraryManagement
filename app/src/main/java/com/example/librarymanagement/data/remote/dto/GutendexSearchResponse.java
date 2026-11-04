package com.example.librarymanagement.data.remote.dto;

import java.util.Collections;
import java.util.List;

public final class GutendexSearchResponse {
    public int count;
    public String next;
    public String previous;
    public List<GutendexBookDto> results = Collections.emptyList();
}

package com.example.librarymanagement.data.remote;

import com.example.librarymanagement.data.remote.dto.GutendexBookDto;
import com.example.librarymanagement.data.remote.dto.GutendexSearchResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface GutendexApi {
    @GET("books/")
    Call<GutendexSearchResponse> searchBooks(@Query("search") String query,
                                             @Query("ids") String ids,
                                             @Query("mime_type") String mimeType,
                                             @Query("page") int page);

    @GET("books/{id}/")
    Call<GutendexBookDto> getBook(@Path("id") long gutenbergId);
}

package com.example.librarymanagement.util;

public interface ResultCallback<T, E> {
    void onResult(Result<T, E> result);
}

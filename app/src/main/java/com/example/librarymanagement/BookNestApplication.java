package com.example.librarymanagement;

import android.app.Application;

import com.example.librarymanagement.data.local.DatabaseHelper;
import com.example.librarymanagement.data.local.dao.UserDao;
import com.example.librarymanagement.data.local.dao.BookDao;
import com.example.librarymanagement.data.local.dao.BookCategoryDao;
import com.example.librarymanagement.data.local.dao.CategoryDao;
import com.example.librarymanagement.data.local.dao.FavoriteDao;
import com.example.librarymanagement.data.local.dao.ReadingProgressDao;
import com.example.librarymanagement.data.local.dao.SearchHistoryDao;
import com.example.librarymanagement.data.local.dao.UserLibraryDao;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.data.repository.AuthRepository;
import com.example.librarymanagement.data.repository.BookRepository;
import com.example.librarymanagement.data.remote.GutendexApi;
import com.example.librarymanagement.data.remote.GutendexHttpInterceptor;
import com.example.librarymanagement.data.repository.GutendexRepository;
import com.example.librarymanagement.data.repository.GutendexRecommendationCache;
import com.example.librarymanagement.data.repository.LibraryRepository;
import com.example.librarymanagement.data.repository.ReaderContentRepository;
import com.example.librarymanagement.domain.AuthorizationGuard;
import com.example.librarymanagement.domain.AppPreferences;
import com.example.librarymanagement.domain.PasswordHasher;
import com.example.librarymanagement.domain.SessionManager;
import com.example.librarymanagement.util.AppExecutors;
import com.example.librarymanagement.util.ResultCallback;

import java.util.Arrays;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public final class BookNestApplication extends Application {
    public static final String DEMO_ADMIN_EMAIL = "admin@booknest.local";
    private AuthRepository authRepository;
    private SessionManager sessionManager;
    private AuthorizationGuard authorizationGuard;
    private BookRepository bookRepository;
    private GutendexRepository gutendexRepository;
    private LibraryRepository libraryRepository;
    private ReaderContentRepository readerContentRepository;

    @Override
    public void onCreate() {
        super.onCreate();
        new AppPreferences(this).applySavedAppearance();
        DatabaseHelper databaseHelper = new DatabaseHelper(this);
        AppExecutors executors = AppExecutors.getInstance();
        authRepository = new AuthRepository(
                new UserDao(databaseHelper), new PasswordHasher(), executors);
        sessionManager = new SessionManager(this);
        authorizationGuard = new AuthorizationGuard(sessionManager, authRepository);
        bookRepository = new BookRepository(
                new BookDao(databaseHelper),
                new CategoryDao(databaseHelper),
                new BookCategoryDao(databaseHelper),
                authorizationGuard,
                executors);
        OkHttpClient gutendexClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .callTimeout(45, TimeUnit.SECONDS)
                .retryOnConnectionFailure(true)
                .addInterceptor(new GutendexHttpInterceptor(
                        "BookNest-Android/" + BuildConfig.VERSION_NAME))
                .build();
        GutendexApi gutendexApi = new Retrofit.Builder()
                .baseUrl(GutendexRepository.BASE_URL)
                .client(gutendexClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GutendexApi.class);
        gutendexRepository = new GutendexRepository(
                gutendexApi, new BookDao(databaseHelper), authorizationGuard, executors,
                new GutendexRecommendationCache(this));
        libraryRepository = new LibraryRepository(
                new BookDao(databaseHelper), new CategoryDao(databaseHelper),
                new BookCategoryDao(databaseHelper), new FavoriteDao(databaseHelper),
                new UserLibraryDao(databaseHelper), new ReadingProgressDao(databaseHelper),
                new SearchHistoryDao(databaseHelper),
                authorizationGuard, executors);
        readerContentRepository = new ReaderContentRepository(this, executors);
    }

    public AuthRepository authRepository() {
        return authRepository;
    }

    public SessionManager sessionManager() {
        return sessionManager;
    }

    public AuthorizationGuard authorizationGuard() {
        return authorizationGuard;
    }

    public BookRepository bookRepository() {
        return bookRepository;
    }

    public GutendexRepository gutendexRepository() {
        return gutendexRepository;
    }

    public LibraryRepository libraryRepository() {
        return libraryRepository;
    }

    public ReaderContentRepository readerContentRepository() {
        return readerContentRepository;
    }

    public void ensureDemoAdmin(ResultCallback<User, AuthRepository.AuthError> callback) {
        char[] configuredPassword = BuildConfig.DEMO_ADMIN_PASSWORD.toCharArray();
        authRepository.seedDefaultAdmin(
                getString(R.string.demo_admin_name), DEMO_ADMIN_EMAIL, configuredPassword, result -> {
                    Arrays.fill(configuredPassword, '\0');
                    callback.onResult(result);
                });
    }
}

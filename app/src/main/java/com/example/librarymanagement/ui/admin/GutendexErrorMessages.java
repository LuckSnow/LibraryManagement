package com.example.librarymanagement.ui.admin;

import androidx.annotation.StringRes;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.repository.GutendexRepository.GutendexError;

final class GutendexErrorMessages {
    private GutendexErrorMessages() {
    }

    @StringRes
    static int forError(GutendexError error) {
        if (error == null) return R.string.error_gutendex_response;
        switch (error) {
            case UNAUTHORIZED: return R.string.error_unauthorized;
            case INVALID_QUERY: return R.string.error_gutendex_query;
            case NETWORK_ERROR: return R.string.error_gutendex_connection;
            case CONNECTION_ERROR: return R.string.error_gutendex_connect;
            case DNS_ERROR: return R.string.error_gutendex_dns;
            case CONNECT_TIMEOUT: return R.string.error_gutendex_connect_timeout;
            case READ_TIMEOUT: return R.string.error_gutendex_read_timeout;
            case CALL_TIMEOUT: return R.string.error_gutendex_call_timeout;
            case SSL_ERROR: return R.string.error_gutendex_ssl;
            case HTTP_ERROR: return R.string.error_gutendex_http;
            case HTTP_RATE_LIMIT: return R.string.error_gutendex_rate_limit;
            case HTTP_SERVER_ERROR: return R.string.error_gutendex_server;
            case PARSE_ERROR: return R.string.error_gutendex_parse;
            case INVALID_RESPONSE: return R.string.error_gutendex_response;
            case INVALID_BOOK: return R.string.error_gutendex_book;
            case DUPLICATE_BOOK: return R.string.error_gutendex_duplicate;
            case DATABASE_ERROR:
            default: return R.string.error_database;
        }
    }
}

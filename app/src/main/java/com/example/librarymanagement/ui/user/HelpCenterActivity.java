package com.example.librarymanagement.ui.user;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;

import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.librarymanagement.R;
import com.example.librarymanagement.data.local.model.User;
import com.example.librarymanagement.databinding.ActivityHelpCenterBinding;
import com.example.librarymanagement.ui.UiUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HelpCenterActivity extends UserProtectedActivity {
    private ActivityHelpCenterBinding binding;
    private FaqAdapter adapter;
    private final List<FaqAdapter.Item> allItems = new ArrayList<>();

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityHelpCenterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applySystemBarsAndIme(this, binding.getRoot());
        binding.backButton.setOnClickListener(view -> finish());
        adapter = new FaqAdapter();
        binding.faqList.setLayoutManager(new LinearLayoutManager(this));
        binding.faqList.setAdapter(adapter);
        addFaq(R.string.faq_search_q, R.string.faq_search_a);
        addFaq(R.string.faq_favorite_q, R.string.faq_favorite_a);
        addFaq(R.string.faq_library_q, R.string.faq_library_a);
        addFaq(R.string.faq_epub_q, R.string.faq_epub_a);
        addFaq(R.string.faq_continue_q, R.string.faq_continue_a);
        addFaq(R.string.faq_font_q, R.string.faq_font_a);
        addFaq(R.string.faq_password_q, R.string.faq_password_a);
        addFaq(R.string.faq_remember_q, R.string.faq_remember_a);
        filter("");
        binding.searchInput.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) { }
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { filter(s.toString()); }
            @Override public void afterTextChanged(Editable s) { }
        });
    }

    @Override protected void onUserAuthorized(User user) { }

    private void addFaq(int question, int answer) {
        allItems.add(new FaqAdapter.Item(getString(question), getString(answer)));
    }

    private void filter(String query) {
        String normalized = query.trim().toLowerCase(Locale.ROOT);
        List<FaqAdapter.Item> filtered = new ArrayList<>();
        for (FaqAdapter.Item item : allItems) {
            if (normalized.isEmpty() || item.question.toLowerCase(Locale.ROOT).contains(normalized)
                    || item.answer.toLowerCase(Locale.ROOT).contains(normalized)) filtered.add(item);
        }
        adapter.submit(filtered);
        binding.emptyMessage.setVisibility(filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }
}

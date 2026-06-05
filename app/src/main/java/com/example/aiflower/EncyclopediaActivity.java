package com.example.aiflower;

import android.content.Intent;
import android.icu.text.Transliterator;
import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

public class EncyclopediaActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private List<FlowerEntry> allFlowers = new ArrayList<>();
    private List<FlowerEntry> filteredFlowers = new ArrayList<>();
    private FlowerAdapter adapter;
    private String currentFilter = "全部";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_encyclopedia);
        UIUtils.setupStatusBar(this, findViewById(R.id.layout_top_bar));

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.recycler_flowers);
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));

        loadFlowerData();
        adapter = new FlowerAdapter(filteredFlowers);
        recyclerView.setAdapter(adapter);

        setupSearch();
        setupChips();
    }

    private void loadFlowerData() {
        try {
            InputStream is = getAssets().open("flower_data.json");
            JsonObject root = JsonParser.parseReader(new InputStreamReader(is, "UTF-8"))
                    .getAsJsonObject();
            for (String key : root.keySet()) {
                JsonObject obj = root.getAsJsonObject(key);
                String name = obj.get("name").getAsString();
                String subtitle = obj.has("subtitle") ? obj.get("subtitle").getAsString() : "";
                String language = obj.has("language") ? obj.get("language").getAsString() : "";
                List<String> tags = new ArrayList<>();
                if (obj.has("tags")) {
                    for (JsonElement t : obj.getAsJsonArray("tags")) {
                        tags.add(t.getAsString());
                    }
                }
                String namePy = toPinyin(name);
                String nameInit = toInitials(name);
                String searchPy = toPinyin(name + subtitle + language + String.join("", tags));
                allFlowers.add(new FlowerEntry(name, subtitle, tags, namePy, nameInit, searchPy));
            }
            is.close();
        } catch (Exception e) {
            // fallback empty
        }
        filteredFlowers.addAll(allFlowers);
    }

    /**
     * 汉字转拼音全拼（无空格、无音调）例: 梅花 → "meihua"
     */
    private String toPinyin(String text) {
        if (text == null || text.isEmpty()) return "";
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return text.toLowerCase();
        Transliterator tl = Transliterator.getInstance("Han-Latin");
        String raw = tl.transliterate(text);
        return Normalizer.normalize(raw, Normalizer.Form.NFKD)
                .replaceAll("\\p{M}", "")
                .replaceAll("[^a-zA-Z]", "")
                .toLowerCase();
    }

    /**
     * 汉字转首字母 例: 梅花 → "mh"
     */
    private String toInitials(String text) {
        if (text == null || text.isEmpty()) return "";
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return text.toLowerCase();
        Transliterator tl = Transliterator.getInstance("Han-Latin");
        String raw = tl.transliterate(text);
        String noTone = Normalizer.normalize(raw, Normalizer.Form.NFKD)
                .replaceAll("\\p{M}", "");
        StringBuilder sb = new StringBuilder();
        for (String part : noTone.split("[^a-zA-Z]+")) {
            if (!part.isEmpty()) sb.append(part.charAt(0));
        }
        return sb.toString().toLowerCase();
    }

    private void setupSearch() {
        EditText etSearch = findViewById(R.id.et_search);
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            applyFilter(currentFilter);
            return true;
        });
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int st, int c, int a) {}
            @Override public void onTextChanged(CharSequence s, int st, int b, int c) { applyFilter(currentFilter); }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    private void setupChips() {
        LinearLayout chipLayout = findViewById(R.id.layout_chips);
        String[] categories = {"全部", "春天", "夏天", "秋天", "冬天",
                "红色系", "粉色系", "白色系", "紫色系", "黄色系"};

        for (String cat : categories) {
            TextView chip = new TextView(this);
            chip.setText(cat);
            chip.setTextSize(13);
            chip.setPadding(20, 8, 20, 8);
            chip.setTextColor(cat.equals("全部") ? 0xFFFFFFFF : 0xFFC8795C);
            chip.setBackgroundResource(cat.equals("全部")
                    ? R.drawable.bg_chip_accent_selected : R.drawable.bg_chip_accent_outline);
            chip.setClickable(true);
            chip.setFocusable(true);
            chip.setOnClickListener(v -> {
                currentFilter = cat;
                applyFilter(cat);
                updateChipStyles(chipLayout, cat);
            });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(0, 0, 10, 0);
            chip.setLayoutParams(lp);
            chipLayout.addView(chip);
        }
    }

    private void updateChipStyles(LinearLayout layout, String selected) {
        for (int i = 0; i < layout.getChildCount(); i++) {
            TextView chip = (TextView) layout.getChildAt(i);
            boolean sel = chip.getText().equals(selected);
            chip.setTextColor(sel ? 0xFFFFFFFF : 0xFFC8795C);
            chip.setBackgroundResource(sel
                    ? R.drawable.bg_chip_accent_selected : R.drawable.bg_chip_accent_outline);
        }
    }

    private void applyFilter(String category) {
        String query = ((EditText) findViewById(R.id.et_search))
                .getText().toString().trim().toLowerCase();

        filteredFlowers.clear();
        for (FlowerEntry f : allFlowers) {
            // 搜索过滤 —— 匹配: 汉字 / 拼音全拼 / 首字母 / 花语拼音
            if (!query.isEmpty()) {
                boolean matched = f.name.contains(query)
                        || f.namePinyin.contains(query)
                        || f.nameInitial.contains(query)
                        || f.subtitle.contains(query)
                        || f.searchPinyin.contains(query);
                if (!matched) continue;
            }

            // 分类过滤
            if (!category.equals("全部")) {
                boolean match = false;
                String seasonKeyword = "";
                String colorKeyword = "";
                if (category.equals("春天")) seasonKeyword = "春";
                else if (category.equals("夏天")) seasonKeyword = "夏";
                else if (category.equals("秋天")) seasonKeyword = "秋";
                else if (category.equals("冬天")) seasonKeyword = "冬";
                else if (category.equals("红色系")) colorKeyword = "红";
                else if (category.equals("粉色系")) colorKeyword = "粉";
                else if (category.equals("白色系")) colorKeyword = "白";
                else if (category.equals("紫色系")) colorKeyword = "紫";
                else if (category.equals("黄色系")) colorKeyword = "黄";

                for (String tag : f.tags) {
                    if (!seasonKeyword.isEmpty() && tag.contains(seasonKeyword)) { match = true; break; }
                    if (!colorKeyword.isEmpty() && tag.contains(colorKeyword)) { match = true; break; }
                }
                if (!match && !seasonKeyword.isEmpty()) {
                    if (f.subtitle.contains(seasonKeyword)) match = true;
                }
                if (!match && !colorKeyword.isEmpty()) {
                    if (f.subtitle.contains(colorKeyword) || f.name.contains(colorKeyword)) match = true;
                }
                if (!match) continue;
            }

            filteredFlowers.add(f);
        }
        adapter.notifyDataSetChanged();
    }

    private class FlowerEntry {
        String name, subtitle;
        List<String> tags;
        String namePinyin, nameInitial, searchPinyin;
        FlowerEntry(String n, String s, List<String> t, String py, String init, String sp) {
            name = n; subtitle = s; tags = t;
            namePinyin = py; nameInitial = init; searchPinyin = sp;
        }
    }

    private class FlowerAdapter extends RecyclerView.Adapter<FlowerAdapter.VH> {
        private List<FlowerEntry> list;
        FlowerAdapter(List<FlowerEntry> l) { this.list = l; }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int vt) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_flower_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int pos) {
            FlowerEntry f = list.get(pos);
            h.name.setText(f.name);
            h.subtitle.setText(f.subtitle);
            h.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(EncyclopediaActivity.this, FlowerDetailActivity.class);
                intent.putExtra("flower_name", f.name);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() { return list.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView name, subtitle;
            VH(View v) {
                super(v);
                name = v.findViewById(R.id.tv_card_name);
                subtitle = v.findViewById(R.id.tv_card_subtitle);
            }
        }
    }
}

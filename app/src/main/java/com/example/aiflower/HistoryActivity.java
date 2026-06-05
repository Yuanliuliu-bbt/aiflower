package com.example.aiflower;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.aiflower.data.FlowerDatabase;
import com.example.aiflower.model.FlowerData;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private FlowerDatabase database;
    private List<FlowerData> historyList = new ArrayList<>();
    private HistoryAdapter adapter;
    private View layoutEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);
        UIUtils.setupStatusBar(this, findViewById(R.id.layout_top_bar));

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        layoutEmpty = findViewById(R.id.layout_empty);
        recyclerView = findViewById(R.id.recycler_history);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        database = new FlowerDatabase(this);
        historyList = database.getAllRecognitions();
        adapter = new HistoryAdapter(historyList);
        recyclerView.setAdapter(adapter);

        if (historyList.isEmpty()) {
            layoutEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        }
    }

    private class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.VH> {
        private List<FlowerData> list;
        private SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());

        HistoryAdapter(List<FlowerData> l) { this.list = l; }

        @Override
        public VH onCreateViewHolder(ViewGroup parent, int vt) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_history, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(VH h, int pos) {
            FlowerData f = list.get(pos);
            h.tvName.setText(f.getName());
            h.tvTime.setText(sdf.format(new Date(f.getCollectTime())));
            h.tvConfidence.setText(String.format(Locale.getDefault(), "%.0f%%", f.getConfidence() * 100));

            // 加载缩略图
            if (f.getImagePath() != null && !f.getImagePath().isEmpty()) {
                File imgFile = new File(f.getImagePath());
                if (imgFile.exists()) {
                    h.ivThumb.setImageURI(android.net.Uri.fromFile(imgFile));
                } else {
                    h.ivThumb.setImageResource(R.drawable.placeholder_flower);
                }
            } else {
                h.ivThumb.setImageResource(R.drawable.placeholder_flower);
            }

            // 点击查看详情
            h.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(HistoryActivity.this, FlowerDetailActivity.class);
                intent.putExtra("flower_name", f.getName());
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() { return list.size(); }

        class VH extends RecyclerView.ViewHolder {
            ImageView ivThumb;
            TextView tvName, tvTime, tvConfidence;
            VH(View v) {
                super(v);
                ivThumb = v.findViewById(R.id.iv_thumb);
                tvName = v.findViewById(R.id.tv_hist_name);
                tvTime = v.findViewById(R.id.tv_hist_time);
                tvConfidence = v.findViewById(R.id.tv_hist_confidence);
            }
        }
    }
}

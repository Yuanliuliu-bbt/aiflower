package com.example.aiflower;

import android.content.Intent;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.aiflower.data.FlowerDatabase;
import com.example.aiflower.model.FlowerData;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 收藏花园 - 网格展示所有收藏的花卉
 * 点击可回顾完整"时间胶囊"
 */
public class FavoriteActivity extends AppCompatActivity {

    private RecyclerView recyclerView;
    private View layoutEmpty;
    private TextView tvCount;
    private FlowerDatabase database;
    private FavoriteAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_favorite);
        UIUtils.setupStatusBar(this, findViewById(R.id.layout_top_bar));

        recyclerView = findViewById(R.id.recycler_favorites);
        layoutEmpty = findViewById(R.id.layout_empty);
        tvCount = findViewById(R.id.tv_count);
        database = new FlowerDatabase(this);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new FavoriteAdapter();
        recyclerView.setAdapter(adapter);

        loadFavorites();
    }

    private void loadFavorites() {
        List<FlowerData> flowers = database.getAllFavorites();
        tvCount.setText(flowers.size() + "朵花");
        if (flowers.isEmpty()) {
            layoutEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
        } else {
            layoutEmpty.setVisibility(View.GONE);
            recyclerView.setVisibility(View.VISIBLE);
            adapter.setData(flowers);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadFavorites();
    }

    private class FavoriteAdapter extends RecyclerView.Adapter<FavoriteAdapter.VH> {
        private List<FlowerData> data = new ArrayList<>();

        void setData(List<FlowerData> data) {
            this.data = data;
            notifyDataSetChanged();
        }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_favorite, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH holder, int position) {
            FlowerData flower = data.get(position);
            holder.tvName.setText(flower.getName());

            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.CHINA);
            holder.tvTime.setText(sdf.format(new Date(flower.getCollectTime())));

            if (flower.getImagePath() != null) {
                File file = new File(flower.getImagePath());
                if (file.exists()) {
                    holder.imgThumb.setImageURI(Uri.fromFile(file));
                } else {
                    holder.imgThumb.setImageResource(R.drawable.placeholder_flower);
                }
            } else {
                holder.imgThumb.setImageResource(R.drawable.placeholder_flower);
            }

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(v.getContext(), FlowerDetailActivity.class);
                intent.putExtra("flower_name", flower.getName());
                v.getContext().startActivity(intent);
            });
        }

        @Override
        public int getItemCount() { return data.size(); }

        class VH extends RecyclerView.ViewHolder {
            ImageView imgThumb;
            TextView tvName, tvTime;
            VH(@NonNull View itemView) {
                super(itemView);
                imgThumb = itemView.findViewById(R.id.img_thumbnail);
                tvName = itemView.findViewById(R.id.tv_name);
                tvTime = itemView.findViewById(R.id.tv_time);
            }
        }
    }
}

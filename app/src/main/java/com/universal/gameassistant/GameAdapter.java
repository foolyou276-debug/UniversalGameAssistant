package com.universal.gameassistant;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class GameAdapter extends RecyclerView.Adapter<GameAdapter.VH> {

    public interface OnGameActionListener {
        void onPlay(GameItem item);
        void onLongPress(GameItem item);
    }

    private final List<GameItem> games;
    private final OnGameActionListener listener;

    public GameAdapter(List<GameItem> games, OnGameActionListener listener) {
        this.games = games;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_game, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        GameItem item = games.get(pos);
        h.tvName.setText(item.name);
        h.tvPkg.setText(item.packageName);
        h.ivIcon.setImageDrawable(item.icon);
        h.btnPlay.setOnClickListener(v -> listener.onPlay(item));
        h.itemView.setOnLongClickListener(v -> {
            listener.onLongPress(item);
            return true;
        });
    }

    @Override
    public int getItemCount() {
        return games.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        ImageView ivIcon;
        TextView tvName, tvPkg;
        Button btnPlay;

        VH(@NonNull View v) {
            super(v);
            ivIcon = v.findViewById(R.id.ivGameIcon);
            tvName = v.findViewById(R.id.tvGameName);
            tvPkg = v.findViewById(R.id.tvGamePkg);
            btnPlay = v.findViewById(R.id.btnPlayGame);
        }
    }
}

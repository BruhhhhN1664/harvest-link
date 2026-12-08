package com.harvestlink.app;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class SimpleAdapter<T> extends RecyclerView.Adapter<SimpleAdapter.VH> {

    public interface Binder<T> { void bind(View view, T item); }
    public interface OnItemClick<T> { void onClick(T item); }

    public static class VH extends RecyclerView.ViewHolder {
        public VH(View v) { super(v); }
    }

    private final int layoutId;
    private final Binder<T> binder;
    private final List<T> items = new ArrayList<>();
    private OnItemClick<T> click;

    public SimpleAdapter(int layoutId, Binder<T> binder) {
        this.layoutId = layoutId;
        this.binder = binder;
    }

    public void setOnItemClick(OnItemClick<T> c) { click = c; }

    public void setItems(List<T> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(LayoutInflater.from(parent.getContext()).inflate(layoutId, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        T item = items.get(position);
        binder.bind(holder.itemView, item);
        holder.itemView.setOnClickListener(v -> {
            if (click != null) click.onClick(item);
        });
    }

    @Override
    public int getItemCount() { return items.size(); }
}

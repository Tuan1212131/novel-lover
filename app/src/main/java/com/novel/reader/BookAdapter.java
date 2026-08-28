package com.novel.reader;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.TextView;

import java.util.List;

/**
 * 书架自定义适配器
 * 每行: 标题 + ⭐收藏按钮 + 🗑删除按钮
 */
public class BookAdapter extends BaseAdapter {
    public interface OnBookActionListener {
        void onFavoriteToggle(Novel novel, int position);
        void onDelete(Novel novel, int position);
    }

    private final Context context;
    private final List<Novel> books;
    private final int textColor;
    private final OnBookActionListener listener;

    public BookAdapter(Context context, List<Novel> books, int textColor, OnBookActionListener listener) {
        this.context = context;
        this.books = books;
        this.textColor = textColor;
        this.listener = listener;
    }

    @Override public int getCount() { return books.size(); }
    @Override public Novel getItem(int position) { return books.get(position); }
    @Override public long getItemId(int position) { return position; }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder h;
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.book_item, parent, false);
            h = new ViewHolder();
            h.title = convertView.findViewById(R.id.itemTitle);
            h.favBtn = convertView.findViewById(R.id.itemFav);
            h.delBtn = convertView.findViewById(R.id.itemDel);
            convertView.setTag(h);
        } else {
            h = (ViewHolder) convertView.getTag();
        }

        final Novel novel = getItem(position);
        h.title.setText(novel.title);
        h.title.setTextColor(textColor);
        h.favBtn.setText(novel.favorite ? "⭐" : "☆");
        // 关键: 让按钮不抢焦点, 否则 ListView 整行点击失效
        h.favBtn.setFocusable(false);
        h.favBtn.setFocusableInTouchMode(false);
        h.delBtn.setFocusable(false);
        h.delBtn.setFocusableInTouchMode(false);
        h.favBtn.setOnClickListener(v -> {
            if (listener != null) listener.onFavoriteToggle(novel, position);
        });
        h.delBtn.setOnClickListener(v -> {
            if (listener != null) listener.onDelete(novel, position);
        });
        return convertView;
    }

    private static class ViewHolder {
        TextView title;
        Button favBtn;
        Button delBtn;
    }
}

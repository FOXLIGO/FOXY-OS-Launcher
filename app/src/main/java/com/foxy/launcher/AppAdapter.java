package com.foxy.launcher;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public final class AppAdapter extends BaseAdapter {
    private final LayoutInflater inflater;
    private final List<AppEntry> items = new ArrayList<AppEntry>();

    public AppAdapter(Context context) {
        this.inflater = LayoutInflater.from(context);
    }

    public void setItems(List<AppEntry> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @Override
    public int getCount() {
        return items.size();
    }

    @Override
    public AppEntry getItem(int position) {
        return items.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder holder;
        if (convertView == null) {
            convertView = inflater.inflate(R.layout.item_app, parent, false);
            holder = new ViewHolder();
            holder.icon = (ImageView) convertView.findViewById(R.id.iv_app_icon);
            holder.label = (TextView) convertView.findViewById(R.id.tv_app_label);
            convertView.setTag(holder);
        } else {
            holder = (ViewHolder) convertView.getTag();
        }

        AppEntry entry = items.get(position);
        holder.label.setText(entry.label);
        if (entry.icon != null) {
            holder.icon.setImageDrawable(entry.icon);
        } else {
            holder.icon.setImageResource(R.mipmap.ic_launcher);
        }
        return convertView;
    }

    private static final class ViewHolder {
        ImageView icon;
        TextView label;
    }
}

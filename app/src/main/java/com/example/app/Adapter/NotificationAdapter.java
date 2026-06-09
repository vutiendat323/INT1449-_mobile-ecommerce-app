package com.example.app.Adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.example.app.Data.Remote.Model.NotificationResponse;
import com.example.app.Domain.Model.NotificationItem;
import com.example.app.R;
import com.example.app.databinding.ViewholderNotificationBinding;

import java.util.ArrayList;
import java.util.List;

public class NotificationAdapter extends ListAdapter<NotificationItem, NotificationAdapter.Vh> {

    /** Called when user taps a notification (or its action link) — fragment
     *  marks it read via the API and routes to the relevant screen. */
    public interface OnActionClick {
        void onAction(NotificationItem item);
    }

    private static final DiffUtil.ItemCallback<NotificationItem> DIFF =
            new DiffUtil.ItemCallback<NotificationItem>() {
                @Override
                public boolean areItemsTheSame(@NonNull NotificationItem o,
                                               @NonNull NotificationItem n) {
                    return o.getId() == n.getId();
                }

                @Override
                public boolean areContentsTheSame(@NonNull NotificationItem o,
                                                  @NonNull NotificationItem n) {
                    return o.getId() == n.getId()
                            && o.isRead() == n.isRead()
                            && strEq(o.getTitle(), n.getTitle());
                }

                private boolean strEq(String a, String b) {
                    if (a == null && b == null) return true;
                    if (a == null || b == null) return false;
                    return a.equals(b);
                }
            };

    private OnActionClick actionListener;

    public NotificationAdapter() { super(DIFF); }

    public void setItems(List<NotificationItem> list) {
        submitList(list != null ? new ArrayList<>(list) : new ArrayList<>());
    }

    /** Convenience: convert API response list and set. */
    public void setFromResponse(List<NotificationResponse> responses) {
        List<NotificationItem> mapped = new ArrayList<>();
        if (responses != null) {
            for (NotificationResponse r : responses) {
                mapped.add(new NotificationItem(
                        r.getId(), r.getTitle(), r.getMessage(), r.getType(),
                        r.getSenderAvatarUrl(), r.getActionLabel(), r.getActionLink(),
                        r.isRead(), r.getCreatedAt()));
            }
        }
        submitList(mapped);
    }

    public void markAllRead() {
        List<NotificationItem> current = getCurrentList();
        List<NotificationItem> updated = new ArrayList<>(current.size());
        for (NotificationItem n : current) {
            if (!n.isRead()) {
                // Create shallow copy with isRead=true — avoids mutating list backing
                NotificationItem copy = new NotificationItem(
                        n.getId(), n.getTitle(), n.getMessage(), n.getType(),
                        n.getSenderAvatarUrl(), n.getActionLabel(), n.getActionLink(),
                        true, n.getCreatedAt());
                updated.add(copy);
            } else {
                updated.add(n);
            }
        }
        submitList(updated);
    }

    public void setActionListener(OnActionClick l) { this.actionListener = l; }

    @NonNull
    @Override
    public Vh onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ViewholderNotificationBinding b = ViewholderNotificationBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new Vh(b);
    }

    @Override
    public void onBindViewHolder(@NonNull Vh holder, int position) {
        NotificationItem item = getItem(position);
        holder.b.tvNotifTitle.setText(item.getTitle());
        holder.b.tvNotifBody.setText(item.getMessage());
        holder.b.tvNotifTime.setText(formatTime(item.getCreatedAt()));
        holder.b.viewUnread.setVisibility(item.isRead() ? View.GONE : View.VISIBLE);
        holder.b.ivAvatar.setVisibility(View.GONE);
        holder.b.flIconCircle.setVisibility(View.VISIBLE);
        holder.b.ivNotifIcon.setImageResource(iconFor(item.getType()));

        // Tapping the item or its action link clears the unread dot locally and
        // hands off to the fragment, which persists the read state and navigates.
        View.OnClickListener open = v -> {
            // Visual-only: hide the dot immediately. Do NOT mutate `item` (it is the
            // object held inside ListAdapter's committed list — mutating it would
            // corrupt the next DiffUtil pass). The fragment persists read state via
            // the API and a reload provides the authoritative list.
            if (!item.isRead()) {
                holder.b.viewUnread.setVisibility(View.GONE);
            }
            if (actionListener != null) actionListener.onAction(item);
        };

        if (item.getActionLabel() != null && !item.getActionLabel().isEmpty()) {
            holder.b.tvNotifAction.setText(item.getActionLabel());
            holder.b.tvNotifAction.setVisibility(View.VISIBLE);
            holder.b.tvNotifAction.setOnClickListener(open);
        } else {
            holder.b.tvNotifAction.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(open);
    }

    private static int iconFor(String type) {
        if (type == null) return R.drawable.bell_icon;
        switch (type) {
            case "ORDER":     return R.drawable.ic_notif_order;
            case "PROMO":     return R.drawable.ic_notif_promo;
            case "SHIPPING":
            case "DELIVERED": return R.drawable.ic_notif_shipping;
            default:          return R.drawable.bell_icon;
        }
    }

    static String formatTime(String iso) {
        if (iso == null || iso.isEmpty()) return "";
        try {
            java.text.SimpleDateFormat sdf =
                    new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", java.util.Locale.US);
            sdf.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            java.util.Date date = sdf.parse(iso);
            if (date == null) return iso;
            long diffMs = System.currentTimeMillis() - date.getTime();
            long mins  = diffMs / 60_000;
            long hours = mins  / 60;
            long days  = hours / 24;
            if (mins  < 1)  return "Just now";
            if (mins  < 60) return mins  + " m ago";
            if (hours < 24) return hours + " h ago";
            if (days  == 1) return "Yesterday";
            if (days  < 7)  return days  + " d ago";
            return new java.text.SimpleDateFormat("MMM d", java.util.Locale.US).format(date);
        } catch (Exception e) {
            return iso;
        }
    }

    static class Vh extends RecyclerView.ViewHolder {
        final ViewholderNotificationBinding b;
        Vh(ViewholderNotificationBinding b) {
            super(b.getRoot());
            this.b = b;
        }
    }
}

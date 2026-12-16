package com.example.campusfix.ui.common;

import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.model.GlideUrl;
import com.bumptech.glide.load.model.LazyHeaders;
import com.example.campusfix.BuildConfig;
import com.example.campusfix.data.session.SessionManager;

/** Loads a ticket photo from the backend, sending the login token with the request. */
public final class TicketPhoto {

    private TicketPhoto() {
    }

    /**
     * @param view         the image view to fill
     * @param attachmentId the id of the attachment on the backend
     */
    public static void load(ImageView view, long attachmentId) {
        String token = new SessionManager(view.getContext()).getToken();
        GlideUrl url = new GlideUrl(BuildConfig.BASE_URL + "api/attachments/" + attachmentId,
                new LazyHeaders.Builder().addHeader("Authorization", "Bearer " + token).build());
        Glide.with(view).load(url).centerCrop().into(view);
    }
}
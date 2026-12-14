package com.example.campusfix.ui.common;

import androidx.annotation.DrawableRes;

import com.example.campusfix.R;

/** Picks the icon for a ticket category. */
public final class CategoryIcon {

    private CategoryIcon() {
    }

    /**
     * @param category a backend category such as "PLUMBING", may be null
     * @return the icon for that category, or the generic one for anything else
     */
    @DrawableRes
    public static int of(String category) {
        switch (category == null ? "" : category) {
            case "ELECTRICAL": return R.drawable.ic_category_electrical;
            case "PLUMBING": return R.drawable.ic_category_plumbing;
            case "NETWORK_IT": return R.drawable.ic_category_it;
            case "HVAC": return R.drawable.ic_category_hvac;
            case "FURNITURE": return R.drawable.ic_category_furniture;
            case "CLEANING": return R.drawable.ic_category_cleaning;
            case "SECURITY": return R.drawable.ic_category_security;
            default: return R.drawable.ic_category_other;
        }
    }
}
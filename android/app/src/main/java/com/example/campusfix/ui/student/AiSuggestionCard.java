package com.example.campusfix.ui.student;

import android.app.Activity;
import android.view.View;
import android.widget.TextView;

import com.example.campusfix.R;
import com.example.campusfix.data.model.TicketDetail;

import java.util.Locale;

/**
 * Fills the "AI suggestion" card on the ticket detail screen. The card stays hidden while the
 * ticket has no AI result, because the analysis runs in the background after the ticket is saved.
 */
final class AiSuggestionCard {

    private AiSuggestionCard() {
    }

    /**
     * Shows or hides the card on the given screen.
     *
     * @param activity the ticket detail screen that contains the card
     * @param analysis the AI result, or null when the ticket has not been analysed yet
     */
    static void bind(Activity activity, TicketDetail.AiAnalysis analysis) {
        View card = activity.findViewById(R.id.cardAiSuggestion);
        if (analysis == null) {
            card.setVisibility(View.GONE);
            return;
        }

        ((TextView) activity.findViewById(R.id.textAiCategory)).setText(
                activity.getString(R.string.ai_suggestion_category,
                        readable(analysis.getPredictedCategory())));
        ((TextView) activity.findViewById(R.id.textAiPriority)).setText(
                activity.getString(R.string.ai_suggestion_priority,
                        readable(analysis.getPredictedPriority())));

        TextView summary = activity.findViewById(R.id.textAiSummary);
        String text = analysis.getSummary();
        if (text == null || text.isEmpty()) {
            summary.setVisibility(View.GONE);
        } else {
            summary.setText(text);
            summary.setVisibility(View.VISIBLE);
        }

        int percent = (int) Math.round(analysis.getConfidence() * 100);
        ((TextView) activity.findViewById(R.id.textAiConfidence)).setText(
                activity.getString(R.string.ai_suggestion_confidence, percent));
        ((ConfidenceBar) activity.findViewById(R.id.barAiConfidence))
                .setValue((float) analysis.getConfidence());
        card.setVisibility(View.VISIBLE);
    }

    /** Turns an enum name such as WATER_LEAK into "Water leak". */
    static String readable(String enumName) {
        if (enumName == null || enumName.isEmpty()) {
            return "";
        }
        String spaced = enumName.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(spaced.charAt(0)) + spaced.substring(1);
    }
}
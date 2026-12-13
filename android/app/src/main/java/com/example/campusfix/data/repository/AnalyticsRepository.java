package com.example.campusfix.data.repository;

import com.example.campusfix.data.model.AnalyticsReport;
import com.example.campusfix.data.network.AnalyticsApiService;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.network.ApiResults;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Loads the analytics report and reports progress as ApiResult values. */
public class AnalyticsRepository {

    /** Receives each state of a request: first loading, then success or error. */
    public interface Listener<T> {
        void onResult(ApiResult<T> result);
    }

    private final AnalyticsApiService api;
    private final String fallbackMessage;
    private final String networkMessage;

    /**
     * @param api the analytics endpoint
     * @param fallbackMessage shown when the server's own message cannot be read
     * @param networkMessage shown when the server cannot be reached
     */
    public AnalyticsRepository(AnalyticsApiService api, String fallbackMessage,
                               String networkMessage) {
        this.api = api;
        this.fallbackMessage = fallbackMessage;
        this.networkMessage = networkMessage;
    }

    /**
     * Loads the report.
     *
     * @param listener told first "loading", then the report or an error
     */
    public void loadReport(Listener<AnalyticsReport> listener) {
        listener.onResult(ApiResult.loading());
        api.report().enqueue(new Callback<AnalyticsReport>() {
            @Override
            public void onResponse(Call<AnalyticsReport> call,
                                   Response<AnalyticsReport> response) {
                listener.onResult(ApiResults.fromResponse(response, fallbackMessage));
            }

            @Override
            public void onFailure(Call<AnalyticsReport> call, Throwable t) {
                listener.onResult(ApiResults.fromFailure(networkMessage));
            }
        });
    }
}
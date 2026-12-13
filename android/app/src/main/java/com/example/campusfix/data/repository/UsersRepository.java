package com.example.campusfix.data.repository;

import com.example.campusfix.data.model.CreateStaffRequest;
import com.example.campusfix.data.model.StaffSummary;
import com.example.campusfix.data.network.AdminApiService;
import com.example.campusfix.data.network.ApiResult;
import com.example.campusfix.data.network.ApiResults;
import com.example.campusfix.data.network.UsersApiService;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Lists, creates and deactivates staff accounts and reports each step as an ApiResult. */
public class UsersRepository {

    /** Receives each state of a request: first loading, then success or error. */
    public interface Listener<T> {
        void onResult(ApiResult<T> result);
    }

    private final AdminApiService adminApi;
    private final UsersApiService usersApi;
    private final String fallbackMessage;
    private final String networkMessage;

    /**
     * @param adminApi the endpoint that lists staff
     * @param usersApi the endpoints that create and deactivate accounts
     * @param fallbackMessage shown when the server's own message cannot be read
     * @param networkMessage shown when the server cannot be reached
     */
    public UsersRepository(AdminApiService adminApi, UsersApiService usersApi,
                           String fallbackMessage, String networkMessage) {
        this.adminApi = adminApi;
        this.usersApi = usersApi;
        this.fallbackMessage = fallbackMessage;
        this.networkMessage = networkMessage;
    }

    /**
     * Loads the staff list.
     *
     * @param listener told first "loading", then the list or an error
     */
    public void loadStaff(Listener<List<StaffSummary>> listener) {
        listener.onResult(ApiResult.loading());
        adminApi.staff().enqueue(new Callback<List<StaffSummary>>() {
            @Override
            public void onResponse(Call<List<StaffSummary>> call,
                                   Response<List<StaffSummary>> response) {
                listener.onResult(ApiResults.fromResponse(response, fallbackMessage));
            }

            @Override
            public void onFailure(Call<List<StaffSummary>> call, Throwable t) {
                listener.onResult(ApiResults.fromFailure(networkMessage));
            }
        });
    }

    /**
     * Creates a staff account.
     *
     * @param request the new person's details
     * @param listener told first "loading", then the created staff member or an error
     */
    public void createStaff(CreateStaffRequest request, Listener<StaffSummary> listener) {
        listener.onResult(ApiResult.loading());
        usersApi.createStaff(request).enqueue(new Callback<StaffSummary>() {
            @Override
            public void onResponse(Call<StaffSummary> call, Response<StaffSummary> response) {
                listener.onResult(ApiResults.fromResponse(response, fallbackMessage));
            }

            @Override
            public void onFailure(Call<StaffSummary> call, Throwable t) {
                listener.onResult(ApiResults.fromFailure(networkMessage));
            }
        });
    }

    /**
     * Deactivates an account. The server answers 204 with no body, so any 2xx answer
     * is a success.
     *
     * @param userId the account to deactivate
     * @param listener told first "loading", then true or an error
     */
    public void deactivate(long userId, Listener<Boolean> listener) {
        listener.onResult(ApiResult.loading());
        usersApi.deactivate(userId).enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    listener.onResult(ApiResult.success(Boolean.TRUE));
                    return;
                }
                ApiResult<Void> failed = ApiResults.fromResponse(response, fallbackMessage);
                listener.onResult(ApiResult.error(failed.getMessage()));
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                listener.onResult(ApiResults.fromFailure(networkMessage));
            }
        });
    }
}
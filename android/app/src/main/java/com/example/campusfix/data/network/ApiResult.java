package com.example.campusfix.data.network;

/**
 * The state of one request: still loading, finished with data, or failed with a message.
 * Screens watch this and show a spinner, the data, or an error.
 *
 * @param <T> the type of data a successful request returns
 */
public final class ApiResult<T> {

    /** The three states a request can be in. */
    public enum Status { LOADING, SUCCESS, ERROR }

    private final Status status;
    private final T data;
    private final String message;

    private ApiResult(Status status, T data, String message) {
        this.status = status;
        this.data = data;
        this.message = message;
    }

    /** A request that has started and has not finished. */
    public static <T> ApiResult<T> loading() {
        return new ApiResult<>(Status.LOADING, null, null);
    }

    /** A request that finished and returned data. */
    public static <T> ApiResult<T> success(T data) {
        return new ApiResult<>(Status.SUCCESS, data, null);
    }

    /** A request that failed; the message is safe to show to the user. */
    public static <T> ApiResult<T> error(String message) {
        return new ApiResult<>(Status.ERROR, null, message);
    }

    public Status getStatus() { return status; }
    public T getData() { return data; }
    public String getMessage() { return message; }
    public boolean isLoading() { return status == Status.LOADING; }
    public boolean isSuccess() { return status == Status.SUCCESS; }
    public boolean isError() { return status == Status.ERROR; }
}
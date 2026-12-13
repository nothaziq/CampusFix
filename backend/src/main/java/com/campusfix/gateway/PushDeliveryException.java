package com.campusfix.gateway;

/** Thrown by a {@link PushClient} when the push provider did not accept a message. */
public class PushDeliveryException extends Exception {

    /**
     * @param message what went wrong
     */
    public PushDeliveryException(String message) {
        super(message);
    }

    /**
     * @param message what went wrong
     * @param cause   the provider's own exception, kept for the log
     */
    public PushDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}

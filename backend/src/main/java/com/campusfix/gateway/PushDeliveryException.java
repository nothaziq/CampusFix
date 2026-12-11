package com.campusfix.gateway;

/** Thrown by a {@link PushClient} when the push provider did not accept a message. */
public class PushDeliveryException extends Exception {

    public PushDeliveryException(String message) {
        super(message);
    }

    public PushDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}

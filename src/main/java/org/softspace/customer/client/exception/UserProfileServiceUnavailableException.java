package org.softspace.customer.client.exception;

import org.softspace.customer.exception.BusinessException;
import org.softspace.customer.exception.error.ErrorCode;

import java.util.Map;

public class UserProfileServiceUnavailableException extends BusinessException {
    public UserProfileServiceUnavailableException(String message, Map<String, Object> details) {
        super(message, details);
    }

    public UserProfileServiceUnavailableException(String message, Throwable cause, Map<String, Object> details) {
        super(message, cause, details);
    }

    @Override
    public ErrorCode getErrorCode() {
        return ErrorCode.USER_PROFILE_SERVICE_UNAVAILABLE;
    }
}

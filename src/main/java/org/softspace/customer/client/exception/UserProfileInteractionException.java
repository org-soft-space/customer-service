package org.softspace.customer.client.exception;

import org.softspace.customer.exception.BusinessException;
import org.softspace.customer.exception.error.ErrorCode;

import java.util.Map;

public class UserProfileInteractionException extends BusinessException {
    public UserProfileInteractionException(String message, Map<String, Object> details) {
        super(message, details);
    }

    @Override
    public ErrorCode getErrorCode() {
        return ErrorCode.USER_PROFILE_SERVICE_UNAVAILABLE;
    }
}

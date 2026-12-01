package org.softspace.customer.client.exception;

import org.softspace.customer.exception.BusinessException;
import org.softspace.customer.exception.error.ErrorCode;

import java.util.Map;

public class ExternalUserProfileNotFoundException extends BusinessException {
    public ExternalUserProfileNotFoundException(String message, Map<String, Object> details) {
        super(message, details);
    }

    @Override
    public ErrorCode getErrorCode() {
        return ErrorCode.USER_PROFILE_NOT_FOUND;
    }
}

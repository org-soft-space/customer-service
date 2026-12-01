package org.softspace.customer.client.exception;

import org.softspace.customer.exception.BusinessException;
import org.softspace.customer.exception.error.ErrorCode;

import java.util.Map;

public class CustomerTypeTransferException extends BusinessException {
    public CustomerTypeTransferException(String message, Map<String, Object> details) {
        super(message, details);
    }

    @Override
    public ErrorCode getErrorCode() {
        return ErrorCode.CUSTOMER_TYPE_TRANSFER_UNAVAILABLE;
    }
}

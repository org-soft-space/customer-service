package org.softspace.customer.client.error;

import feign.Response;
import feign.codec.ErrorDecoder;
import org.softspace.customer.client.exception.ExternalUserProfileNotFoundException;
import org.softspace.customer.client.exception.UserProfileInteractionException;
import org.softspace.customer.client.exception.UserProfileServiceUnavailableException;

import java.util.Map;

public class UserProfileErrorDecoder implements ErrorDecoder {
    @Override
    public Exception decode(String s, Response response) {
        int status = response.status();

        if (status == 404) {
            return new ExternalUserProfileNotFoundException(
                    "User profile not found",
                    Map.of()
            );
        }

        if (status >= 500 && status < 600) {
            return new UserProfileServiceUnavailableException(
                    "User profile service unavailable",
                    Map.of("status", status)
            );
        }

        return new UserProfileInteractionException(
                "User profile service interaction exception",
                Map.of()
        );
    }
}

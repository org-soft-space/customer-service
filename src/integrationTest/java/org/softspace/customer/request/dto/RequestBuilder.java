package org.softspace.customer.request.dto;

import org.softspace.customer.dto.customer.request.CreateCustomerRequest;
import org.softspace.customer.enums.CustomerType;

import java.util.UUID;

public class RequestBuilder {

    public static CreateCustomerRequest getCreateCustomerRequest () {
        UUID userProfileGuid = UUID.randomUUID();
        UUID responsibleManagerGuid = UUID.randomUUID();
        String email = "new-user@softspace.org";
        return new CreateCustomerRequest(
                "NAME",
                "SURNAME",
                "MIDDLE_NAME",
                email,
                "+79991234567",
                CustomerType.LEAD,
                userProfileGuid,
                responsibleManagerGuid
        );
    }
}

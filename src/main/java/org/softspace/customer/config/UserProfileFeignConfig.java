package org.softspace.customer.config;

import feign.Retryer;
import feign.codec.ErrorDecoder;
import org.softspace.customer.client.error.UserProfileErrorDecoder;
import org.springframework.context.annotation.Bean;

public class UserProfileFeignConfig {
    @Bean
    public ErrorDecoder getDecoder() {
        return new UserProfileErrorDecoder();
    }

    @Bean
    public Retryer getUserProfileRetryer() {
        return Retryer.NEVER_RETRY;
    }
}

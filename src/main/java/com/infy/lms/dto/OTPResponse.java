package com.infy.lms.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OTPResponse {
    private String message;
    private Boolean success;

    public OTPResponse(String message, Boolean success) {
        this.message = message;
        this.success = success;
    }
}


package com.seanglay.miniassetregister.exception;

public class GenericException extends BaseException {

    public GenericException(ErrorCode errorCode) {
        super(errorCode, errorCode.getTitle());
    }

    public GenericException(ErrorCode errorCode, String message) {
        super(errorCode, message);
    }

    public GenericException(ErrorCode errorCode, String message, Throwable cause) {
        super(errorCode, message, cause);
    }
}

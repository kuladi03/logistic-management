package com.gl.user_service.exception;


public class UserNotFound extends RuntimeException{
    public UserNotFound(String message){
        super(message);
    }
}

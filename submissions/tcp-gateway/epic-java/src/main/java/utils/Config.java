package utils;

import Router.Router;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Optional;

public class Config {
    public volatile int PORT = Integer.parseInt(Optional.ofNullable(System.getenv("GATEWAY_PORT")).orElseThrow());
    public volatile int BACKEND_TIME_OUT= Integer.parseInt(Optional.ofNullable(System.getenv("GATEWAY_BACKEND_TIMEOUT_MS")).orElseThrow());

    public static int REQUEST_MIN_SIZE = 1;
    public static int REQUEST_MAX_SIZE = 1048576;


    public Config(){}


    public void reload(){
        this.PORT = Integer.parseInt(Optional.ofNullable(System.getenv("GATEWAY_PORT")).orElseThrow());
        this.BACKEND_TIME_OUT= Integer.parseInt(Optional.ofNullable(System.getenv("GATEWAY_BACKEND_TIMEOUT_MS")).orElseThrow());
    }
}

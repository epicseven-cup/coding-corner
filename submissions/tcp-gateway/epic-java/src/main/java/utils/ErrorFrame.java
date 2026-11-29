package utils;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.nio.ByteBuffer;
import java.util.HashMap;

public class ErrorFrame {

    public static byte[] errorResponseFrame(String id, String error) throws JsonProcessingException {
        HashMap<String, String> response = new HashMap<>();
        response.put("id", id);
        response.put("status", "error");
        response.put("body", error);

        ObjectMapper mapper = new ObjectMapper();
        byte[] rawResponse = mapper.writeValueAsBytes(response);
        return ByteBuffer.allocate(4 +  rawResponse.length).putInt(rawResponse.length).put(rawResponse).array();
    }
}

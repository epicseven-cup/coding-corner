package utils;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.JsonNodeType;
import model.Request;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

public class RequestFrame {
    static Logger logger = Logger.getLogger(RequestFrame.class.getName());

    public record FrameData(Request request, byte[] data){}

    private static boolean validate(JsonNode node){
        Set<String> expectedFields = new HashSet<>();
        expectedFields.add("id");
        expectedFields.add("target");
        expectedFields.add("body");

        try {
            node.fieldNames().forEachRemaining(fieldName -> {
                if(expectedFields.contains(fieldName)){
                    expectedFields.remove(fieldName);
                    JsonNode value = node.get(fieldName);
                    if (value.isNull()) {
                        throw new RuntimeException("Value is null");
                    }


                    if (value.getNodeType() != JsonNodeType.STRING) {
                        throw new RuntimeException("Value is not a string");
                    }

                    // Can factor these into a function
                    if ((fieldName.equals("id") || fieldName.equals("target")) && value.asText().isEmpty()) {
                        throw new RuntimeException("Value is empty");
                    }

                }

            });

        } catch (RuntimeException e) {
            logger.log(Level.WARNING, e.getMessage());
            return false;
        }
        logger.info(expectedFields.toString());
        logger.info(node.asText());
        return expectedFields.isEmpty();
    }

    // Code can be cleaner
    public static FrameData getByte(Socket connection, Config config) throws IOException {
        DataInputStream in = new DataInputStream(connection.getInputStream());

        int size = in.readInt();

        if (size < Config.REQUEST_MIN_SIZE ||  size > Config.REQUEST_MAX_SIZE) {
            throw  new RuntimeException("Request size is invalid");
        }
        byte[] data = new byte[size];
        in.readFully(data);

        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
        mapper.configure(DeserializationFeature.FAIL_ON_TRAILING_TOKENS, true);

        JsonNode tree = mapper.readTree(data);
        if (!validate(tree)){
            throw new IOException("Invalid request, fields not expected");
        }
        logger.info(tree.get("target").asText());
        byte[] frame = mapper.writeValueAsBytes(tree);
        Request request = new Request(tree.get("id").asText(), tree.get("target").asText(), tree.get("body").asText());
        return new FrameData(request, ByteBuffer.allocate(4 + frame.length).putInt(frame.length).put(frame).array());
    }
}

package edu.vku.lancord.common.protocol;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;

public class JsonUtil {
    /** Mọi socket TCP dùng UTF-8 tường minh — không phụ thuộc charset mặc định của máy. */
    public static final Charset CHARSET = StandardCharsets.UTF_8;

    private static final ObjectMapper mapper = new ObjectMapper();

    static {
        // Server thêm field mới vào DTO thì client bản cũ không được chết.
        mapper.disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        // Frame chứa enum lạ (hai máy lệch bản build) -> null thay vì ném lỗi giết cả kết nối.
        mapper.enable(DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_AS_NULL);
    }

    public static String serialize(Object obj) throws JsonProcessingException {
        return mapper.writeValueAsString(obj);
    }

    public static Message deserialize(String json) throws JsonProcessingException {
        return mapper.readValue(json, Message.class);
    }

    public static JsonNode valueToTree(Object obj) {
        return mapper.valueToTree(obj);
    }

    public static <T> T treeToValue(JsonNode node, Class<T> clazz) throws JsonProcessingException {
        return mapper.treeToValue(node, clazz);
    }

    public static <T> T treeToValue(JsonNode node, TypeReference<T> typeRef) {
        return mapper.convertValue(node, typeRef);
    }

    public static ObjectNode createObjectNode() {
        return mapper.createObjectNode();
    }
}

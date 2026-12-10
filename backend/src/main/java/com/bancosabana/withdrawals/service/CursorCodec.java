package com.bancosabana.withdrawals.service;

import com.bancosabana.withdrawals.api.ApiException;
import com.bancosabana.withdrawals.api.FieldIssue;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class CursorCodec {

    public record Cursor(Instant createdAt, String id) {
    }

    public String encode(Instant createdAt, String id) {
        String raw = createdAt.toString() + "|" + id;
        return Base64.getUrlEncoder().withoutPadding().encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public Cursor decode(String cursor) {
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            int separator = raw.lastIndexOf('|');
            if (separator <= 0 || separator == raw.length() - 1) {
                throw new IllegalArgumentException();
            }
            Instant createdAt = Instant.parse(raw.substring(0, separator));
            String id = raw.substring(separator + 1);
            return new Cursor(createdAt, id);
        } catch (RuntimeException exception) {
            throw new ApiException(400, "DATOS_INVALIDOS", "El cursor no es válido", List.of(
                    new FieldIssue("cursor", "El cursor no es válido")
            ));
        }
    }
}

package de.sdlc.lodestar.audit;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;
import java.util.UUID;

final class AuditHasher {

    private AuditHasher() {}

    static String hash(UUID id, String objectRef, String action, String actor,
                       Instant occurredAt, String details, String previousHash) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            update(digest, id.toString());
            update(digest, objectRef);
            update(digest, action);
            update(digest, actor);
            update(digest, occurredAt.toString());
            update(digest, details);
            update(digest, previousHash == null ? "" : previousHash);
            return HexFormat.of().formatHex(digest.digest());
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private static void update(MessageDigest digest, String value) {
        byte[] bytes = value.getBytes(StandardCharsets.UTF_8);
        digest.update(ByteBuffer.allocate(Integer.BYTES).putInt(bytes.length).array());
        digest.update(bytes);
    }
}

package pt.ulo.estg.dei.ei.dae.monitorizacao.security;

import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.Json;
import jakarta.json.JsonException;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import jakarta.json.JsonReader;
import jakarta.json.JsonValue;
import pt.ulo.estg.dei.ei.dae.monitorizacao.exceptions.MyUnauthorizedException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;

@ApplicationScoped
public class JwtService {
    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private static final long DEFAULT_EXPIRATION_SECONDS = 3600L;

    private SecretKeySpec signingKey;
    private long expirationSeconds;

    @PostConstruct
    public void init() {
        String secret = System.getenv("JWT_SECRET");
        if (secret == null || secret.trim().length() < 32) {
            throw new IllegalStateException(
                    "A variável de ambiente JWT_SECRET não está definida ou tem menos de 32 caracteres.");
        }
        this.signingKey = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGORITHM);

        String expEnv = System.getenv("JWT_EXPIRATION_SECONDS");
        if (expEnv == null || expEnv.isBlank()) {
            this.expirationSeconds = DEFAULT_EXPIRATION_SECONDS;
        } else {
            try {
                long parsed = Long.parseLong(expEnv.trim());
                if (parsed <= 0) {
                    throw new IllegalStateException("JWT_EXPIRATION_SECONDS tem de ser positivo.");
                }
                this.expirationSeconds = parsed;
            } catch (NumberFormatException e) {
                throw new IllegalStateException("JWT_EXPIRATION_SECONDS inválido: " + expEnv, e);
            }
        }
    }

    public String generateToken(String username, String role, Long clientId) {
        long now = Instant.now().getEpochSecond();
        long exp = now + expirationSeconds;

        JsonObject header = Json.createObjectBuilder()
                .add("alg", "HS256")
                .add("typ", "JWT")
                .build();

        JsonObjectBuilder payloadBuilder = Json.createObjectBuilder()
                .add("sub", username)
                .add("role", role)
                .add("iat", now)
                .add("exp", exp);

        if (clientId != null) {
            payloadBuilder.add("clientId", clientId);
        }

        Base64.Encoder encoder = Base64.getUrlEncoder().withoutPadding();
        String headerEncoded = encoder.encodeToString(header.toString().getBytes(StandardCharsets.UTF_8));
        String payloadEncoded = encoder.encodeToString(payloadBuilder.build().toString().getBytes(StandardCharsets.UTF_8));

        String signingInput = headerEncoded + "." + payloadEncoded;
        String signatureEncoded = encoder.encodeToString(sign(signingInput));

        return signingInput + "." + signatureEncoded;
    }

    public AuthenticatedUser validateToken(String token) throws MyUnauthorizedException {
        if (token == null || token.isBlank()) {
            throw new MyUnauthorizedException("Token JWT em falta.");
        }

        String[] parts = token.split("\\.", -1);
        if (parts.length != 3) {
            throw new MyUnauthorizedException("Token JWT malformado.");
        }

        try {
            Base64.Decoder decoder = Base64.getUrlDecoder();

            JsonObject header = parseJson(new String(decoder.decode(parts[0]), StandardCharsets.UTF_8));
            if (!"HS256".equals(header.getString("alg", null))) {
                throw new MyUnauthorizedException("Algoritmo JWT não suportado.");
            }

            String signingInput = parts[0] + "." + parts[1];
            byte[] expectedSignature = sign(signingInput);
            byte[] providedSignature = decoder.decode(parts[2]);
            if (!MessageDigest.isEqual(expectedSignature, providedSignature)) {
                throw new MyUnauthorizedException("Assinatura JWT inválida.");
            }

            JsonObject payload = parseJson(new String(decoder.decode(parts[1]), StandardCharsets.UTF_8));
            if (!payload.containsKey("exp") || payload.get("exp").getValueType() != JsonValue.ValueType.NUMBER) {
                throw new MyUnauthorizedException("Token JWT sem data de expiração válida.");
            }
            long exp = payload.getJsonNumber("exp").longValue();
            if (Instant.now().getEpochSecond() >= exp) {
                throw new MyUnauthorizedException("Token JWT expirado.");
            }

            String username = payload.getString("sub", null);
            String role = payload.getString("role", null);
            if (username == null || username.isBlank() || role == null || role.isBlank()) {
                throw new MyUnauthorizedException("Token JWT sem claims obrigatórios.");
            }

            Long clientId = null;
            if (payload.containsKey("clientId") && !payload.isNull("clientId")) {
                clientId = payload.getJsonNumber("clientId").longValue();
            }

            return new AuthenticatedUser(username, role, clientId);
        } catch (MyUnauthorizedException e) {
            throw e;
        } catch (IllegalArgumentException | JsonException | ClassCastException | NullPointerException e) {
            throw new MyUnauthorizedException("Token JWT inválido.");
        }
    }

    private JsonObject parseJson(String json) {
        try (JsonReader reader = Json.createReader(new StringReader(json))) {
            return reader.readObject();
        }
    }

    private byte[] sign(String data) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(signingKey);
            return mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Erro ao assinar token JWT.", e);
        }
    }
}
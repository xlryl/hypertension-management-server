package com.company.hypertension.security;

import com.company.hypertension.common.ApiResponse;
import com.company.hypertension.common.PacketEnvelope;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;


public class PacketDecryptionFilter extends OncePerRequestFilter {

    private static final String ENCRYPTED_HEADER = "X-Encrypted";
    private static final String ENCRYPT_RESPONSE_HEADER = "X-Encrypt-Response";

    private final ObjectMapper objectMapper;
    private final PacketCryptoService packetCryptoService;
    private final SessionKeyRegistry sessionKeyRegistry;

    public PacketDecryptionFilter(ObjectMapper objectMapper,
                                  PacketCryptoService packetCryptoService,
                                  SessionKeyRegistry sessionKeyRegistry) {
        this.objectMapper = objectMapper;
        this.packetCryptoService = packetCryptoService;
        this.sessionKeyRegistry = sessionKeyRegistry;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        try {
            boolean encryptResponseRequested = "1".equals(request.getHeader(ENCRYPT_RESPONSE_HEADER));
            if (encryptResponseRequested) {
                String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
                if (authHeader != null && authHeader.startsWith("Bearer ")) {
                    String sessionKey = sessionKeyRegistry.get(authHeader.substring(7));
                    if (sessionKey != null && !sessionKey.isBlank()) {
                        RequestPacketContext.setSessionKey(sessionKey);
                        RequestPacketContext.markEncryptedResponse(true);
                    }
                }
            }

            if (!"1".equals(request.getHeader(ENCRYPTED_HEADER))) {
                filterChain.doFilter(request, response);
                return;
            }

            String contentType = request.getContentType();
            boolean isJson = contentType == null || contentType.contains(MediaType.APPLICATION_JSON_VALUE);
            if (!isJson || request.getContentLengthLong() == 0) {
                filterChain.doFilter(request, response);
                return;
            }

            PacketEnvelope envelope = objectMapper.readValue(request.getInputStream(), PacketEnvelope.class);
            String sessionKey;
            String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                sessionKey = sessionKeyRegistry.get(authHeader.substring(7));
            } else {
                sessionKey = packetCryptoService.decryptSessionKey(envelope.getKeyEncrypted());
            }
            if (sessionKey == null || sessionKey.isBlank()) {
                throw new IllegalArgumentException("缺少会话密钥");
            }

            byte[] decrypted = packetCryptoService.decryptPayload(envelope, sessionKey);
            RequestPacketContext.setSessionKey(sessionKey);
            RequestPacketContext.markEncryptedRequest(true);
            filterChain.doFilter(new DecryptedBodyRequestWrapper(request, decrypted), response);
        } catch (Exception ex) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            objectMapper.writeValue(response.getWriter(), ApiResponse.fail(400, ex.getMessage()));
        } finally {
            RequestPacketContext.clear();
        }
    }

    private static class DecryptedBodyRequestWrapper extends HttpServletRequestWrapper {

        private final byte[] body;

        private DecryptedBodyRequestWrapper(HttpServletRequest request, byte[] body) {
            super(request);
            this.body = body == null ? new byte[0] : body;
        }

        @Override
        public ServletInputStream getInputStream() {
            ByteArrayInputStream inputStream = new ByteArrayInputStream(body);
            return new ServletInputStream() {
                @Override
                public int read() {
                    return inputStream.read();
                }

                @Override
                public boolean isFinished() {
                    return inputStream.available() == 0;
                }

                @Override
                public boolean isReady() {
                    return true;
                }

                @Override
                public void setReadListener(ReadListener readListener) {
                }
            };
        }

        @Override
        public BufferedReader getReader() {
            return new BufferedReader(new InputStreamReader(getInputStream(), StandardCharsets.UTF_8));
        }

        @Override
        public int getContentLength() {
            return body.length;
        }

        @Override
        public long getContentLengthLong() {
            return body.length;
        }
    }
}

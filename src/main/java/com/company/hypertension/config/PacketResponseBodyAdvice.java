package com.company.hypertension.config;

import com.company.hypertension.common.PacketEnvelope;
import com.company.hypertension.security.PacketCryptoService;
import com.company.hypertension.security.RequestPacketContext;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;

@RestControllerAdvice
public class PacketResponseBodyAdvice implements ResponseBodyAdvice<Object> {

    private final PacketCryptoService packetCryptoService;

    public PacketResponseBodyAdvice(PacketCryptoService packetCryptoService) {
        this.packetCryptoService = packetCryptoService;
    }

    @Override
    public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
        return true;
    }

    @Override
    public Object beforeBodyWrite(Object body,
                                  MethodParameter returnType,
                                  MediaType selectedContentType,
                                  Class<? extends HttpMessageConverter<?>> selectedConverterType,
                                  ServerHttpRequest request,
                                  ServerHttpResponse response) {
        if (!RequestPacketContext.shouldEncryptResponse()) {
            return body;
        }
        String sessionKey = RequestPacketContext.getSessionKey();
        if (sessionKey == null || sessionKey.isBlank()) {
            return body;
        }
        if (body instanceof PacketEnvelope) {
            return body;
        }
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        return packetCryptoService.encryptPayload(body, sessionKey);
    }
}

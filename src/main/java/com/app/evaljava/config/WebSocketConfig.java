package com.app.evaljava.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.*;

@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        // prefijo del broker (donde el servidor envía mensajes)
        registry.enableSimpleBroker("/topic");
        // prefijo de destinos para mensajes entrantes de clientes
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // endpoint para que el cliente abra la conexión WS (con fallback SockJS)
        registry.addEndpoint("/ws-exam")
                .setAllowedOrigins("*")
                .withSockJS();
    }
}

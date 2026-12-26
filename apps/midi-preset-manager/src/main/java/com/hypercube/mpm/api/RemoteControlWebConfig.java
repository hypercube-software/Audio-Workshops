package com.hypercube.mpm.api;

import com.hypercube.mpm.app.websocket.SpringMpmWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.HttpMessageConverters;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Spring MVC configuration of the embedded remote control API.
 * <p>The API is intended for a trusted internal network: it listens on all interfaces and has
 * no authentication.</p>
 * <p>The raw binary WebSocket endpoint for the optional <em>MPM over HTTP</em> transport is mapped
 * on {@code /mpm}. A reverse proxy or tunnel must publish only this path, never the control
 * API paths.</p>
 */
@Configuration
@EnableWebMvc
@EnableWebSocket
public class RemoteControlWebConfig implements WebMvcConfigurer, WebSocketConfigurer {
    public static final String MPM_WEBSOCKET_PATH = "/mpm";

    @Autowired(required = false)
    SpringMpmWebSocketHandler mpmWebSocketHandler;

    @Override
    public void configureMessageConverters(HttpMessageConverters.ServerBuilder builder) {
        JsonMapper mapper = JsonMapper.builder()
                .disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .build();
        builder.withJsonConverter(new JacksonJsonHttpMessageConverter(mapper));
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        if (mpmWebSocketHandler == null) {
            // Standalone web contexts (for example the control API integration test) do not
            // include the MIDI WebSocket handler.
            return;
        }
        registry.addHandler(mpmWebSocketHandler, MPM_WEBSOCKET_PATH)
                .setAllowedOriginPatterns("*");
    }
}

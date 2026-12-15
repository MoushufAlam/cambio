package com.cambio.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

/** STOMP over WebSocket at /ws (D-020): who may connect from where, size limits and heartbeats. */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

	private static final int MAX_MESSAGE_BYTES = 16 * 1024;
	private static final long HEARTBEAT_MS = 10_000;

	private final StompAuthInterceptor gate;
	private final StompErrorHandler errors;
	private final SocketSessions sockets;
	private final TaskScheduler heartbeats;
	private final String[] allowedOrigins;

	public WebSocketConfig(StompAuthInterceptor gate, StompErrorHandler errors, SocketSessions sockets,
			@Lazy @Qualifier("messageBrokerTaskScheduler") TaskScheduler heartbeats,
			@Value("${cambio.allowed-origins}") String[] allowedOrigins) {
		this.gate = gate;
		this.errors = errors;
		this.sockets = sockets;
		this.heartbeats = heartbeats;
		this.allowedOrigins = allowedOrigins;
	}

	@Override
	public void registerStompEndpoints(StompEndpointRegistry registry) {
		registry.addEndpoint("/ws").setAllowedOrigins(allowedOrigins);
		registry.setErrorHandler(errors);
	}

	@Override
	public void configureMessageBroker(MessageBrokerRegistry registry) {
		registry.setApplicationDestinationPrefixes("/app");
		registry.enableSimpleBroker("/topic", "/queue").setTaskScheduler(heartbeats)
				.setHeartbeatValue(new long[] {HEARTBEAT_MS, HEARTBEAT_MS});
		registry.setPreservePublishOrder(true);   // events reach each client in the order they happened
	}

	@Override
	public void configureWebSocketTransport(WebSocketTransportRegistration registration) {
		registration.setMessageSizeLimit(MAX_MESSAGE_BYTES);
		registration.addDecoratorFactory(sockets::track);
	}

	@Override
	public void configureClientInboundChannel(ChannelRegistration registration) {
		registration.interceptors(gate);
	}
}

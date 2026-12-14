package com.engramdecks.api.config;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.SocketException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Component
@RequiredArgsConstructor
@Slf4j
public class ApiReadyListener {

	private final Environment environment;

	@EventListener(ApplicationReadyEvent.class)
	public void onReady() {
		String port = environment.getProperty("local.server.port", "8080");
		log.info(banner(port, lanBaseUrls(port)));
	}

	static String banner(String port, List<String> lanBaseUrls) {
		StringBuilder message = new StringBuilder();
		message.append(System.lineSeparator());
		message.append("========================================").append(System.lineSeparator());
		message.append(" Engram Decks API en marcha").append(System.lineSeparator());
		message.append(" Health:  http://localhost:")
				.append(port)
				.append("/actuator/health")
				.append(System.lineSeparator());
		message.append(" Swagger: http://localhost:")
				.append(port)
				.append("/swagger-ui.html")
				.append(System.lineSeparator());
		message.append(" En el teléfono, misma Wi-Fi:").append(System.lineSeparator());
		if (lanBaseUrls.isEmpty()) {
			message.append(" (ninguna IPv4 de red local)").append(System.lineSeparator());
		} else {
			for (String url : lanBaseUrls) {
				message.append(' ').append(url).append(System.lineSeparator());
			}
		}
		message.append("========================================");
		return message.toString();
	}

	static List<String> lanBaseUrls(String port) {
		Enumeration<NetworkInterface> interfaces;
		try {
			interfaces = NetworkInterface.getNetworkInterfaces();
		} catch (SocketException exception) {
			log.warn("No se pudieron leer las direcciones de red", exception);
			return List.of();
		}
		if (interfaces == null) {
			return List.of();
		}

		List<String> urls = new ArrayList<>();
		while (interfaces.hasMoreElements()) {
			NetworkInterface networkInterface = interfaces.nextElement();
			try {
				if (!networkInterface.isUp() || networkInterface.isLoopback()) {
					continue;
				}
			} catch (SocketException exception) {
				continue;
			}
			Enumeration<InetAddress> addresses = networkInterface.getInetAddresses();
			while (addresses.hasMoreElements()) {
				InetAddress address = addresses.nextElement();
				if (address instanceof Inet4Address ipv4 && !ipv4.isLoopbackAddress()) {
					urls.add("http://" + ipv4.getHostAddress() + ":" + port);
				}
			}
		}
		return List.copyOf(urls);
	}

}

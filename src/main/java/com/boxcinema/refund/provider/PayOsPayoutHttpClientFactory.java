package com.boxcinema.refund.provider;

import org.apache.hc.client5.http.auth.AuthScope;
import org.apache.hc.client5.http.auth.UsernamePasswordCredentials;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.auth.BasicCredentialsProvider;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClientBuilder;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.http.HttpHost;
import org.apache.hc.core5.util.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;

/**
 * Builds an isolated RestTemplate for PayOS Payout API calls.
 * When PAYOS_PAYOUT_PROXY_URL (or FIXIE_URL) is configured, routes ONLY PayOS Payout
 * HTTP/HTTPS requests through the authenticated static-IP proxy via Apache HttpClient 5
 * without mutating global JVM proxy or Authenticator settings.
 */
public final class PayOsPayoutHttpClientFactory {

    private static final Logger log = LoggerFactory.getLogger(PayOsPayoutHttpClientFactory.class);

    private PayOsPayoutHttpClientFactory() {
    }

    public static RestTemplate createRestTemplate(String proxyUrl, int connectTimeoutMs, int readTimeoutMs) {
        int safeConnectMs = Math.min(Math.max(connectTimeoutMs, 1000), 30000);
        int safeReadMs = Math.min(Math.max(readTimeoutMs, 1000), 60000);

        String trimmedProxy = proxyUrl == null ? "" : proxyUrl.trim();
        if (trimmedProxy.isEmpty()) {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(safeConnectMs);
            factory.setReadTimeout(safeReadMs);
            return new RestTemplate(factory);
        }

        URI uri;
        try {
            uri = URI.create(trimmedProxy);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("Invalid PAYOS_PAYOUT_PROXY_URL format.", ex);
        }

        String scheme = (uri.getScheme() == null || uri.getScheme().isBlank()) ? "http" : uri.getScheme().toLowerCase();
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new IllegalStateException("PAYOS_PAYOUT_PROXY_URL must include a valid host.");
        }
        int port = uri.getPort();
        if (port <= 0) {
            port = "https".equals(scheme) ? 443 : 80;
        }

        HttpHost proxyHost = new HttpHost(scheme, host, port);

        ConnectionConfig connConfig = ConnectionConfig.custom()
                .setConnectTimeout(Timeout.ofMilliseconds(safeConnectMs))
                .setSocketTimeout(Timeout.ofMilliseconds(safeReadMs))
                .build();

        var connManager = PoolingHttpClientConnectionManagerBuilder.create()
                .setDefaultConnectionConfig(connConfig)
                .build();

        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectionRequestTimeout(Timeout.ofMilliseconds(safeConnectMs))
                .setResponseTimeout(Timeout.ofMilliseconds(safeReadMs))
                .build();

        HttpClientBuilder builder = HttpClients.custom()
                .setConnectionManager(connManager)
                .setDefaultRequestConfig(requestConfig)
                .setProxy(proxyHost);

        boolean hasAuth = false;
        String rawUserInfo = uri.getRawUserInfo();
        if (rawUserInfo != null && !rawUserInfo.isBlank()) {
            int colonIdx = rawUserInfo.indexOf(':');
            String rawUser = colonIdx >= 0 ? rawUserInfo.substring(0, colonIdx) : rawUserInfo;
            String rawPass = colonIdx >= 0 ? rawUserInfo.substring(colonIdx + 1) : "";
            String user = URLDecoder.decode(rawUser, StandardCharsets.UTF_8);
            String pass = URLDecoder.decode(rawPass, StandardCharsets.UTF_8);

            BasicCredentialsProvider credsProvider = new BasicCredentialsProvider();
            credsProvider.setCredentials(
                    new AuthScope(proxyHost),
                    new UsernamePasswordCredentials(user, pass.toCharArray())
            );
            builder.setDefaultCredentialsProvider(credsProvider);
            hasAuth = true;
        }

        CloseableHttpClient httpClient = builder.build();
        HttpComponentsClientHttpRequestFactory requestFactory = new HttpComponentsClientHttpRequestFactory(httpClient);
        log.info("PayOS Payout outbound HTTP proxy configured: {}://{}:{} (auth={})",
                scheme, host, port, hasAuth ? "enabled" : "none");
        return new RestTemplate(requestFactory);
    }
}
